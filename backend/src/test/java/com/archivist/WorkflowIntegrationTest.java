package com.archivist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.archivist.document.DocumentResponse;
import com.archivist.document.type.SystemKey;
import com.archivist.document.type.TypeResponse;
import com.archivist.project.ProjectResponse;
import com.archivist.project.Visibility;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfig.class)
class WorkflowIntegrationTest extends ApiTestSupport {

    private static final String TYPE_MISMATCH =
            "typeId does not match a document type in this project";

    // ---------- tests ----------

    @Test
    void registrationLoginAndTokenProtection() {
        String email = "asha-" + UUID.randomUUID() + "@example.com";
        Map<String, Object> registration =
                Map.of("name", "Asha", "email", email, "password", PASSWORD);

        client.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON).body(registration)
                .exchange()
                .expectStatus().isCreated()
                .expectBody().jsonPath("$.email").isEqualTo(email);

        client.post().uri("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON).body(registration)
                .exchange()
                .expectStatus().isEqualTo(409);

        client.post().uri("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("email", email, "password", "wrong-password"))
                .exchange()
                .expectStatus().isUnauthorized();

        get(null, "/api/me").expectStatus().isUnauthorized();

        String token = login(email);
        get(token, "/api/me")
                .expectStatus().isOk()
                .expectBody().jsonPath("$.email").isEqualTo(email);
    }

    @Test
    void newProjectIsPrivateAndGetsTheFiveBuiltInTypes() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");

        assertEquals(Visibility.PRIVATE, project.visibility());

        TypeResponse[] types = types(token, project.id());
        List<SystemKey> keys = Arrays.stream(types).map(TypeResponse::systemKey).toList();
        assertEquals(List.of(SystemKey.CHARACTER, SystemKey.LOCATION, SystemKey.CHAPTER,
                SystemKey.ITEM, SystemKey.NOTE), keys);

        int characterFields = Arrays.stream(types)
                .filter(t -> t.systemKey() == SystemKey.CHARACTER)
                .findFirst().orElseThrow().fields().size();
        assertEquals(9, characterFields);
    }

    @Test
    void createsADocumentOfEveryBuiltInType() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        Map<String, Object> richText =
                Map.of("type", "doc", "content", List.of(Map.of("type", "paragraph")));

        DocumentResponse character = createDocument(token, project.id(),
                typeId(types, SystemKey.CHARACTER), "Arjun",
                Map.of("age", 24, "role", "  Protagonist  ", "status", "Alive",
                        "personality", List.of("Curious", "Ambitious")), null);
        createDocument(token, project.id(), typeId(types, SystemKey.LOCATION),
                "Kairan City", Map.of("region", "Northern Kingdom"), null);
        createDocument(token, project.id(), typeId(types, SystemKey.ITEM),
                "Dragon Blade", Map.of("item_type", "Weapon", "rarity", "Legendary"), null);
        DocumentResponse chapter = createDocument(token, project.id(),
                typeId(types, SystemKey.CHAPTER), "The Awakening",
                Map.of("chapter_number", 1), richText);
        createDocument(token, project.id(), typeId(types, SystemKey.NOTE),
                "Plot ideas", null, richText);

        assertEquals("Protagonist", character.metadata().get("role"));
        assertEquals(1, chapter.metadata().get("chapter_number"));
        assertNotNull(chapter.content());

        get(token, "/api/projects/{id}/documents", project.id())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(5)
                .jsonPath("$[0].content").doesNotExist()
                .jsonPath("$[0].metadata").doesNotExist();

