package com.archivist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.archivist.document.DocumentResponse;
import com.archivist.document.type.TypeResponse;
import com.archivist.project.ProjectResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfig.class)
class ReferencesIntegrationTest extends ApiTestSupport {

    private static final String MISSING_PREFIX =
            "References point to documents that do not exist in this project: ";
    private static final String CONFLICT_MESSAGE =
            "The document was changed by someone else. Reload it and try again.";

    @Test
    void savingContentCreatesOneCatalogueRowPerTarget() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse arjun = createCharacter(token, project.id(), types, "Arjun");
        DocumentResponse maya = createCharacter(token, project.id(), types, "Maya");

        DocumentResponse chapter = createChapter(token, project.id(), types, "Chapter 1",
                content(arjun.id(), arjun.id(), maya.id()));

        assertEquals(Map.of(arjun.id(), 2, maya.id(), 1), catalogue(chapter.id()));
    }

    @Test
    void editingContentUpdatesCountsAddsAndRemovesRows() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse arjun = createCharacter(token, project.id(), types, "Arjun");
        DocumentResponse maya = createCharacter(token, project.id(), types, "Maya");
        DocumentResponse kael = createCharacter(token, project.id(), types, "Kael");
        DocumentResponse chapter = createChapter(token, project.id(), types, "Chapter 1",
                content(arjun.id(), arjun.id(), maya.id()));

        patch(token, "/api/documents/{id}",
                Map.of("content", content(arjun.id(), arjun.id(), arjun.id(), kael.id())),
                chapter.id()).expectStatus().isOk();

        assertEquals(Map.of(arjun.id(), 3, kael.id(), 1), catalogue(chapter.id()));
    }

    @Test
    void removingAllMentionsEmptiesTheCatalogue() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse arjun = createCharacter(token, project.id(), types, "Arjun");
        DocumentResponse chapter = createChapter(token, project.id(), types, "Chapter 1",
                content(arjun.id()));

        patch(token, "/api/documents/{id}", Map.of("content", content()), chapter.id())
                .expectStatus().isOk();

        assertTrue(catalogue(chapter.id()).isEmpty());
    }

    @Test
    void aNewMentionOfAMissingDocumentIsRefusedAndNothingIsChanged() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse arjun = createCharacter(token, project.id(), types, "Arjun");
        DocumentResponse chapter = createChapter(token, project.id(), types, "Chapter 1",
                content(arjun.id()));
        DocumentResponse before = getDocument(token, chapter.id());
        UUID missing = UUID.randomUUID();

        patch(token, "/api/documents/{id}",
                Map.of("content", content(arjun.id(), missing)), chapter.id())
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.error").isEqualTo(MISSING_PREFIX + "[" + missing + "]");

        DocumentResponse after = getDocument(token, chapter.id());
        assertEquals(before.version(), after.version());
        assertEquals(before.content(), after.content());
        assertEquals(Map.of(arjun.id(), 1), catalogue(chapter.id()));
    }

    @Test
    void aMentionOfADocumentInAnotherProjectIsRefused() {
        String token = registerAndLogin("Asha");
        ProjectResponse first = createProject(token, "First");
        ProjectResponse second = createProject(token, "Second");
        DocumentResponse foreign = createCharacter(token, second.id(),
                types(token, second.id()), "Elsewhere");
        TypeResponse[] firstTypes = types(token, first.id());
        DocumentResponse chapter = createChapter(token, first.id(), firstTypes, "Chapter 1", null);

        patch(token, "/api/documents/{id}", Map.of("content", content(foreign.id())), chapter.id())
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.error")
                .isEqualTo(MISSING_PREFIX + "[" + foreign.id() + "]");

        assertTrue(catalogue(chapter.id()).isEmpty());
    }

    @Test
    void aMentionOfAnotherUsersDocumentIsRefusedWithTheSameMessage() {
        String asha = registerAndLogin("Asha");
        String ravi = registerAndLogin("Ravi");
        ProjectResponse ashaProject = createProject(asha, "Asha's");
        ProjectResponse raviProject = createProject(ravi, "Ravi's");
        DocumentResponse secret = createCharacter(ravi, raviProject.id(),
                types(ravi, raviProject.id()), "Secret");
        DocumentResponse chapter = createChapter(asha, ashaProject.id(),
                types(asha, ashaProject.id()), "Chapter 1", null);

        patch(asha, "/api/documents/{id}", Map.of("content", content(secret.id())), chapter.id())
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.error")
                .isEqualTo(MISSING_PREFIX + "[" + secret.id() + "]");

        assertTrue(catalogue(chapter.id()).isEmpty());
    }

    @Test
    void anOldDeadMentionIsToleratedButNewMissingOnesAreStillRefused() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse arjun = createCharacter(token, project.id(), types, "Arjun");
        DocumentResponse maya = createCharacter(token, project.id(), types, "Maya");
        DocumentResponse chapter = createChapter(token, project.id(), types, "Chapter 1",
                content(arjun.id(), maya.id()));

        delete(token, "/api/documents/{id}", maya.id()).expectStatus().isNoContent();
        assertEquals(Map.of(arjun.id(), 1), catalogue(chapter.id()));

        patch(token, "/api/documents/{id}",
                Map.of("content", richText("Fixed a typo.", arjun.id(), maya.id())),
                chapter.id()).expectStatus().isOk();
        assertEquals(Map.of(arjun.id(), 1), catalogue(chapter.id()));

        UUID missing = UUID.randomUUID();
        patch(token, "/api/documents/{id}",
                Map.of("content", content(arjun.id(), maya.id(), missing)), chapter.id())
                .expectStatus().isBadRequest()
                .expectBody().jsonPath("$.error").isEqualTo(MISSING_PREFIX + "[" + missing + "]");
    }

    @Test
    void aMentionOfTheDocumentItselfIsIgnored() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse arjun = createCharacter(token, project.id(), types, "Arjun");
        DocumentResponse chapter = createChapter(token, project.id(), types, "Chapter 1", null);

        patch(token, "/api/documents/{id}",
                Map.of("content", content(chapter.id(), arjun.id())), chapter.id())
                .expectStatus().isOk();

        assertEquals(Map.of(arjun.id(), 1), catalogue(chapter.id()));
    }

    @Test
    void deletingATargetRemovesItsRowButTheSourceStillLoads() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse arjun = createCharacter(token, project.id(), types, "Arjun");
        DocumentResponse chapter = createChapter(token, project.id(), types, "Chapter 1",
                content(arjun.id()));

        delete(token, "/api/documents/{id}", arjun.id()).expectStatus().isNoContent();

        assertTrue(catalogue(chapter.id()).isEmpty());
        get(token, "/api/documents/{id}", chapter.id())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.content[0].content[1].attrs.targetId")
                .isEqualTo(arjun.id().toString());
    }

    @Test
    void deletingTheSourceRemovesItsRowsButNotTheTarget() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse arjun = createCharacter(token, project.id(), types, "Arjun");
        DocumentResponse chapter = createChapter(token, project.id(), types, "Chapter 1",
                content(arjun.id()));

        delete(token, "/api/documents/{id}", chapter.id()).expectStatus().isNoContent();

        assertTrue(catalogue(chapter.id()).isEmpty());
        get(token, "/api/documents/{id}", arjun.id()).expectStatus().isOk();
    }

    @Test
    void renamingDocumentsDoesNotChangeTheCatalogue() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse arjun = createCharacter(token, project.id(), types, "Arjun");
        DocumentResponse chapter = createChapter(token, project.id(), types, "Chapter 1",
                content(arjun.id()));

        patch(token, "/api/documents/{id}", Map.of("title", "Aaron"), arjun.id())
                .expectStatus().isOk();
        patch(token, "/api/documents/{id}", Map.of("title", "Chapter One"), chapter.id())
                .expectStatus().isOk();

        assertEquals(Map.of(arjun.id(), 1), catalogue(chapter.id()));
        assertEquals("Aaron", getDocument(token, arjun.id()).title());
    }

    @Test
    void aStaleVersionIsRefusedWithAConflict() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse chapter = createChapter(token, project.id(), types, "Chapter 1", null);
        assertEquals(0L, chapter.version());

        patch(token, "/api/documents/{id}",
                Map.of("title", "Second save", "version", chapter.version()), chapter.id())
                .expectStatus().isOk()
                .expectBody().jsonPath("$.version").isEqualTo(1);

        patch(token, "/api/documents/{id}",
                Map.of("title", "Stale save", "version", chapter.version()), chapter.id())
                .expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.error").isEqualTo(CONFLICT_MESSAGE);

        assertEquals("Second save", getDocument(token, chapter.id()).title());

        patch(token, "/api/documents/{id}", Map.of("title", "No version sent"), chapter.id())
                .expectStatus().isOk();
    }

    @Test
    void simultaneousSavesAreNeverSilentlyLost() throws Exception {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse chapter = createChapter(token, project.id(), types, "Chapter 1", null);

        int attempts = 8;
        ExecutorService pool = Executors.newFixedThreadPool(attempts);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        for (int i = 0; i < attempts; i++) {
            String title = "Title " + i;
            results.add(pool.submit(() -> {
                start.await();
                AtomicInteger status = new AtomicInteger();
                patch(token, "/api/documents/{id}", Map.of("title", title), chapter.id())
                        .expectStatus().value(status::set);
                return status.get();
            }));
        }
        start.countDown();

        int succeeded = 0;
        for (Future<Integer> result : results) {
            int status = result.get(60, TimeUnit.SECONDS);
            assertTrue(status == 200 || status == 409, "unexpected status " + status);
            if (status == 200) {
                succeeded++;
            }
        }
        pool.shutdown();

        assertTrue(succeeded >= 1);
        assertEquals((long) succeeded, getDocument(token, chapter.id()).version());
    }
}