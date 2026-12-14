package com.archivist.document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.archivist.document.type.DocumentType;
import com.archivist.document.type.DocumentTypeField;
import com.archivist.document.type.DocumentTypeFieldRepository;
import com.archivist.document.type.FieldKind;
import com.archivist.document.type.SystemKey;
import com.archivist.project.Project;
import com.archivist.user.User;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class DocumentPreviewServiceTest {

    @Mock private DocumentRepository documents;
    @Mock private DocumentTypeFieldRepository fields;

    @InjectMocks
    private DocumentPreviewService service;

    private final UUID userId = UUID.randomUUID();
    private final UUID documentId = UUID.randomUUID();
    private final UUID typeId = UUID.randomUUID();

    @Test
    void failsAndReadsNothingWhenTheDocumentIsNotOwned() {
        when(documents.findOwned(documentId, userId)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.preview(userId, documentId));

        assertEquals(404, error.getStatusCode().value());
        verifyNoInteractions(fields);
    }

    @Test
    void showsOnlyFilledCardFieldsInCardOrderNotFieldOrder() {
        Document document = new Document(mock(Project.class), characterType(), "Arjun",
                Map.of("age", 24, "role", "Hero", "status", "Alive"), null, mock(User.class));
        when(documents.findOwned(documentId, userId)).thenReturn(Optional.of(document));
        when(fields.findAllByTypeIdOrderBySortOrderAsc(typeId)).thenReturn(List.of(
                field("faction", "Faction", FieldKind.TEXT, 3),
                field("age", "Age", FieldKind.NUMBER, 1),
                field("status", "Status", FieldKind.SELECT, null),
                field("role", "Role", FieldKind.TEXT, 2)));

        DocumentPreviewResponse response = service.preview(userId, documentId);

        List<String> keys = response.fields().stream()
                .map(DocumentPreviewResponse.PreviewField::key).toList();
        assertEquals(List.of("age", "role"), keys);
        assertEquals(24, response.fields().get(0).value());
        assertEquals("Hero", response.fields().get(1).value());
    }

    @Test
    void passesTheTitleAndTypeThroughAndHasNoFieldsWhenNoneAreOnTheCard() {
        Document document = new Document(mock(Project.class), characterType(), "Arjun",
                Map.of("status", "Alive"), null, mock(User.class));
        when(documents.findOwned(documentId, userId)).thenReturn(Optional.of(document));
        when(fields.findAllByTypeIdOrderBySortOrderAsc(typeId)).thenReturn(List.of(
                field("status", "Status", FieldKind.SELECT, null)));

        DocumentPreviewResponse response = service.preview(userId, documentId);

        assertEquals("Arjun", response.title());
        assertEquals("Character", response.type().name());
        assertEquals(SystemKey.CHARACTER, response.type().systemKey());
        assertTrue(response.fields().isEmpty());
    }

    private DocumentType characterType() {
        DocumentType type = mock(DocumentType.class);
        when(type.getId()).thenReturn(typeId);
        when(type.getName()).thenReturn("Character");
        when(type.getSystemKey()).thenReturn(SystemKey.CHARACTER);
        return type;
    }

    private static DocumentTypeField field(String key, String label, FieldKind kind,
                                           Integer previewOrder) {
        return new DocumentTypeField(null, key, label, kind, false, null, 0, previewOrder);
    }
}