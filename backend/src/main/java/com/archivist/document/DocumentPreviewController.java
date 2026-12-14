package com.archivist.document;

import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DocumentPreviewController {

    private final DocumentPreviewService service;

    public DocumentPreviewController(DocumentPreviewService service) {
        this.service = service;
    }

    @GetMapping("/api/documents/{documentId}/preview")
    public DocumentPreviewResponse preview(@AuthenticationPrincipal Jwt jwt,
                                           @PathVariable UUID documentId) {
        return service.preview(UUID.fromString(jwt.getSubject()), documentId);
    }
}