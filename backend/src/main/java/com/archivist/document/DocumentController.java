package com.archivist.document;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects/{projectId}/documents")
public class DocumentController {

    private final DocumentService documents;

    public DocumentController(DocumentService documents) {
        this.documents = documents;
    }

    @PostMapping("/types/{typeId}")
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse create(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID projectId,
            @PathVariable UUID typeId,
            @Valid @RequestBody CreateDocumentRequest request) {

        UUID userId = UUID.fromString(jwt.getSubject());

        return documents.create(userId, projectId, typeId, request);
    }

    @GetMapping
    public List<DocumentResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID projectId) {

        UUID userId = UUID.fromString(jwt.getSubject());

        return documents.list(userId, projectId);
    }
}