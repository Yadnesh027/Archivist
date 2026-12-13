package com.archivist.reference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.archivist.document.Document;
import com.archivist.document.DocumentRepository;
import com.archivist.document.type.SystemKey;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class ReferenceQueryServiceTest {

    @Mock private DocumentRepository documents;
    @Mock private DocumentReferenceRepository references;

    @InjectMocks
    private ReferenceQueryService service;

    private final UUID userId = UUID.randomUUID();
    private final UUID documentId = UUID.randomUUID();

    @Test
    void outgoingFailsAndQueriesNothingWhenTheDocumentIsNotOwned() {
        when(documents.findOwned(documentId, userId)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.outgoing(userId, documentId));

        assertEquals(404, error.getStatusCode().value());
        verifyNoInteractions(references);
    }

    @Test
    void incomingFailsAndQueriesNothingWhenTheDocumentIsNotOwned() {
        when(documents.findOwned(documentId, userId)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.incoming(userId, documentId));

        assertEquals(404, error.getStatusCode().value());
        verifyNoInteractions(references);
    }

    @Test
    void outgoingReturnsWhatTheRepositoryFinds() {
        List<LinkedDocumentResponse> found = List.of(item("Arjun", 2));
        when(documents.findOwned(documentId, userId)).thenReturn(Optional.of(mock(Document.class)));
        when(references.findOutgoing(documentId, ReferenceKind.MENTION)).thenReturn(found);

        assertEquals(found, service.outgoing(userId, documentId));
    }

    @Test
    void incomingReturnsWhatTheRepositoryFinds() {
        List<LinkedDocumentResponse> found = List.of(item("Chapter 1", 3));
        when(documents.findOwned(documentId, userId)).thenReturn(Optional.of(mock(Document.class)));
        when(references.findIncoming(documentId, ReferenceKind.MENTION)).thenReturn(found);

        assertEquals(found, service.incoming(userId, documentId));
    }

    private static LinkedDocumentResponse item(String title, int count) {
        return new LinkedDocumentResponse(UUID.randomUUID(), title, UUID.randomUUID(),
                "Character", SystemKey.CHARACTER, count);
    }
}