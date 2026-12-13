package com.archivist;

import com.archivist.document.DocumentResponse;
import com.archivist.document.type.SystemKey;
import com.archivist.document.type.TypeResponse;
import com.archivist.project.ProjectResponse;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfig.class)
class ReferenceQueriesIntegrationTest extends ApiTestSupport {

    @Test
    void referencesListTheTargetsWithTitlesTypesAndCounts() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse arjun = createCharacter(token, project.id(), types, "Arjun");
        DocumentResponse maya = createCharacter(token, project.id(), types, "Maya");
        DocumentResponse chapter = createChapter(token, project.id(), types, "Chapter 1",
                content(maya.id(), arjun.id(), arjun.id()));

        get(token, "/api/documents/{id}/references", chapter.id())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].documentId").isEqualTo(arjun.id().toString())
                .jsonPath("$[0].title").isEqualTo("Arjun")
                .jsonPath("$[0].typeName").isEqualTo("Character")
                .jsonPath("$[0].systemKey").isEqualTo("CHARACTER")
                .jsonPath("$[0].mentionCount").isEqualTo(2)
                .jsonPath("$[1].title").isEqualTo("Maya")
                .jsonPath("$[1].mentionCount").isEqualTo(1);
    }

    @Test
    void referencedByListsTheSourcesWithCounts() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse arjun = createCharacter(token, project.id(), types, "Arjun");
        createChapter(token, project.id(), types, "Chapter 2", content(arjun.id()));
        createChapter(token, project.id(), types, "Chapter 1",
                content(arjun.id(), arjun.id()));

        get(token, "/api/documents/{id}/referenced-by", arjun.id())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].title").isEqualTo("Chapter 1")
                .jsonPath("$[0].typeName").isEqualTo("Chapter")
                .jsonPath("$[0].mentionCount").isEqualTo(2)
                .jsonPath("$[1].title").isEqualTo("Chapter 2")
                .jsonPath("$[1].mentionCount").isEqualTo(1);
    }

    @Test
    void renamingATargetShowsTheNewTitleWithTheSameId() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse arjun = createCharacter(token, project.id(), types, "Arjun");
        DocumentResponse chapter = createChapter(token, project.id(), types, "Chapter 1",
                content(arjun.id()));

        patch(token, "/api/documents/{id}", Map.of("title", "Aaron"), arjun.id())
                .expectStatus().isOk();

        get(token, "/api/documents/{id}/references", chapter.id())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].documentId").isEqualTo(arjun.id().toString())
                .jsonPath("$[0].title").isEqualTo("Aaron");
        get(token, "/api/documents/{id}/referenced-by", arjun.id())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1)
                .jsonPath("$[0].documentId").isEqualTo(chapter.id().toString());
    }

    @Test
    void targetsAreOrderedByTypeThenTitleNotByTheOrderTheyAppearInTheText() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse arjun = createCharacter(token, project.id(), types, "Arjun");
        DocumentResponse city = createDocument(token, project.id(),
                typeId(types, SystemKey.LOCATION), "Kairan City",
                Map.of("region", "Northern Kingdom"), null);
        DocumentResponse chapter = createChapter(token, project.id(), types, "Chapter 1",
                content(city.id(), arjun.id()));

        get(token, "/api/documents/{id}/references", chapter.id())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].systemKey").isEqualTo("CHARACTER")
                .jsonPath("$[0].title").isEqualTo("Arjun")
                .jsonPath("$[1].systemKey").isEqualTo("LOCATION")
                .jsonPath("$[1].title").isEqualTo("Kairan City");
    }

    @Test
    void deletedTargetsDisappearFromTheList() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse arjun = createCharacter(token, project.id(), types, "Arjun");
        DocumentResponse maya = createCharacter(token, project.id(), types, "Maya");
        DocumentResponse chapter = createChapter(token, project.id(), types, "Chapter 1",
                content(arjun.id(), maya.id()));

        delete(token, "/api/documents/{id}", maya.id()).expectStatus().isNoContent();

        get(token, "/api/documents/{id}/references", chapter.id())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1)
                .jsonPath("$[0].title").isEqualTo("Arjun");
        get(token, "/api/documents/{id}/referenced-by", maya.id())
                .expectStatus().isNotFound();
    }

    @Test
    void anotherUserOrAnAnonymousCallerGetsNothing() {
        String asha = registerAndLogin("Asha");
        String ravi = registerAndLogin("Ravi");
        ProjectResponse project = createProject(asha, "Asha's story");
        TypeResponse[] types = types(asha, project.id());
        DocumentResponse arjun = createCharacter(asha, project.id(), types, "Arjun");
        DocumentResponse chapter = createChapter(asha, project.id(), types, "Chapter 1",
                content(arjun.id()));

        get(ravi, "/api/documents/{id}/references", chapter.id()).expectStatus().isNotFound();
        get(ravi, "/api/documents/{id}/referenced-by", arjun.id()).expectStatus().isNotFound();
        get(null, "/api/documents/{id}/references", chapter.id()).expectStatus().isUnauthorized();
        get(null, "/api/documents/{id}/referenced-by", arjun.id()).expectStatus().isUnauthorized();

        get(asha, "/api/documents/{id}/referenced-by", arjun.id())
                .expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(1);
    }

    @Test
    void documentsWithoutReferencesGiveEmptyLists() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse arjun = createCharacter(token, project.id(), types, "Arjun");

        get(token, "/api/documents/{id}/references", arjun.id())
                .expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(0);
        get(token, "/api/documents/{id}/referenced-by", arjun.id())
                .expectStatus().isOk()
                .expectBody().jsonPath("$.length()").isEqualTo(0);
    }
}