package com.example.crm.service;

import com.example.crm.dto.CompanyRequest;
import com.example.crm.dto.ContactRequest;
import com.example.crm.dto.ContactResponse;
import com.example.crm.dto.DealRequest;
import com.example.crm.dto.DealResponse;
import com.example.crm.dto.NoteRequest;
import com.example.crm.error.ConflictException;
import com.example.crm.error.FieldValidationException;
import com.example.crm.error.NotFoundException;
import com.example.crm.model.Stage;
import com.example.crm.support.Concurrently;
import com.example.crm.support.Concurrently.Outcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Timeout(60)
class ServiceConcurrencyTest {

    private static final int THREADS = 16;
    private static final int ROUNDS = 50;

    @Test
    void createRaceOnOneEmailHasExactlyOneWinner() {
        for (int round = 0; round < ROUNDS; round++) {
            ServiceFixture f = new ServiceFixture();
            String email = "race" + round + "@example.com";

            List<Outcome<ContactResponse>> outcomes = Concurrently.run(THREADS, i -> f.contactService.create(
                    new ContactRequest("Racer", "No" + i, i % 2 == 0 ? email : email.toUpperCase(), null, null)));

            assertExactlyOneWinner(outcomes, "round " + round);
            assertThat(f.contactService.findAll(null)).hasSize(1);
        }
    }

    @Test
    void updateRaceOnOneEmailHasExactlyOneWinner() {
        for (int round = 0; round < ROUNDS; round++) {
            ServiceFixture f = new ServiceFixture();
            List<Long> ids = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                ids.add(f.contactService.create(new ContactRequest("C", "No" + i, "c" + i + "@example.com", null, null)).id());
            }

            List<Outcome<ContactResponse>> outcomes = Concurrently.run(THREADS, i -> f.contactService.update(
                    ids.get(i), new ContactRequest("C", "No" + i, "Taken@Example.com", null, null)));

            assertExactlyOneWinner(outcomes, "round " + round);
            assertThat(f.contactService.findAll(null))
                    .filteredOn(c -> c.email().equalsIgnoreCase("taken@example.com")).hasSize(1);
        }
    }

    @Test
    void concurrentCreatesWithDistinctEmailsAreAllKept() {
        ServiceFixture f = new ServiceFixture();
        int perThread = 200;

        List<Outcome<List<Long>>> outcomes = Concurrently.run(THREADS, t -> {
            List<Long> ids = new ArrayList<>();
            for (int i = 0; i < perThread; i++) {
                ids.add(f.contactService.create(
                        new ContactRequest("T" + t, "N" + i, "t" + t + "n" + i + "@example.com", null, null)).id());
            }
            return ids;
        });

        assertThat(outcomes).allMatch(Outcome::succeeded);
        List<Long> ids = outcomes.stream().flatMap(o -> o.value().stream()).toList();
        assertThat(new HashSet<>(ids)).hasSize(THREADS * perThread);
        assertThat(f.contactService.findAll(null)).hasSize(THREADS * perThread);
    }

    @Test
    void concurrentStageChangesOnDistinctDealsAreAllKept() {
        ServiceFixture f = new ServiceFixture();
        Long contactId = f.contactService.create(
                new ContactRequest("Ada", "Lovelace", "ada@example.com", null, null)).id();
        List<Long> dealIds = new ArrayList<>();
        for (int i = 0; i < THREADS * 50; i++) {
            dealIds.add(f.dealService.create(new DealRequest("D" + i, BigDecimal.TEN, null, contactId)).id());
        }

        List<Outcome<Integer>> outcomes = Concurrently.run(THREADS, t -> {
            int moved = 0;
            for (int i = t; i < dealIds.size(); i += THREADS) {
                for (Stage stage : Stage.values()) {
                    f.dealService.updateStage(dealIds.get(i), stage);
                }
                f.dealService.updateStage(dealIds.get(i), i % 2 == 0 ? Stage.WON : Stage.LOST);
                moved++;
            }
            return moved;
        });

        assertThat(outcomes).allMatch(Outcome::succeeded);
        List<DealResponse> deals = f.dealService.findAll(null, null);
        assertThat(deals).hasSize(dealIds.size());
        assertThat(f.dealService.findAll(Stage.WON, null)).hasSize(dealIds.size() / 2);
        assertThat(f.dealService.findAll(Stage.LOST, null)).hasSize(dealIds.size() / 2);
        assertThat(f.pipelineReportService.getPipelineReport().totalCount()).isEqualTo(dealIds.size());
    }

    @Test
    void racingDeletesAndNewReferencesNeverLeaveOrphans() {
        ServiceFixture f = new ServiceFixture();
        for (int round = 0; round < 200; round++) {
            Long companyId = f.companyService.create(new CompanyRequest("C" + round, null, null)).id();
            Long targetId = f.contactService.create(
                    new ContactRequest("T", "U", "t" + round + "@example.com", null, null)).id();
            String email = "n" + round + "@example.com";
            List<Runnable> actions = List.of(
                    () -> f.companyService.delete(companyId),
                    () -> f.contactService.create(new ContactRequest("N", "M", email, null, companyId)),
                    () -> f.contactService.delete(targetId),
                    () -> f.dealService.create(new DealRequest("d", BigDecimal.ONE, null, targetId)),
                    () -> f.noteService.create(new NoteRequest(targetId, "n")));

            List<Outcome<Boolean>> outcomes = Concurrently.run(actions.size(), i -> {
                actions.get(i).run();
                return true;
            });

            assertThat(outcomes).filteredOn(o -> !o.succeeded()).allSatisfy(o -> assertThat(o.error())
                    .isInstanceOfAny(ConflictException.class, FieldValidationException.class, NotFoundException.class));
        }
        f.contactRepository.findAll().forEach(c -> assertThat(c.getCompanyId() == null
                || f.companyRepository.existsById(c.getCompanyId())).as("company of contact %d", c.getId()).isTrue());
        f.dealRepository.findAll().forEach(d -> assertThat(f.contactRepository.existsById(d.getContactId()))
                .as("contact of deal %d", d.getId()).isTrue());
        f.noteRepository.findAll().forEach(n -> assertThat(f.contactRepository.existsById(n.getContactId()))
                .as("contact of note %d", n.getId()).isTrue());
    }

    private static void assertExactlyOneWinner(List<Outcome<ContactResponse>> outcomes, String label) {
        assertThat(outcomes).as(label).filteredOn(Outcome::succeeded).hasSize(1);
        assertThat(outcomes).as(label).filteredOn(o -> !o.succeeded())
                .allSatisfy(o -> assertThat(o.error()).isInstanceOf(ConflictException.class));
    }
}
