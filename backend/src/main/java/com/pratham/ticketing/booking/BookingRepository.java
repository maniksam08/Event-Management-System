package com.pratham.ticketing.booking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /** Fetches each booking's event in the same query, avoiding one extra query per booking (N+1). */
    @Query("SELECT b FROM Booking b JOIN FETCH b.event WHERE b.userId = :userId ORDER BY b.bookedAt DESC, b.id DESC")
    List<Booking> findAllByUserIdNewestFirst(Long userId);

    @Query("SELECT b.event.id FROM Booking b WHERE b.id = :bookingId")
    Optional<Long> findEventIdOf(Long bookingId);

    Optional<Booking> findByUserIdAndIdempotencyKey(Long userId, UUID idempotencyKey);
}
