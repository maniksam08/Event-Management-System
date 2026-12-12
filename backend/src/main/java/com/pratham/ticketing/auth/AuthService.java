package com.pratham.ticketing.auth;

import com.pratham.ticketing.auth.AuthDtos.AuthResponse;
import com.pratham.ticketing.auth.AuthDtos.LoginRequest;
import com.pratham.ticketing.auth.AuthDtos.RegisterRequest;
import com.pratham.ticketing.auth.AuthDtos.UserResponse;
import com.pratham.ticketing.common.ConflictException;
import com.pratham.ticketing.common.InvalidCredentialsException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;
    private final String dummyHash;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokens) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
        this.dummyHash = passwordEncoder.encode("timing-equaliser");
    }

    public AuthResponse register(RegisterRequest request) {
        String email = normalise(request.email());
        if (users.existsByEmail(email)) {
            throw emailTaken();
        }
        User user = new User(request.name().trim(), email, passwordEncoder.encode(request.password()), Role.USER);
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException raceLost) {
            // Two requests registered the same email at once; the unique constraint caught the second one.
            throw emailTaken();
        }
        return authenticated(user);
    }

    public AuthResponse login(LoginRequest request) {
        User user = users.findByEmail(normalise(request.email())).orElse(null);
        // Compare against a dummy hash for unknown emails too, so response time
        // does not reveal which emails are registered.
        String hash = user != null ? user.getPasswordHash() : dummyHash;
        boolean passwordMatches = passwordEncoder.matches(request.password(), hash);
        if (user == null || !passwordMatches) {
            throw new InvalidCredentialsException();
        }
        return authenticated(user);
    }

    private AuthResponse authenticated(User user) {
        TokenService.IssuedToken token = tokens.issueFor(user);
        return new AuthResponse(token.value(), token.expiresAt(), UserResponse.from(user));
    }

    private static String normalise(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static ConflictException emailTaken() {
        return new ConflictException("An account with this email already exists");
    }
}
