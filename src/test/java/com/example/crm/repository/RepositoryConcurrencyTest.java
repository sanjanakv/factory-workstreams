package com.example.crm.repository;

import com.example.crm.model.Company;
import com.example.crm.model.Identifiable;
import com.example.crm.support.Concurrently;
import com.example.crm.support.Concurrently.Outcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThat;

@Timeout(60)
class RepositoryConcurrencyTest {

    private static final int THREADS = 16;
    private static final int PER_THREAD = 1_000;

    private final CompanyRepository repository = new CompanyRepository();

    private static Company company(String name) {
        return new Company(null, name, null, null, Instant.now());
    }

    @Test
    void concurrentCreatesGetUniqueIdsAndNoneAreLost() {
        List<Outcome<List<Long>>> outcomes = Concurrently.run(THREADS, t -> {
            List<Long> ids = new ArrayList<>();
            for (int i = 0; i < PER_THREAD; i++) {
                ids.add(repository.save(company("t" + t + "-" + i)).getId());
            }
            return ids;
        });

        assertThat(outcomes).allMatch(Outcome::succeeded);
        List<Long> allIds = outcomes.stream().flatMap(o -> o.value().stream()).toList();
        Set<Long> unique = new HashSet<>(allIds);
        int expected = THREADS * PER_THREAD;
        assertThat(allIds).hasSize(expected);
        assertThat(unique).hasSize(expected);
        assertThat(repository.count()).isEqualTo(expected);
        assertThat(repository.findAll()).extracting(Identifiable::getId)
                .containsExactlyElementsOf(LongStream.rangeClosed(1, expected).boxed().toList());
        Set<String> names = repository.findAll().stream().map(Company::getName).collect(Collectors.toSet());
        assertThat(names).hasSize(expected);
    }

    @Test
    void concurrentUpdatesOfDistinctEntitiesAreAllKept() {
        int entities = 2_000;
        int rounds = 25;
        for (int i = 0; i < entities; i++) {
            repository.save(company("v0"));
        }

        // Each thread owns the ids where id % THREADS == t, while also reading the whole store.
        List<Outcome<Integer>> outcomes = Concurrently.run(THREADS, t -> {
            int writes = 0;
            for (int round = 1; round <= rounds; round++) {
                for (long id = 1; id <= entities; id++) {
                    if (id % THREADS == t) {
                        repository.save(new Company(id, "v" + round, null, null, Instant.now()));
                        writes++;
                    }
                }
                assertThat(repository.findAll()).hasSize(entities);
            }
            return writes;
        });

        assertThat(outcomes).allMatch(Outcome::succeeded);
        assertThat(outcomes.stream().mapToInt(Outcome::value).sum()).isEqualTo(entities * rounds);
        assertThat(repository.count()).isEqualTo(entities);
        assertThat(repository.findAll()).allMatch(c -> c.getName().equals("v" + rounds));
    }

    @Test
    void concurrentCreatesAndDeletesLeaveAConsistentStore() {
        List<Outcome<List<Long>>> outcomes = Concurrently.run(THREADS, t -> {
            List<Long> kept = new ArrayList<>();
            for (int i = 0; i < PER_THREAD; i++) {
                Long id = repository.save(company("t" + t + "-" + i)).getId();
                if (i % 2 == 0) {
                    assertThat(repository.deleteById(id)).isTrue();
                } else {
                    kept.add(id);
                }
            }
            return kept;
        });

        assertThat(outcomes).allMatch(Outcome::succeeded);
        Set<Long> kept = outcomes.stream().flatMap(o -> o.value().stream()).collect(Collectors.toSet());
        assertThat(kept).hasSize(THREADS * PER_THREAD / 2);
        assertThat(repository.findAll()).extracting(Identifiable::getId).containsExactlyInAnyOrderElementsOf(kept);
    }
}
