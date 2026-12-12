package com.pratham.ticketing.event;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event> {

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);

    /**
     * Loads the event with a row lock (SELECT ... FOR UPDATE) held until the transaction ends.
     * Every write to an event goes through this, so concurrent bookings, seat additions and
     * edits are applied one after another instead of overwriting each other.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Event e WHERE e.id = :id")
    Optional<Event> findByIdForUpdate(Long id);

    /** Native SQL on purpose: keeps the event package independent of the booking package. */
    @Query(value = "SELECT count(*) FROM bookings WHERE event_id = :eventId AND status = 'CONFIRMED'",
            nativeQuery = true)
    long countConfirmedBookings(Long eventId);
}
