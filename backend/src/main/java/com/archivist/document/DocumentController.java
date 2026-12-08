package com.archivist.document;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RequestMapping("/api")
@RestController
public class DocumentController {

    private final DocumentService documents;

    public DocumentController(DocumentService documents) {
        this.documents = documents;
    }

    @PostMapping("/projects/{projectId}/documents")
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentResponse create(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID projectId,
            @Valid @RequestBody CreateDocumentRequest request) {
        return documents.create(userId(jwt), projectId, request);
    }

    @GetMapping("/projects/{projectId}/documents")
    public List<DocumentSummary> list(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID projectId,
            @RequestParam(name = "typeId", required = false) UUID typeId) {
        return documents.list(userId(jwt), projectId, typeId);
    }

    @GetMapping("/documents/{documentId}")
    public DocumentResponse get(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID documentId) {
        return documents.get(userId(jwt), documentId);
    }

    @PatchMapping("/documents/{documentId}")
    public DocumentResponse update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID documentId,
            @Valid @RequestBody UpdateDocumentRequest request) {
        return documents.update(userId(jwt), documentId, request);
    }

    @DeleteMapping("/documents/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID documentId) {
        documents.delete(userId(jwt), documentId);
    }

    private UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}