        get(token, "/api/projects/{id}/documents?typeId={t}",
                project.id(), typeId(types, SystemKey.CHARACTER))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1)
                .jsonPath("$[0].title").isEqualTo("Arjun");
    }

    @Test
    void invalidDocumentsAreRejectedWithClearMessagesAndNothingIsSaved() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        UUID character = typeId(types, SystemKey.CHARACTER);
        UUID chapter = typeId(types, SystemKey.CHAPTER);

        assertRejected(token, project.id(),
                Map.of("typeId", character, "title", "X", "metadata", Map.of("status", "Zombie")),
                "Invalid option for field 'status'");
        assertRejected(token, project.id(),
                Map.of("typeId", character, "title", "X", "metadata", Map.of("age", "24")),
                "Field 'age' must be a number");
        assertRejected(token, project.id(),
                Map.of("typeId", character, "title", "X", "metadata", Map.of("power", "fire")),
                "Unknown metadata field: power");
        assertRejected(token, project.id(),
                Map.of("typeId", character, "title", "X", "content", Map.of("type", "doc")),
                "This document type does not support content");
        assertRejected(token, project.id(),
                Map.of("typeId", chapter, "title", "X", "metadata", Map.of()),
                "Required field 'chapter_number' is missing");
        assertRejected(token, project.id(),
                Map.of("typeId", UUID.randomUUID(), "title", "X"), TYPE_MISMATCH);

        get(token, "/api/projects/{id}/documents", project.id())
                .expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(0);
    }

    @Test
    void patchValidatesTheMergedResultAndKeepsTheDocumentIntactOnFailure() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());

        DocumentResponse chapter = createDocument(token, project.id(),
                typeId(types, SystemKey.CHAPTER), "The Awakening",
                Map.of("chapter_number", 1), Map.of("type", "doc"));

        patch(token, "/api/documents/{id}", Map.of("title", "The Awakening (revised)"),
                chapter.id()).expectStatus().isOk();

        Map<String, Object> erase = new HashMap<>();
        erase.put("chapter_number", null);
        patch(token, "/api/documents/{id}", Map.of("metadata", erase), chapter.id())
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.error")
                .isEqualTo("Required field 'chapter_number' is missing");

        get(token, "/api/documents/{id}", chapter.id())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.metadata.chapter_number").isEqualTo(1)
                .jsonPath("$.title").isEqualTo("The Awakening (revised)");

        DocumentResponse arjun = createDocument(token, project.id(),
                typeId(types, SystemKey.CHARACTER), "Arjun",
                Map.of("age", 24, "role", "Hero"), null);
        Map<String, Object> change = new HashMap<>();
        change.put("age", 25);
        change.put("role", null);
        patch(token, "/api/documents/{id}", Map.of("metadata", change), arjun.id())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.metadata.age").isEqualTo(25)
                .jsonPath("$.metadata.role").doesNotExist();
    }

    @Test
    void renamingADocumentKeepsItsId() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse arjun = createDocument(token, project.id(),
                typeId(types, SystemKey.CHARACTER), "Arjun", Map.of("age", 24), null);

        patch(token, "/api/documents/{id}", Map.of("title", "Aaron"), arjun.id())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(arjun.id().toString())
                .jsonPath("$.title").isEqualTo("Aaron");

        get(token, "/api/documents/{id}", arjun.id())
                .expectStatus().isOk()
                .expectBody().jsonPath("$.title").isEqualTo("Aaron");

        get(token, "/api/projects/{id}/documents", project.id())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1)
                .jsonPath("$[0].id").isEqualTo(arjun.id().toString());
    }

    @Test
    void anotherUserCanNotSeeChangeOrDeleteAnything() {
        String asha = registerAndLogin("Asha");
        String ravi = registerAndLogin("Ravi");
        ProjectResponse project = createProject(asha, "Asha's story");
        TypeResponse[] types = types(asha, project.id());
        UUID characterType = typeId(types, SystemKey.CHARACTER);
        DocumentResponse arjun = createDocument(asha, project.id(), characterType,
                "Arjun", Map.of("age", 24), null);

        get(null, "/api/projects").expectStatus().isUnauthorized();

        get(ravi, "/api/projects/{id}", project.id()).expectStatus().isNotFound();
        patch(ravi, "/api/projects/{id}", Map.of("name", "Hacked"), project.id())
                .expectStatus().isNotFound();
        delete(ravi, "/api/projects/{id}", project.id()).expectStatus().isNotFound();
        get(ravi, "/api/projects/{id}/types", project.id()).expectStatus().isNotFound();
        get(ravi, "/api/projects/{id}/documents", project.id()).expectStatus().isNotFound();
        postDocument(ravi, project.id(), Map.of("typeId", characterType, "title", "Planted"))
                .expectStatus().isNotFound();
        get(ravi, "/api/documents/{id}", arjun.id()).expectStatus().isNotFound();
        patch(ravi, "/api/documents/{id}", Map.of("title", "Hacked"), arjun.id())
                .expectStatus().isNotFound();
        delete(ravi, "/api/documents/{id}", arjun.id()).expectStatus().isNotFound();

        get(ravi, "/api/projects")
                .expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(0);

        get(asha, "/api/projects/{id}", project.id())
                .expectStatus().isOk()
                .expectBody().jsonPath("$.name").isEqualTo("Asha's story");
        get(asha, "/api/documents/{id}", arjun.id())
                .expectStatus().isOk()
                .expectBody().jsonPath("$.title").isEqualTo("Arjun");
        get(asha, "/api/projects/{id}/documents", project.id())
                .expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(1);
    }

    @Test
    void aTypeFromAnotherProjectCanNotBeUsed() {
        String asha = registerAndLogin("Asha");
        String ravi = registerAndLogin("Ravi");
        ProjectResponse ashaFirst = createProject(asha, "First");
        ProjectResponse ashaSecond = createProject(asha, "Second");
        ProjectResponse raviProject = createProject(ravi, "Ravi's");

        UUID typeFromSecondProject = typeId(types(asha, ashaSecond.id()), SystemKey.CHARACTER);
        assertRejected(asha, ashaFirst.id(),
                Map.of("typeId", typeFromSecondProject, "title", "X"), TYPE_MISMATCH);

        UUID ashaType = typeId(types(asha, ashaFirst.id()), SystemKey.CHARACTER);
        assertRejected(ravi, raviProject.id(),
                Map.of("typeId", ashaType, "title", "X"), TYPE_MISMATCH);
    }

    @Test
    void deletingADocumentAndDeletingAProjectRemoveTheirData() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse character = createDocument(token, project.id(),
                typeId(types, SystemKey.CHARACTER), "Arjun", Map.of("age", 24), null);
        DocumentResponse location = createDocument(token, project.id(),
                typeId(types, SystemKey.LOCATION), "Kairan City", null, null);

        delete(token, "/api/documents/{id}", character.id()).expectStatus().isNoContent();
        get(token, "/api/documents/{id}", character.id()).expectStatus().isNotFound();
        get(token, "/api/projects/{id}/documents", project.id())
                .expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(1);

        delete(token, "/api/projects/{id}", project.id()).expectStatus().isNoContent();
        get(token, "/api/documents/{id}", location.id()).expectStatus().isNotFound();
        get(token, "/api/projects/{id}/types", project.id()).expectStatus().isNotFound();
    }

  
}