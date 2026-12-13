package com.pratham.ticketing.event;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SeatAdditionRepository extends JpaRepository<SeatAddition, Long> {

    Optional<SeatAddition> findByAddedByAndIdempotencyKey(Long addedBy, UUID idempotencyKey);
}
