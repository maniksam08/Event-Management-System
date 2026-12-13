package com.pratham.ticketing.event;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * The venue time must exist in the venue's zone (not skipped by daylight saving) and lie in the future
 * as measured by the injected clock. Errors are reported on localStartsAt, alongside other field errors.
 * (@Future on a LocalDateTime would be wrong: it compares against the server's own zone, not the venue's.)
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidVenueTime.Validator.class)
public @interface ValidVenueTime {

    String message() default "invalid venue time";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    /** A request that carries a start time as venue wall-clock time plus the venue's zone. */
    interface Input {
        LocalDateTime localStartsAt();

        String timeZone();
    }

    class Validator implements ConstraintValidator<ValidVenueTime, Input> {

        private final Clock clock;

        public Validator(Clock clock) {
            this.clock = clock;
        }

        @Override
        public boolean isValid(Input input, ConstraintValidatorContext context) {
            if (input.localStartsAt() == null || !RegionTimeZone.Validator.isRegion(input.timeZone())) {
                return true; // reported by @NotNull / @RegionTimeZone on the fields themselves
            }
            ZoneId zone = ZoneId.of(input.timeZone());
            if (!VenueTime.exists(input.localStartsAt(), zone)) {
                return reject(context, "does not exist in " + zone + ": the clocks go forward at that time");
            }
            if (!VenueTime.toInstant(input.localStartsAt(), zone).isAfter(clock.instant())) {
                return reject(context, "must be in the future");
            }
            return true;
        }

        private static boolean reject(ConstraintValidatorContext context, String message) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(message)
                    .addPropertyNode("localStartsAt")
                    .addConstraintViolation();
            return false;
        }
    }
}
