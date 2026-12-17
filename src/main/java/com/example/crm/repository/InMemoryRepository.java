package com.example.crm.repository;

import com.example.crm.model.Identifiable;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;

/**
 * Thread-safe in-memory store keyed by id. Ids come from an {@link AtomicLong} starting at 1.
 * Lists are returned as immutable snapshots ordered by id.
 *
 * @param <T> entity type
 */
public abstract class InMemoryRepository<T extends Identifiable> {

    private final ConcurrentMap<Long, T> store = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    /**
     * Inserts the entity, assigning the next id when its id is null; otherwise inserts or replaces
     * the entity stored under its id.
     */
    public T save(T entity) {
        Objects.requireNonNull(entity, "entity must not be null");
        if (entity.getId() == null) {
            entity.setId(sequence.incrementAndGet());
        } else {
            // Keep generated ids ahead of any id that was supplied explicitly.
            sequence.accumulateAndGet(entity.getId(), Math::max);
        }
        store.put(entity.getId(), entity);
        return entity;
    }

    public Optional<T> findById(Long id) {
        return id == null ? Optional.empty() : Optional.ofNullable(store.get(id));
    }

    public List<T> findAll() {
        return findAll(entity -> true);
    }

    public List<T> findAll(Predicate<? super T> filter) {
        return store.values().stream()
                .filter(filter)
                .sorted(Comparator.comparing(Identifiable::getId))
                .toList();
    }

    public boolean anyMatch(Predicate<? super T> filter) {
        return store.values().stream().anyMatch(filter);
    }

    public boolean existsById(Long id) {
        return id != null && store.containsKey(id);
    }

    /** @return true if an entity was removed */
    public boolean deleteById(Long id) {
        return id != null && store.remove(id) != null;
    }

    public long count() {
        return store.size();
    }

    /** Removes all entities. Does not reset the id sequence. */
    public void deleteAll() {
        store.clear();
    }
}
