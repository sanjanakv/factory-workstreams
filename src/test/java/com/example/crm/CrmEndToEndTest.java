package com.example.crm;

import com.example.crm.repository.CompanyRepository;
import com.example.crm.repository.ContactRepository;
import com.example.crm.repository.DealRepository;
import com.example.crm.repository.NoteRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** The main user journey against the real application over HTTP. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CrmEndToEndTest {

    @Autowired
    private TestRestTemplate rest;
    @Autowired
    private CompanyRepository companyRepository;
    @Autowired
    private ContactRepository contactRepository;
    @Autowired
    private DealRepository dealRepository;
    @Autowired
    private NoteRepository noteRepository;

    @BeforeEach
    void emptyStore() {
        noteRepository.deleteAll();
        dealRepository.deleteAll();
        contactRepository.deleteAll();
        companyRepository.deleteAll();
    }

    @Test
    void companyContactDealStageChangeAndPipelineReport() {
        // Company
        ResponseEntity<JsonNode> company = send(HttpMethod.POST, "/api/v1/companies",
                Map.of("name", "Acme", "industry", "Software", "website", "https://acme.test"));
        assertThat(company.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long companyId = company.getBody().get("id").asLong();
        assertCreatedLocation(company, "/api/v1/companies/" + companyId);

        // Contact at that company; the same email in another case is rejected
        ResponseEntity<JsonNode> contact = send(HttpMethod.POST, "/api/v1/contacts", Map.of(
                "firstName", "Ada", "lastName", "Lovelace", "email", "ada@example.com", "companyId", companyId));
        assertThat(contact.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long contactId = contact.getBody().get("id").asLong();
        assertCreatedLocation(contact, "/api/v1/contacts/" + contactId);
        assertThat(contact.getBody().get("companyName").asText()).isEqualTo("Acme");

        ResponseEntity<JsonNode> duplicate = send(HttpMethod.POST, "/api/v1/contacts", Map.of(
                "firstName", "Other", "lastName", "Ada", "email", "ADA@example.com"));
        assertProblem(duplicate, HttpStatus.CONFLICT);

        ResponseEntity<JsonNode> invalid = send(HttpMethod.POST, "/api/v1/contacts", Map.of(
                "firstName", "Bad", "lastName", "Ref", "email", "bad@example.com", "companyId", 999_999));
        assertProblem(invalid, HttpStatus.BAD_REQUEST);
        assertThat(invalid.getBody().get("errors").has("companyId")).isTrue();

        assertThat(ids(send(HttpMethod.GET, "/api/v1/contacts?search=LOVELACE", null).getBody()))
                .containsExactly(contactId);

        // Deals: one defaulting to LEAD, one in PROPOSAL
        ResponseEntity<JsonNode> engine = send(HttpMethod.POST, "/api/v1/deals",
                Map.of("title", "Analytical Engine", "amount", 12000, "contactId", contactId));
        assertThat(engine.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long engineId = engine.getBody().get("id").asLong();
        assertCreatedLocation(engine, "/api/v1/deals/" + engineId);
        assertThat(engine.getBody().get("stage").asText()).isEqualTo("LEAD");
        assertThat(engine.getBody().get("contactName").asText()).isEqualTo("Ada Lovelace");

        ResponseEntity<JsonNode> notes = send(HttpMethod.POST, "/api/v1/deals",
                Map.of("title", "Notes on the Engine", "amount", 3000.50, "stage", "PROPOSAL", "contactId", contactId));
        assertThat(notes.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // Stage change
        ResponseEntity<JsonNode> won = send(HttpMethod.PATCH, "/api/v1/deals/" + engineId + "/stage",
                Map.of("stage", "WON"));
        assertThat(won.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(won.getBody().get("stage").asText()).isEqualTo("WON");

        JsonNode wonDeals = send(HttpMethod.GET, "/api/v1/deals?stage=WON&contactId=" + contactId, null).getBody();
        assertThat(ids(wonDeals)).containsExactly(engineId);

        // Pipeline report
        ResponseEntity<JsonNode> report = send(HttpMethod.GET, "/api/v1/reports/pipeline", null);
        assertThat(report.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode stages = report.getBody().get("stages");
        List<String> stageNames = new ArrayList<>();
        stages.forEach(s -> stageNames.add(s.get("stage").asText()));
        assertThat(stageNames).containsExactly("LEAD", "QUALIFIED", "PROPOSAL", "WON", "LOST");
        assertStage(stages.get(0), 0, "0");
        assertStage(stages.get(1), 0, "0");
        assertStage(stages.get(2), 1, "3000.50");
        assertStage(stages.get(3), 1, "12000");
        assertStage(stages.get(4), 0, "0");
        assertThat(report.getBody().get("totalCount").asLong()).isEqualTo(2);
        assertThat(report.getBody().get("totalAmount").decimalValue()).isEqualByComparingTo("15000.50");

        // Notes on the contact
        ResponseEntity<JsonNode> note = send(HttpMethod.POST, "/api/v1/notes",
                Map.of("contactId", contactId, "body", "Signed the contract"));
        assertThat(note.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long noteId = note.getBody().get("id").asLong();
        assertThat(ids(send(HttpMethod.GET, "/api/v1/contacts/" + contactId + "/notes", null).getBody()))
                .containsExactly(noteId);

        // Referenced records cannot be deleted; clearing references in order unblocks them
        assertProblem(send(HttpMethod.DELETE, "/api/v1/companies/" + companyId, null), HttpStatus.CONFLICT);
        assertProblem(send(HttpMethod.DELETE, "/api/v1/contacts/" + contactId, null), HttpStatus.CONFLICT);
        for (JsonNode deal : send(HttpMethod.GET, "/api/v1/deals", null).getBody()) {
            assertThat(send(HttpMethod.DELETE, "/api/v1/deals/" + deal.get("id").asLong(), null).getStatusCode())
                    .isEqualTo(HttpStatus.NO_CONTENT);
        }
        assertThat(send(HttpMethod.DELETE, "/api/v1/notes/" + noteId, null).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(send(HttpMethod.DELETE, "/api/v1/contacts/" + contactId, null).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(send(HttpMethod.DELETE, "/api/v1/companies/" + companyId, null).getStatusCode())
                .isEqualTo(HttpStatus.NO_CONTENT);
        assertProblem(send(HttpMethod.GET, "/api/v1/companies/" + companyId, null), HttpStatus.NOT_FOUND);
        assertThat(send(HttpMethod.GET, "/api/v1/reports/pipeline", null).getBody().get("totalCount").asLong())
                .isZero();
    }

    private ResponseEntity<JsonNode> send(HttpMethod method, String path, Object body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        return rest.exchange(path, method, new HttpEntity<>(body, headers), JsonNode.class);
    }

    private void assertCreatedLocation(ResponseEntity<JsonNode> created, String path) {
        URI location = created.getHeaders().getLocation();
        assertThat(location).isNotNull();
        assertThat(location.isAbsolute()).isTrue();
        assertThat(location.getPath()).isEqualTo(path);
        ResponseEntity<JsonNode> fetched = rest.getForEntity(location, JsonNode.class);
        assertThat(fetched.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(fetched.getBody()).isEqualTo(created.getBody());
    }

    private static void assertProblem(ResponseEntity<JsonNode> response, HttpStatus status) {
        assertThat(response.getStatusCode()).isEqualTo(status);
        assertThat(response.getHeaders().getContentType()).isNotNull();
        assertThat(response.getHeaders().getContentType().isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)).isTrue();
        assertThat(response.getBody().get("status").asInt()).isEqualTo(status.value());
        assertThat(response.getBody().get("detail").asText()).isNotBlank();
    }

    private static void assertStage(JsonNode stage, long count, String total) {
        assertThat(stage.get("count").asLong()).as("count of %s", stage.get("stage")).isEqualTo(count);
        assertThat(stage.get("totalAmount").decimalValue()).as("total of %s", stage.get("stage"))
                .isEqualByComparingTo(total);
    }

    private static List<Long> ids(JsonNode array) {
        List<Long> ids = new ArrayList<>();
        array.forEach(node -> ids.add(node.get("id").asLong()));
        return ids;
    }
}
