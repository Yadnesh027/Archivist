package com.archivist.document;

import com.archivist.document.DocumentPreviewResponse.PreviewField;
import com.archivist.document.DocumentPreviewResponse.TypeInfo;
import com.archivist.document.type.DocumentType;
import com.archivist.document.type.DocumentTypeField;
import com.archivist.document.type.DocumentTypeFieldRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DocumentPreviewService {

    private final DocumentRepository documents;
    private final DocumentTypeFieldRepository fields;

    public DocumentPreviewService(DocumentRepository documents,
                                  DocumentTypeFieldRepository fields) {
        this.documents = documents;
        this.fields = fields;
    }

    @Transactional(readOnly = true)
    public DocumentPreviewResponse preview(UUID userId, UUID documentId) {
        Document document = documents.findOwned(documentId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Document not found"));
        DocumentType type = document.getDocumentType();
        Map<String, Object> metadata = document.getMetadata();

        List<PreviewField> cardFields = fields.findAllByTypeIdOrderBySortOrderAsc(type.getId())
                .stream()
                .filter(f -> f.getPreviewOrder() != null)
                .filter(f -> metadata.get(f.getFieldKey()) != null)
                .sorted(Comparator.comparing(DocumentTypeField::getPreviewOrder))
                .map(f -> new PreviewField(
                        f.getFieldKey(), f.getLabel(), f.getKind(), metadata.get(f.getFieldKey())))
                .toList();

        return new DocumentPreviewResponse(
                document.getId(),
                document.getTitle(),
                new TypeInfo(type.getId(), type.getName(), type.getSystemKey()),
                cardFields);
    }
}