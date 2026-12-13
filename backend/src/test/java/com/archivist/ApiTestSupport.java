package com.archivist;

import com.archivist.auth.LoginResponse;
import com.archivist.document.DocumentResponse;
import com.archivist.document.type.SystemKey;
import com.archivist.document.type.TypeResponse;
import com.archivist.project.ProjectResponse;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.client.RestTestClient;

abstract class ApiTestSupport {

    protected static final String PASSWORD = "password123";

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private DataSource dataSource;

    protected RestTestClient client;
    private JdbcTemplate jdbc;

    @BeforeEach
    void setUpClient() {
        client = RestTestClient.bindToServer().baseUrl("http://localhost:" + port).build();
        jdbc = new JdbcTemplate(dataSource);
    }

    // ---------- accounts, projects, types ----------

    protected String registerAndLogin(String name) {
        String email = name.toLowerCase(Locale.ROOT) + "-" + UUID.randomUUID() + "@example.com";
        client.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("name", name, "email", email, "password", PASSWORD))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(Void.class);
        return login(email);
    }

    protected String login(String email) {
        LoginResponse response = client.post().uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("email", email, "password", PASSWORD))
                .exchange()
                .expectStatus().isOk()
                .expectBody(LoginResponse.class)
                .returnResult()
                .getResponseBody();
        return response.token();
    }

    protected ProjectResponse createProject(String token, String name) {
        return client.post().uri("/api/projects")
                .headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("name", name, "description", "integration test"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(ProjectResponse.class)
                .returnResult()
                .getResponseBody();
    }

    protected TypeResponse[] types(String token, UUID projectId) {
        return client.get().uri("/api/projects/{id}/types", projectId)
                .headers(h -> h.setBearerAuth(token))
                .exchange()
                .expectStatus().isOk()
                .expectBody(TypeResponse[].class)
                .returnResult()
                .getResponseBody();
    }

    protected UUID typeId(TypeResponse[] types, SystemKey key) {
        return Arrays.stream(types)
                .filter(t -> t.systemKey() == key)
                .findFirst().orElseThrow().id();
    }

    // ---------- documents ----------

    protected DocumentResponse createDocument(String token, UUID projectId, UUID typeId,
                                              String title, Map<String, Object> metadata,
                                              Map<String, Object> content) {
        Map<String, Object> body = new HashMap<>();
        body.put("typeId", typeId);
        body.put("title", title);
        if (metadata != null) {
            body.put("metadata", metadata);
        }
        if (content != null) {
            body.put("content", content);
        }
        return client.post().uri("/api/projects/{id}/documents", projectId)
                .headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(DocumentResponse.class)
                .returnResult()
                .getResponseBody();
    }

    protected DocumentResponse createCharacter(String token, UUID projectId,
                                               TypeResponse[] types, String title) {
        return createDocument(token, projectId, typeId(types, SystemKey.CHARACTER),
                title, Map.of("age", 24), null);
    }

    protected DocumentResponse createChapter(String token, UUID projectId, TypeResponse[] types,
                                             String title, Map<String, Object> content) {
        return createDocument(token, projectId, typeId(types, SystemKey.CHAPTER),
                title, Map.of("chapter_number", 1), content);
    }

    protected DocumentResponse getDocument(String token, UUID documentId) {
        return get(token, "/api/documents/{id}", documentId)
                .expectStatus().isOk()
                .expectBody(DocumentResponse.class)
                .returnResult()
                .getResponseBody();
    }

    // ---------- raw requests that return the response for assertions ----------

    protected RestTestClient.ResponseSpec postDocument(String token, UUID projectId,
                                                       Map<String, Object> body) {
        return client.post().uri("/api/projects/{id}/documents", projectId)
                .headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange();
    }

    protected void assertRejected(String token, UUID projectId, Map<String, Object> body,
                                  String expectedMessage) {
        postDocument(token, projectId, body)
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.error").isEqualTo(expectedMessage);
    }

    protected RestTestClient.ResponseSpec get(String token, String path, Object... vars) {
        return client.get().uri(path, vars)
                .headers(h -> {
                    if (token != null) {
                        h.setBearerAuth(token);
                    }
                })
                .exchange();
    }

    protected RestTestClient.ResponseSpec patch(String token, String path,
                                                Map<String, Object> body, Object... vars) {
        return client.patch().uri(path, vars)
                .headers(h -> h.setBearerAuth(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .exchange();
    }

    protected RestTestClient.ResponseSpec delete(String token, String path, Object... vars) {
        return client.delete().uri(path, vars)
                .headers(h -> h.setBearerAuth(token))
                .exchange();
    }

    // ---------- editor content and the reference catalogue ----------

    /** A tiny editor document: one paragraph with some text, then one mention per target. */
    protected Map<String, Object> richText(String text, UUID... targets) {
        List<Object> inline = new ArrayList<>();
        inline.add(Map.of("type", "text", "text", text));
        for (UUID target : targets) {
            inline.add(Map.of("type", "reference",
                    "attrs", Map.of("targetId", target.toString(), "label", "label")));
        }
        return Map.of("type", "doc",
                "content", List.of(Map.of("type", "paragraph", "content", inline)));
    }

    protected Map<String, Object> content(UUID... targets) {
        return richText("Words. ", targets);
    }

    /** What the reference table holds for one source document: target id to mention count. */
    protected Map<UUID, Integer> catalogue(UUID sourceDocumentId) {
        Map<UUID, Integer> rows = new HashMap<>();
        jdbc.query("SELECT target_document_id, mention_count FROM document_references "
                        + "WHERE source_document_id = ?",
                rs -> {
                    rows.put(rs.getObject("target_document_id", UUID.class),
                            rs.getInt("mention_count"));
                },
                sourceDocumentId);
        return rows;
    }
}