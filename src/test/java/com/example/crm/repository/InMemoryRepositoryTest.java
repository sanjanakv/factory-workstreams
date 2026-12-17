package com.example.crm.repository;

import com.example.crm.model.Company;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InMemoryRepositoryTest {

    private final CompanyRepository repository = new CompanyRepository();

    private static Company company(String name) {
        return new Company(null, name, null, null, Instant.now());
    }

    @Test
    void saveAssignsSequentialIdsStartingAtOne() {
        Company first = repository.save(company("A"));
        Company second = repository.save(company("B"));

        assertThat(first.getId()).isEqualTo(1L);
        assertThat(second.getId()).isEqualTo(2L);
        assertThat(repository.count()).isEqualTo(2);
    }

    @Test
    void saveWithExistingIdReplacesEntity() {
        Company saved = repository.save(company("Old"));

        repository.save(new Company(saved.getId(), "New", null, null, saved.getCreatedAt()));

        assertThat(repository.count()).isEqualTo(1);
        assertThat(repository.findById(saved.getId())).get().extracting(Company::getName).isEqualTo("New");
    }

    @Test
    void explicitIdKeepsGeneratedIdsAhead() {
        repository.save(new Company(10L, "Explicit", null, null, Instant.now()));

        assertThat(repository.save(company("Generated")).getId()).isEqualTo(11L);
    }

    @Test
    void saveRejectsNull() {
        assertThatThrownBy(() -> repository.save(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void findByIdHandlesMissingAndNullIds() {
        assertThat(repository.findById(1L)).isEmpty();
        assertThat(repository.findById(null)).isEmpty();
        assertThat(repository.existsById(null)).isFalse();
    }

    @Test
    void findAllIsOrderedByIdAndFilterable() {
        repository.save(new Company(3L, "C", null, null, Instant.now()));
        repository.save(new Company(1L, "A", null, null, Instant.now()));
        repository.save(new Company(2L, "B", null, null, Instant.now()));

        assertThat(repository.findAll()).extracting(Company::getId).containsExactly(1L, 2L, 3L);
        assertThat(repository.findAll(c -> !c.getName().equals("B")))
                .extracting(Company::getName).containsExactly("A", "C");
        assertThat(repository.anyMatch(c -> c.getName().equals("C"))).isTrue();
        assertThat(repository.anyMatch(c -> c.getName().equals("Z"))).isFalse();
    }

    @Test
    void findAllReturnsAnUnmodifiableSnapshot() {
        repository.save(company("A"));
        List<Company> snapshot = repository.findAll();

        repository.save(company("B"));

        assertThat(snapshot).hasSize(1);
        assertThatThrownBy(() -> snapshot.add(company("C"))).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void deleteByIdReportsWhetherSomethingWasRemoved() {
        Long id = repository.save(company("A")).getId();

        assertThat(repository.deleteById(id)).isTrue();
        assertThat(repository.deleteById(id)).isFalse();
        assertThat(repository.deleteById(null)).isFalse();
        assertThat(repository.existsById(id)).isFalse();
    }

    @Test
    void deleteAllClearsButDoesNotReuseIds() {
        repository.save(company("A"));
        repository.save(company("B"));

        repository.deleteAll();

        assertThat(repository.count()).isZero();
        assertThat(repository.save(company("C")).getId()).isEqualTo(3L);
    }
}
