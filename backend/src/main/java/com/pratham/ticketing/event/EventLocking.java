package com.pratham.ticketing.event;

import java.util.Optional;

/** Row locking for events; implemented by {@link EventLockingImpl} and mixed into {@link EventRepository}. */
public interface EventLocking {

    /**
     * Loads the event with a row lock (SELECT ... FOR UPDATE) held until the transaction ends.
     * Every write to an event goes through this, so concurrent bookings, cancellations, seat additions
     * and edits are applied one after another instead of overwriting each other.
     * Waiting for the lock is capped; when it runs out a PessimisticLockingFailureException is thrown.
     * Must be called inside a transaction.
     */
    Optional<Event> findByIdForUpdate(long id);
}
