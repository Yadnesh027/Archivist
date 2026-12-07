package com.archivist.document;

import com.archivist.document.type.DocumentType;
import com.archivist.document.type.DocumentTypeField;
import com.archivist.document.type.DocumentTypeFieldRepository;
import com.archivist.document.type.DocumentTypeRepository;
import com.archivist.project.PermissionService;
import com.archivist.project.Project;
import com.archivist.user.User;
import com.archivist.user.UserRepository;

import java.util.List;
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
    public DocumentResponse create(
            UUID userId,
            UUID projectId,
            UUID typeId,
            CreateDocumentRequest request) {

        // 1. Verify that this user owns the project.
        Project project = permissions.requireOwnedProject(userId, projectId);

        // 2. Find the document type, making sure it belongs to this project.
        DocumentType type = documentTypes
                .findByIdAndProjectId(typeId, projectId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Document type not found"));

        // 3. Load the fields defined for this document type.
        List<DocumentTypeField> typeFields = fields.findAllByTypeIdOrderBySortOrderAsc(typeId);

        // 4. Check that the supplied metadata matches those fields.
        metadataValidator.validate(typeFields, request.metadata());

        // 5. Reject content if this document type does not support it.
        if (!type.hasContent() && request.content() != null) {
            throw new ValidationFailedException(
                    "This document type does not support content");
        }

        // 6. Get the authenticated user from the database.
        User creator = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, "User not found"));

        // 7. Create and save the document.
        Document document = new Document(
                project,
                type,
                request.title().trim(),
                request.metadata(),
                request.content(),
                creator);

        Document saved = documents.saveAndFlush(document);

        // 8. Convert the saved entity into an API response.
        return DocumentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> list(UUID userId, UUID projectId) {

        // Verify that the user owns the project.
        permissions.requireOwnedProject(userId, projectId);

        // Retrieve only documents belonging to this project.
        return documents.findAllByProjectIdOrderByUpdatedAtDesc(projectId)
                .stream()
                .map(DocumentResponse::from)
                .toList();
    }

}