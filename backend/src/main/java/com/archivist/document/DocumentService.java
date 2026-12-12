package com.archivist.document;

import com.archivist.common.ValidationFailedException;
import com.archivist.document.type.DocumentType;
import com.archivist.document.type.DocumentTypeField;
import com.archivist.document.type.DocumentTypeFieldRepository;
import com.archivist.document.type.DocumentTypeRepository;
import com.archivist.project.PermissionService;
import com.archivist.project.Project;
import com.archivist.user.User;
import com.archivist.user.UserRepository;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class DocumentService {

    private final DocumentRepository documents;
    private final PermissionService permissions;
    private final DocumentTypeRepository documentTypes;
    private final DocumentTypeFieldRepository fields;
    private final UserRepository users;
    private final DocumentMetadataValidator metadataValidator;

    public DocumentService(
            DocumentRepository documents,
            PermissionService permissions,
            DocumentTypeRepository documentTypes,
            DocumentTypeFieldRepository fields,
            UserRepository users,
            DocumentMetadataValidator metadataValidator) {
        this.documents = documents;
        this.permissions = permissions;
        this.documentTypes = documentTypes;
        this.fields = fields;
        this.users = users;
        this.metadataValidator = metadataValidator;
    }

    @Transactional
    public DocumentResponse create(UUID userId, UUID projectId, CreateDocumentRequest request) {
        Project project = permissions.requireOwnedProject(userId, projectId);

        DocumentType type = documentTypes.findByIdAndProjectId(request.typeId(), projectId)
                .orElseThrow(() -> new ValidationFailedException(
                        "typeId does not match a document type in this project"));

        List<DocumentTypeField> typeFields =
                fields.findAllByTypeIdOrderBySortOrderAsc(type.getId());
        Map<String, Object> metadata =
                metadataValidator.validate(typeFields, request.metadata());

        checkContentAllowed(type, request.content());

        User creator = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User not found"));

        Document document = new Document(
                project, type, request.title().trim(), metadata, request.content(), creator);

        return DocumentResponse.from(documents.saveAndFlush(document));
    }

    @Transactional(readOnly = true)
    public List<DocumentSummary> list(UUID userId, UUID projectId, UUID typeId) {
        permissions.requireOwnedProject(userId, projectId);
        return typeId == null
                ? documents.findSummaries(projectId)
                : documents.findSummariesByType(projectId, typeId);
    }

    @Transactional(readOnly = true)
    public DocumentResponse get(UUID userId, UUID documentId) {
        return DocumentResponse.from(findOwned(userId, documentId));
    }

    @Transactional
    public DocumentResponse update(UUID userId, UUID documentId, UpdateDocumentRequest request) {
        Document document = findOwned(userId, documentId);

        String title = document.getTitle();
        if (request.title() != null) {
            if (request.title().isBlank()) {
                throw new ValidationFailedException("title must not be blank");
            }
            title = request.title().trim();
        }

        Map<String, Object> metadata = document.getMetadata();
        if (request.metadata() != null) {
            Map<String, Object> merged = new LinkedHashMap<>(document.getMetadata());
            request.metadata().forEach((key, value) -> {
                if (value == null) {
                    merged.remove(key);
                } else {
                    merged.put(key, value);
                }
            });
            List<DocumentTypeField> typeFields = fields.findAllByTypeIdOrderBySortOrderAsc(
                    document.getDocumentType().getId());
            metadata = metadataValidator.validate(typeFields, merged);
        }

        Map<String, Object> content = document.getContent();
        if (request.content() != null) {
            checkContentAllowed(document.getDocumentType(), request.content());
            content = request.content();
        }

        document.update(title, metadata, content);
        return DocumentResponse.from(documents.saveAndFlush(document));
    }

    @Transactional
    public void delete(UUID userId, UUID documentId) {
        documents.delete(findOwned(userId, documentId));
    }

    private Document findOwned(UUID userId, UUID documentId) {
        return documents.findOwned(documentId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Document not found"));
    }

    private void checkContentAllowed(DocumentType type, Map<String, Object> content) {
        if (content != null && !type.hasContent()) {
            throw new ValidationFailedException("This document type does not support content");
        }
    }
}