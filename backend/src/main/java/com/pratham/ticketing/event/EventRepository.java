package com.pratham.ticketing.event;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event>, EventLocking {

    boolean existsByCode(String code);

    boolean existsByCodeAndIdNot(String code, Long id);

    /** Native SQL on purpose: keeps the event package independent of the booking package. */
    @Query(value = "SELECT count(*) FROM bookings WHERE event_id = :eventId AND status = 'CONFIRMED'",
            nativeQuery = true)
    long countConfirmedBookings(Long eventId);

    @Query("SELECT e.id FROM Event e WHERE e.startsAt > :after")
    List<Long> findIdsStartingAfter(Instant after);
}
