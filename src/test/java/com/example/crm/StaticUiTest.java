package com.example.crm;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

/** The UI is served as static resources by the same app, and the API docs are reachable. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class StaticUiTest {

    @Autowired
    private TestRestTemplate rest;

    @Test
    void rootServesTheUiIndexHtml() {
        ResponseEntity<String> response = rest.getForEntity("/", String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType()).isNotNull();
        assertThat(response.getHeaders().getContentType().isCompatibleWith(MediaType.TEXT_HTML)).isTrue();
        assertThat(response.getBody())
                .contains("<main id=\"app\"")
                .contains("js/app.js")
                .contains("css/styles.css");
    }

    @Test
    void indexHtmlIsAlsoServedDirectly() {
        ResponseEntity<String> root = rest.getForEntity("/", String.class);
        ResponseEntity<String> index = rest.getForEntity("/index.html", String.class);

        assertThat(index.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(index.getBody()).isEqualTo(root.getBody());
    }

    @Test
    void scriptsAndStylesheetAreServed() {
        for (String path : new String[] {"/css/styles.css", "/js/app.js", "/js/api.js", "/js/ui.js"}) {
            assertThat(rest.getForEntity(path, String.class).getStatusCode()).as(path).isEqualTo(HttpStatus.OK);
        }
    }

    @Test
    void openApiDocsAndSwaggerUiAreServed() {
        ResponseEntity<String> docs = rest.getForEntity("/v3/api-docs", String.class);
        assertThat(docs.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(docs.getBody()).contains("/api/v1/contacts", "/api/v1/deals/{id}/stage", "/api/v1/reports/pipeline");

        assertThat(rest.getForEntity("/swagger-ui/index.html", String.class).getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }
}
