package com.archivist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest
@Import(TestcontainersConfig.class)
class DatabaseConstraintsTest {

    private record Workspace(UUID userId, UUID projectId, UUID typeId) {
    }

    @Autowired
    private DataSource dataSource;

    private JdbcTemplate jdbc;
    private final List<UUID> createdUsers = new ArrayList<>();

    @BeforeEach
    void setUp() {
        jdbc = new JdbcTemplate(dataSource);
    }

    @AfterEach
    void cleanUp() {
        for (UUID userId : createdUsers) {
            jdbc.update("DELETE FROM users WHERE id = ?", userId);
        }
        createdUsers.clear();
    }

    // ---------- tests ----------

    @Test
    void aReferenceBetweenDocumentsOfTheSameProjectIsAccepted() {
        Workspace w = newWorkspace();
        UUID chapter = newDocument(w, "Chapter 1");
        UUID city = newDocument(w, "Kairan City");

        newReference(w.projectId(), chapter, city, 2);

        Integer count = jdbc.queryForObject(
                "SELECT mention_count FROM document_references "
                        + "WHERE source_document_id = ? AND target_document_id = ?",
                Integer.class, chapter, city);
        assertEquals(2, count);
    }

    @Test
    void aReferenceAcrossProjectsIsRefused() {
        Workspace first = newWorkspace();
        Workspace second = newProjectFor(first.userId());
        UUID chapter = newDocument(first, "Chapter 1");
        UUID foreign = newDocument(second, "Somewhere else");

        assertThrows(DataIntegrityViolationException.class,
                () -> newReference(first.projectId(), chapter, foreign, 1));
        assertEquals(0, countReferencesFrom(chapter));
    }

    @Test
    void aDocumentCanNotUseATypeFromAnotherProject() {
        Workspace first = newWorkspace();
        Workspace second = newProjectFor(first.userId());

        assertThrows(DataIntegrityViolationException.class, () -> jdbc.update(
                "INSERT INTO documents (id, project_id, type_id, title, created_at, updated_at) "
                        + "VALUES (?, ?, ?, 'X', now(), now())",
                UUID.randomUUID(), first.projectId(), second.typeId()));
    }

    @Test
    void theSamePairCanNotBeStoredTwice() {
        Workspace w = newWorkspace();
        UUID chapter = newDocument(w, "Chapter 1");
        UUID city = newDocument(w, "Kairan City");
        newReference(w.projectId(), chapter, city, 1);

        assertThrows(DataIntegrityViolationException.class,
                () -> newReference(w.projectId(), chapter, city, 3));
    }

    @Test
    void aDocumentCanNotReferenceItself() {
        Workspace w = newWorkspace();
        UUID chapter = newDocument(w, "Chapter 1");

        assertThrows(DataIntegrityViolationException.class,
                () -> newReference(w.projectId(), chapter, chapter, 1));
    }

    @Test
    void aMentionCountBelowOneIsRefused() {
        Workspace w = newWorkspace();
        UUID chapter = newDocument(w, "Chapter 1");
        UUID city = newDocument(w, "Kairan City");

        assertThrows(DataIntegrityViolationException.class,
                () -> newReference(w.projectId(), chapter, city, 0));
    }

    @Test
    void deletingTheTargetRemovesTheReferenceButKeepsTheSource() {
        Workspace w = newWorkspace();
        UUID chapter = newDocument(w, "Chapter 1");
        UUID city = newDocument(w, "Kairan City");
        newReference(w.projectId(), chapter, city, 1);

        jdbc.update("DELETE FROM documents WHERE id = ?", city);

        assertEquals(0, countReferencesFrom(chapter));
        Integer remaining = jdbc.queryForObject(
                "SELECT count(*) FROM documents WHERE id = ?", Integer.class, chapter);
        assertEquals(1, remaining);
    }

    @Test
    void deletingTheSourceRemovesItsReferences() {
        Workspace w = newWorkspace();
        UUID chapter = newDocument(w, "Chapter 1");
        UUID city = newDocument(w, "Kairan City");
        newReference(w.projectId(), chapter, city, 1);

        jdbc.update("DELETE FROM documents WHERE id = ?", chapter);

        assertEquals(0, countReferencesFrom(chapter));
    }

    @Test
    void deletingTheProjectRemovesItsDocumentsAndReferences() {
        Workspace w = newWorkspace();
        UUID chapter = newDocument(w, "Chapter 1");
        UUID city = newDocument(w, "Kairan City");
        newReference(w.projectId(), chapter, city, 1);

        jdbc.update("DELETE FROM projects WHERE id = ?", w.projectId());

        Integer documents = jdbc.queryForObject(
                "SELECT count(*) FROM documents WHERE project_id = ?", Integer.class, w.projectId());
        Integer references = jdbc.queryForObject(
                "SELECT count(*) FROM document_references WHERE project_id = ?",
                Integer.class, w.projectId());
        assertEquals(0, documents);
        assertEquals(0, references);
    }

    @Test
    void newDocumentsStartAtVersionZero() {
        Workspace w = newWorkspace();
        UUID chapter = newDocument(w, "Chapter 1");

        Long version = jdbc.queryForObject(
                "SELECT version FROM documents WHERE id = ?", Long.class, chapter);

        assertEquals(0L, version);
    }

    // ---------- helpers ----------

    private Workspace newWorkspace() {
        UUID userId = UUID.randomUUID();
        jdbc.update("INSERT INTO users (id, name, email, password_hash, created_at) "
                + "VALUES (?, 'Test', ?, 'x', now())", userId, userId + "@test.local");
        createdUsers.add(userId);
        return newProjectFor(userId);
    }

    private Workspace newProjectFor(UUID userId) {
        UUID projectId = UUID.randomUUID();
        UUID typeId = UUID.randomUUID();
        jdbc.update("INSERT INTO projects (id, name, owner_id, visibility, created_at, updated_at) "
                + "VALUES (?, 'Project', ?, 'PRIVATE', now(), now())", projectId, userId);
        jdbc.update("INSERT INTO document_types (id, project_id, system_key, name, created_at, updated_at) "
                + "VALUES (?, ?, NULL, 'Type', now(), now())", typeId, projectId);
        return new Workspace(userId, projectId, typeId);
    }

    private UUID newDocument(Workspace w, String title) {
        UUID id = UUID.randomUUID();
        jdbc.update("INSERT INTO documents (id, project_id, type_id, title, created_at, updated_at) "
                + "VALUES (?, ?, ?, ?, now(), now())", id, w.projectId(), w.typeId(), title);
        return id;
    }

    private void newReference(UUID projectId, UUID source, UUID target, int mentionCount) {
        jdbc.update("INSERT INTO document_references (id, project_id, source_document_id, "
                + "target_document_id, kind, mention_count, created_at, updated_at) "
                + "VALUES (?, ?, ?, ?, 'MENTION', ?, now(), now())",
                UUID.randomUUID(), projectId, source, target, mentionCount);
    }

    private int countReferencesFrom(UUID source) {
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM document_references WHERE source_document_id = ?",
                Integer.class, source);
        return count == null ? 0 : count;
    }
}