package com.example.crm.service.ws1;

import com.example.crm.dto.CompanyRequest;
import com.example.crm.dto.CompanyResponse;
import com.example.crm.dto.ContactRequest;
import com.example.crm.dto.ContactResponse;
import com.example.crm.dto.DealRequest;
import com.example.crm.dto.DealResponse;
import com.example.crm.dto.NoteRequest;
import com.example.crm.dto.NoteResponse;
import com.example.crm.dto.PipelineReport;
import com.example.crm.dto.StageSummary;
import com.example.crm.error.ConflictException;
import com.example.crm.error.FieldValidationException;
import com.example.crm.error.NotFoundException;
import com.example.crm.model.Stage;
import com.example.crm.repository.CompanyRepository;
import com.example.crm.repository.ContactRepository;
import com.example.crm.repository.DealRepository;
import com.example.crm.repository.NoteRepository;
import com.example.crm.service.CompanyService;
import com.example.crm.service.ContactService;
import com.example.crm.service.DealService;
import com.example.crm.service.NoteService;
import com.example.crm.service.PipelineReportService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class Ws1ServicesTest {

    private CompanyRepository companyRepository;
    private ContactRepository contactRepository;
    private DealRepository dealRepository;
    private NoteRepository noteRepository;
    private CompanyService companyService;
    private ContactService contactService;
    private DealService dealService;
    private NoteService noteService;
    private PipelineReportService pipelineReportService;

    @BeforeEach
    void setUp() {
        companyRepository = new CompanyRepository();
        contactRepository = new ContactRepository();
        dealRepository = new DealRepository();
        noteRepository = new NoteRepository();
        companyService = new CompanyService(companyRepository, contactRepository);
        contactService = new ContactService(contactRepository, companyRepository, dealRepository, noteRepository);
        dealService = new DealService(dealRepository, contactRepository);
        noteService = new NoteService(noteRepository, contactRepository);
        pipelineReportService = new PipelineReportService(dealRepository);
    }

    private ContactResponse contact(String first, String last, String email, Long companyId) {
        return contactService.create(new ContactRequest(first, last, email, null, companyId));
    }

    @Test
    void companyCrudAndDeleteBlockedByContact() {
        CompanyResponse acme = companyService.create(new CompanyRequest("Acme", "Tools", "https://acme.test"));
        assertThat(acme.id()).isNotNull();
        assertThat(acme.createdAt()).isNotNull();

        CompanyResponse renamed = companyService.update(acme.id(), new CompanyRequest("Acme Inc", null, null));
        assertThat(renamed.name()).isEqualTo("Acme Inc");
        assertThat(renamed.createdAt()).isEqualTo(acme.createdAt());

        ContactResponse ada = contact("Ada", "Lovelace", "ada@example.com", acme.id());
        assertThat(ada.companyName()).isEqualTo("Acme Inc");
        assertThatThrownBy(() -> companyService.delete(acme.id())).isInstanceOf(ConflictException.class);

        contactService.delete(ada.id());
        companyService.delete(acme.id());
        assertThatThrownBy(() -> companyService.findById(acme.id())).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> companyService.delete(acme.id())).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> companyService.update(99L, new CompanyRequest("X", null, null)))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void contactRejectsUnknownCompanyAndDuplicateEmailIgnoringCase() {
        assertThatThrownBy(() -> contact("A", "B", "a@b.com", 42L))
                .isInstanceOfSatisfying(FieldValidationException.class,
                        e -> assertThat(e.getErrors()).containsOnlyKeys("companyId"));

        ContactResponse ada = contact("Ada", "Lovelace", "ada@example.com", null);
        ContactResponse alan = contact("Alan", "Turing", "alan@example.com", null);
        assertThat(ada.companyName()).isNull();
        assertThatThrownBy(() -> contact("Other", "Ada", "ADA@Example.com", null))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> contactService.update(alan.id(),
                new ContactRequest("Alan", "Turing", "Ada@example.COM", null, null)))
                .isInstanceOf(ConflictException.class);

        ContactResponse sameEmailOtherCase = contactService.update(ada.id(),
                new ContactRequest("Ada", "King", "ADA@example.com", "123", null));
        assertThat(sameEmailOtherCase.lastName()).isEqualTo("King");
        assertThat(sameEmailOtherCase.createdAt()).isEqualTo(ada.createdAt());
        assertThatThrownBy(() -> contactService.update(99L,
                new ContactRequest("X", "Y", "x@y.com", null, null))).isInstanceOf(NotFoundException.class);
    }

    @Test
    void contactSearchMatchesNamesAndEmail() {
        ContactResponse ada = contact("Ada", "Lovelace", "ada@example.com", null);
        ContactResponse alan = contact("Alan", "Turing", "alan@bletchley.org", null);

        assertThat(contactService.findAll(null)).extracting(ContactResponse::id).containsExactly(ada.id(), alan.id());
        assertThat(contactService.findAll("  ")).hasSize(2);
        assertThat(contactService.findAll("ADA LOVE")).extracting(ContactResponse::id).containsExactly(ada.id());
        assertThat(contactService.findAll("turing")).extracting(ContactResponse::id).containsExactly(alan.id());
        assertThat(contactService.findAll("BLETCHLEY")).extracting(ContactResponse::id).containsExactly(alan.id());
        assertThat(contactService.findAll("a")).hasSize(2);
        assertThat(contactService.findAll("zzz")).isEmpty();
    }

    @Test
    void dealsFiltersStageChangesAndContactDeleteBlocked() {
        ContactResponse ada = contact("Ada", "Lovelace", "ada@example.com", null);
        ContactResponse alan = contact("Alan", "Turing", "alan@example.com", null);

        assertThatThrownBy(() -> dealService.create(new DealRequest("X", BigDecimal.ONE, null, 99L)))
                .isInstanceOfSatisfying(FieldValidationException.class,
                        e -> assertThat(e.getErrors()).containsOnlyKeys("contactId"));

        DealResponse d1 = dealService.create(new DealRequest("Engine", new BigDecimal("100.50"), null, ada.id()));
        DealResponse d2 = dealService.create(new DealRequest("Bombe", new BigDecimal("200"), Stage.PROPOSAL, alan.id()));
        assertThat(d1.stage()).isEqualTo(Stage.LEAD);
        assertThat(d1.contactName()).isEqualTo("Ada Lovelace");
        assertThat(d1.updatedAt()).isEqualTo(d1.createdAt());

        assertThat(dealService.findAll(null, null)).extracting(DealResponse::id).containsExactly(d1.id(), d2.id());
        assertThat(dealService.findAll(Stage.PROPOSAL, null)).extracting(DealResponse::id).containsExactly(d2.id());
        assertThat(dealService.findAll(null, ada.id())).extracting(DealResponse::id).containsExactly(d1.id());
        assertThat(dealService.findAll(Stage.PROPOSAL, ada.id())).isEmpty();

        DealResponse kept = dealService.update(d2.id(), new DealRequest("Bombe 2", BigDecimal.TEN, null, alan.id()));
        assertThat(kept.stage()).isEqualTo(Stage.PROPOSAL);
        assertThat(kept.createdAt()).isEqualTo(d2.createdAt());

        DealResponse won = dealService.updateStage(d1.id(), Stage.WON);
        assertThat(won.stage()).isEqualTo(Stage.WON);
        assertThat(won.updatedAt()).isAfterOrEqualTo(d1.updatedAt());
        assertThat(won.title()).isEqualTo("Engine");
        assertThatThrownBy(() -> dealService.updateStage(99L, Stage.WON)).isInstanceOf(NotFoundException.class);

        assertThatThrownBy(() -> contactService.delete(ada.id())).isInstanceOf(ConflictException.class);
        dealService.delete(d1.id());
        assertThatThrownBy(() -> dealService.findById(d1.id())).isInstanceOf(NotFoundException.class);
        contactService.delete(ada.id());
        assertThatThrownBy(() -> contactService.findById(ada.id())).isInstanceOf(NotFoundException.class);
    }

    @Test
    void notesNewestFirstAndBlockContactDelete() {
        ContactResponse ada = contact("Ada", "Lovelace", "ada@example.com", null);
        ContactResponse alan = contact("Alan", "Turing", "alan@example.com", null);
        NoteResponse first = noteService.create(new NoteRequest(ada.id(), "first"));
        NoteResponse second = noteService.create(new NoteRequest(ada.id(), "second"));
        noteService.create(new NoteRequest(alan.id(), "other"));

        assertThat(noteService.findByContactId(ada.id())).extracting(NoteResponse::id)
                .containsExactly(second.id(), first.id());
        assertThat(noteService.findAll()).hasSize(3);
        assertThatThrownBy(() -> noteService.findByContactId(99L)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> noteService.create(new NoteRequest(99L, "x")))
                .isInstanceOf(FieldValidationException.class);

        NoteResponse edited = noteService.update(first.id(), new NoteRequest(ada.id(), "edited"));
        assertThat(edited.body()).isEqualTo("edited");
        assertThat(edited.createdAt()).isEqualTo(first.createdAt());

        assertThatThrownBy(() -> contactService.delete(ada.id())).isInstanceOf(ConflictException.class);
        noteService.delete(first.id());
        noteService.delete(second.id());
        contactService.delete(ada.id());
        assertThatThrownBy(() -> noteService.delete(first.id())).isInstanceOf(NotFoundException.class);
    }

    @Test
    void pipelineReportHasEveryStageInOrder() {
        PipelineReport empty = pipelineReportService.getPipelineReport();
        assertThat(empty.stages()).extracting(StageSummary::stage).containsExactly(Stage.values());
        assertThat(empty.totalCount()).isZero();
        assertThat(empty.totalAmount()).isEqualByComparingTo("0");

        ContactResponse ada = contact("Ada", "Lovelace", "ada@example.com", null);
        dealService.create(new DealRequest("a", new BigDecimal("10000.00"), null, ada.id()));
        dealService.create(new DealRequest("b", new BigDecimal("5000"), Stage.LEAD, ada.id()));
        dealService.create(new DealRequest("c", new BigDecimal("8000"), Stage.PROPOSAL, ada.id()));
        dealService.create(new DealRequest("d", new BigDecimal("12000"), Stage.WON, ada.id()));

        PipelineReport report = pipelineReportService.getPipelineReport();
        assertThat(report.stages()).extracting(StageSummary::stage).containsExactly(Stage.values());
        assertThat(report.stages()).extracting(StageSummary::count).containsExactly(2L, 0L, 1L, 1L, 0L);
        assertThat(report.stages().get(0).totalAmount()).isEqualByComparingTo("15000");
        assertThat(report.stages().get(1).totalAmount()).isEqualByComparingTo("0");
        assertThat(report.totalCount()).isEqualTo(4);
        assertThat(report.totalAmount()).isEqualByComparingTo("35000");
    }

    @Test
    void concurrentCreatesWithSameEmailKeepOnlyOne() throws Exception {
        int threads = 16;
        List<Callable<Boolean>> tasks = new ArrayList<>();
        CountDownLatch start = new CountDownLatch(1);
        for (int i = 0; i < threads; i++) {
            String email = (i % 2 == 0 ? "dup@example.com" : "DUP@example.com");
            tasks.add(() -> {
                start.await();
                try {
                    contact("T", "U", email, null);
                    return true;
                } catch (ConflictException e) {
                    return false;
                }
            });
        }
        long successes = runConcurrently(tasks, start).stream().filter(Boolean::booleanValue).count();
        assertThat(successes).isEqualTo(1);
        assertThat(contactRepository.count()).isEqualTo(1);
    }

    @Test
    void concurrentDeleteAndReferenceNeverLeaveOrphans() throws Exception {
        for (int round = 0; round < 200; round++) {
            CompanyResponse company = companyService.create(new CompanyRequest("C" + round, null, null));
            ContactResponse target = contact("T", "U", "t" + round + "@example.com", null);
            CountDownLatch start = new CountDownLatch(1);
            int r = round;
            List<Callable<Boolean>> tasks = List.of(
                    swallow(start, () -> companyService.delete(company.id())),
                    swallow(start, () -> contact("N", "M", "n" + r + "@example.com", company.id())),
                    swallow(start, () -> contactService.delete(target.id())),
                    swallow(start, () -> dealService.create(new DealRequest("d", BigDecimal.ONE, null, target.id()))),
                    swallow(start, () -> noteService.create(new NoteRequest(target.id(), "n"))));
            runConcurrently(tasks, start);
        }
        contactRepository.findAll().forEach(c ->
                assertThat(c.getCompanyId() == null || companyRepository.existsById(c.getCompanyId())).isTrue());
        dealRepository.findAll().forEach(d -> assertThat(contactRepository.existsById(d.getContactId())).isTrue());
        noteRepository.findAll().forEach(n -> assertThat(contactRepository.existsById(n.getContactId())).isTrue());
    }

    private static Callable<Boolean> swallow(CountDownLatch start, Runnable action) {
        return () -> {
            start.await();
            try {
                action.run();
                return true;
            } catch (ConflictException | FieldValidationException | NotFoundException e) {
                return false;
            }
        };
    }

    private static List<Boolean> runConcurrently(List<Callable<Boolean>> tasks, CountDownLatch start)
            throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
        try {
            List<Future<Boolean>> futures = new ArrayList<>();
            for (Callable<Boolean> task : tasks) {
                futures.add(pool.submit(task));
            }
            start.countDown();
            List<Boolean> results = new ArrayList<>();
            for (Future<Boolean> future : futures) {
                results.add(future.get(10, TimeUnit.SECONDS));
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }
}
