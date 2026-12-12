package com.archivist.document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.archivist.common.ValidationFailedException;
import com.archivist.document.type.DocumentType;
import com.archivist.document.type.DocumentTypeFieldRepository;
import com.archivist.document.type.DocumentTypeRepository;
import com.archivist.project.PermissionService;
import com.archivist.project.Project;
import com.archivist.user.User;
import com.archivist.user.UserRepository;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class DocumentServiceTest {

    @Mock private DocumentRepository documents;
    @Mock private PermissionService permissions;
    @Mock private DocumentTypeRepository documentTypes;
    @Mock private DocumentTypeFieldRepository fields;
    @Mock private UserRepository users;
    @Mock private DocumentMetadataValidator metadataValidator;

    @InjectMocks
    private DocumentService service;

    @Captor private ArgumentCaptor<Document> documentCaptor;
    @Captor private ArgumentCaptor<Map<String, Object>> metadataCaptor;

    private final UUID userId = UUID.randomUUID();
    private final UUID projectId = UUID.randomUUID();
    private final UUID typeId = UUID.randomUUID();
    private final UUID documentId = UUID.randomUUID();

    private CreateDocumentRequest createRequest(Map<String, Object> metadata,
                                                Map<String, Object> content) {
        return new CreateDocumentRequest(typeId, "  Arjun  ", metadata, content);
    }

    private Document existingDocument(DocumentType type) {
        return new Document(mock(Project.class), type, "Arjun",
                Map.of("age", 24, "role", "Hero"), null, mock(User.class));
    }

    // ---------- create ----------

    @Test
    void createFailsAndTouchesNothingWhenUserDoesNotOwnTheProject() {
        when(permissions.requireOwnedProject(userId, projectId))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.create(userId, projectId, createRequest(null, null)));

        assertEquals(404, error.getStatusCode().value());
        verifyNoInteractions(documentTypes, fields, metadataValidator, users, documents);
    }

    @Test
    void createFailsWhenTheTypeBelongsToAnotherProject() {
        Project project = mock(Project.class);
        when(permissions.requireOwnedProject(userId, projectId)).thenReturn(project);
        when(documentTypes.findByIdAndProjectId(typeId, projectId)).thenReturn(Optional.empty());

        assertThrows(ValidationFailedException.class,
                () -> service.create(userId, projectId, createRequest(null, null)));

        verify(documents, never()).saveAndFlush(any(Document.class));
    }

    @Test
    void createRejectsContentForATypeThatHasNone() {
        Project project = mock(Project.class);
        DocumentType type = mock(DocumentType.class);
        when(type.hasContent()).thenReturn(false);
        when(permissions.requireOwnedProject(userId, projectId)).thenReturn(project);
        when(documentTypes.findByIdAndProjectId(typeId, projectId)).thenReturn(Optional.of(type));

        assertThrows(ValidationFailedException.class,
                () -> service.create(userId, projectId, createRequest(null, Map.of("type", "doc"))));

        verify(documents, never()).saveAndFlush(any(Document.class));
    }

    @Test
    void createSavesTheTrimmedTitleAndTheCleanedMetadata() {
        Project project = mock(Project.class);
        DocumentType type = mock(DocumentType.class);
        User user = mock(User.class);
        Map<String, Object> cleaned = Map.of("age", 24);

        when(permissions.requireOwnedProject(userId, projectId)).thenReturn(project);
        when(documentTypes.findByIdAndProjectId(typeId, projectId)).thenReturn(Optional.of(type));
        when(metadataValidator.validate(any(), any())).thenReturn(cleaned);
        when(users.findById(userId)).thenReturn(Optional.of(user));
        when(documents.saveAndFlush(any(Document.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        DocumentResponse response =
                service.create(userId, projectId, createRequest(Map.of("age", 24), null));

        verify(documents).saveAndFlush(documentCaptor.capture());
        assertEquals("Arjun", documentCaptor.getValue().getTitle());
        assertEquals(cleaned, documentCaptor.getValue().getMetadata());
        assertEquals("Arjun", response.title());
    }

    // ---------- get / delete ----------

    @Test
    void getFailsWhenTheDocumentIsNotOwnedByTheUser() {
        when(documents.findOwned(documentId, userId)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.get(userId, documentId));

        assertEquals(404, error.getStatusCode().value());
    }

    @Test
    void deleteFailsAndDeletesNothingWhenTheDocumentIsNotOwnedByTheUser() {
        when(documents.findOwned(documentId, userId)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> service.delete(userId, documentId));

        verify(documents, never()).delete(any(Document.class));
    }

    // ---------- update ----------

    @Test
    void updateFailsAndSavesNothingWhenTheDocumentIsNotOwnedByTheUser() {
        when(documents.findOwned(documentId, userId)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> service.update(
                userId, documentId, new UpdateDocumentRequest("New title", null, null)));

        verify(documents, never()).saveAndFlush(any(Document.class));
    }

    @Test
    void updateMergesTheChangesAndValidatesTheMergedResult() {
        DocumentType type = mock(DocumentType.class);
        when(documents.findOwned(documentId, userId))
                .thenReturn(Optional.of(existingDocument(type)));
        when(metadataValidator.validate(any(), any()))
                .thenAnswer(invocation -> invocation.getArgument(1));
        when(documents.saveAndFlush(any(Document.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Map<String, Object> patch = new HashMap<>();
        patch.put("age", 25);
        patch.put("role", null);

        DocumentResponse response = service.update(
                userId, documentId, new UpdateDocumentRequest(null, patch, null));

        verify(metadataValidator).validate(any(), metadataCaptor.capture());
        assertEquals(Map.of("age", 25), metadataCaptor.getValue());
        assertEquals(Map.of("age", 25), response.metadata());
        assertEquals("Arjun", response.title());
    }

    @Test
    void updateRejectsABlankTitleAndSavesNothing() {
        DocumentType type = mock(DocumentType.class);
        when(documents.findOwned(documentId, userId))
                .thenReturn(Optional.of(existingDocument(type)));

        assertThrows(ValidationFailedException.class, () -> service.update(
                userId, documentId, new UpdateDocumentRequest("   ", null, null)));

        verify(documents, never()).saveAndFlush(any(Document.class));
    }

    @Test
    void updateRejectsContentForATypeThatHasNone() {
        DocumentType type = mock(DocumentType.class);
        when(type.hasContent()).thenReturn(false);
        when(documents.findOwned(documentId, userId))
                .thenReturn(Optional.of(existingDocument(type)));

        assertThrows(ValidationFailedException.class, () -> service.update(
                userId, documentId,
                new UpdateDocumentRequest(null, null, Map.of("type", "doc"))));

        verify(documents, never()).saveAndFlush(any(Document.class));
    }
}