package com.archivist.reference;

import com.archivist.document.DocumentRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReferenceQueryService {

    private final DocumentRepository documents;
    private final DocumentReferenceRepository references;

    public ReferenceQueryService(DocumentRepository documents,
                                 DocumentReferenceRepository references) {
        this.documents = documents;
        this.references = references;
    }

    @Transactional(readOnly = true)
    public List<LinkedDocumentResponse> outgoing(UUID userId, UUID documentId) {
        requireOwnedDocument(userId, documentId);
        return references.findOutgoing(documentId, ReferenceKind.MENTION);
    }

    @Transactional(readOnly = true)
    public List<LinkedDocumentResponse> incoming(UUID userId, UUID documentId) {
        requireOwnedDocument(userId, documentId);
        return references.findIncoming(documentId, ReferenceKind.MENTION);
    }

    private void requireOwnedDocument(UUID userId, UUID documentId) {
        documents.findOwned(documentId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Document not found"));
    }
}