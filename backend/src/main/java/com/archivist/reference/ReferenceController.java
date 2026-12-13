package com.archivist.reference;

import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequestMapping("/api/documents/{documentId}")
@RestController
public class ReferenceController {

    private final ReferenceQueryService service;

    public ReferenceController(ReferenceQueryService service) {
        this.service = service;
    }

    @GetMapping("/references")
    public List<LinkedDocumentResponse> references(@AuthenticationPrincipal Jwt jwt,
                                                   @PathVariable UUID documentId) {
        return service.outgoing(userId(jwt), documentId);
    }

    @GetMapping("/referenced-by")
    public List<LinkedDocumentResponse> referencedBy(@AuthenticationPrincipal Jwt jwt,
                                                     @PathVariable UUID documentId) {
        return service.incoming(userId(jwt), documentId);
    }

    private UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}