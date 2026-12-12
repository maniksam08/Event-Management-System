package com.pratham.ticketing.event;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;

import java.util.Optional;

class EventLockingImpl implements EventLocking {

    /**
     * How long to wait for another transaction's lock on the same event. Hibernate ignores the JPA
     * lock-timeout hint on PostgreSQL, so the database's own setting is used. SET LOCAL lasts only for
     * this transaction, leaving every other query (and Flyway's migration lock) untouched.
     */
    private static final String LOCK_WAIT = "SET LOCAL lock_timeout = '2s'";

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Optional<Event> findByIdForUpdate(long id) {
        entityManager.createNativeQuery(LOCK_WAIT).executeUpdate();
        return Optional.ofNullable(entityManager.find(Event.class, id, LockModeType.PESSIMISTIC_WRITE));
    }
}
