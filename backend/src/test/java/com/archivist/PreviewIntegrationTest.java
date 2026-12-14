package com.archivist;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.archivist.document.DocumentResponse;
import com.archivist.document.type.SystemKey;
import com.archivist.document.type.TypeResponse;
import com.archivist.project.ProjectResponse;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfig.class)
class PreviewIntegrationTest extends ApiTestSupport {

    @Test
    void newProjectsMarkTheCardFieldsOfTheBuiltInTypes() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());

        assertEquals(List.of("age", "role", "faction"), cardKeys(types, SystemKey.CHARACTER));
        assertEquals(List.of("region", "description"), cardKeys(types, SystemKey.LOCATION));
        assertEquals(List.of("rarity", "item_type"), cardKeys(types, SystemKey.ITEM));
        assertEquals(List.of("chapter_number"), cardKeys(types, SystemKey.CHAPTER));
        assertEquals(List.of(), cardKeys(types, SystemKey.NOTE));
    }

    @Test
    void characterCardShowsOnlyFilledCardFieldsInOrder() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse arjun = createDocument(token, project.id(),
                typeId(types, SystemKey.CHARACTER), "Arjun",
                Map.of("age", 24, "role", "Protagonist", "status", "Alive"), null);

        get(token, "/api/documents/{id}/preview", arjun.id())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(arjun.id().toString())
                .jsonPath("$.title").isEqualTo("Arjun")
                .jsonPath("$.type.name").isEqualTo("Character")
                .jsonPath("$.type.systemKey").isEqualTo("CHARACTER")
                .jsonPath("$.fields.length()").isEqualTo(2)
                .jsonPath("$.fields[0].key").isEqualTo("age")
                .jsonPath("$.fields[0].label").isEqualTo("Age")
                .jsonPath("$.fields[0].kind").isEqualTo("NUMBER")
                .jsonPath("$.fields[0].value").isEqualTo(24)
                .jsonPath("$.fields[1].key").isEqualTo("role")
                .jsonPath("$.fields[1].value").isEqualTo("Protagonist");
    }

    @Test
    void itemCardPutsRarityBeforeTypeEvenThoughTheTemplateListsTypeFirst() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse blade = createDocument(token, project.id(),
                typeId(types, SystemKey.ITEM), "Dragon Blade",
                Map.of("item_type", "Weapon", "rarity", "Legendary"), null);

        get(token, "/api/documents/{id}/preview", blade.id())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fields.length()").isEqualTo(2)
                .jsonPath("$.fields[0].key").isEqualTo("rarity")
                .jsonPath("$.fields[0].value").isEqualTo("Legendary")
                .jsonPath("$.fields[1].key").isEqualTo("item_type")
                .jsonPath("$.fields[1].value").isEqualTo("Weapon");
    }

    @Test
    void chapterShowsItsNumberAndANoteHasAnEmptyCard() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse chapter = createChapter(token, project.id(), types, "Chapter 1", null);
        DocumentResponse note = createDocument(token, project.id(),
                typeId(types, SystemKey.NOTE), "Plot ideas", null, null);

        get(token, "/api/documents/{id}/preview", chapter.id())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.fields.length()").isEqualTo(1)
                .jsonPath("$.fields[0].key").isEqualTo("chapter_number")
                .jsonPath("$.fields[0].value").isEqualTo(1);

        get(token, "/api/documents/{id}/preview", note.id())
                .expectStatus().isOk()
                .expectBody().jsonPath("$.fields.length()").isEqualTo(0);
    }

    @Test
    void theCardShowsTheCurrentTitleAfterARename() {
        String token = registerAndLogin("Asha");
        ProjectResponse project = createProject(token, "Kingdom");
        TypeResponse[] types = types(token, project.id());
        DocumentResponse arjun = createCharacter(token, project.id(), types, "Arjun");

        patch(token, "/api/documents/{id}", Map.of("title", "Aaron"), arjun.id())
                .expectStatus().isOk();

        get(token, "/api/documents/{id}/preview", arjun.id())
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(arjun.id().toString())
                .jsonPath("$.title").isEqualTo("Aaron");
    }

    @Test
    void anotherUserOrAnAnonymousCallerGetsNothing() {
        String asha = registerAndLogin("Asha");
        String ravi = registerAndLogin("Ravi");
        ProjectResponse project = createProject(asha, "Asha's story");
        DocumentResponse arjun = createCharacter(asha, project.id(),
                types(asha, project.id()), "Arjun");

        get(ravi, "/api/documents/{id}/preview", arjun.id()).expectStatus().isNotFound();
        get(null, "/api/documents/{id}/preview", arjun.id()).expectStatus().isUnauthorized();
        get(asha, "/api/documents/{id}/preview", arjun.id()).expectStatus().isOk();
    }

    private List<String> cardKeys(TypeResponse[] types, SystemKey key) {
        return Arrays.stream(types)
                .filter(t -> t.systemKey() == key)
                .findFirst().orElseThrow()
                .fields().stream()
                .filter(f -> f.previewOrder() != null)
                .sorted(Comparator.comparingInt(TypeResponse.Field::previewOrder))
                .map(TypeResponse.Field::key)
                .toList();
    }
}