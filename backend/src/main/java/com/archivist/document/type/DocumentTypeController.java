package com.archivist.document.type;

import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class DocumentTypeController {

    private final DocumentTypeService service;

    public DocumentTypeController(DocumentTypeService service) {
        this.service = service;
    }

    @GetMapping("/api/projects/{projectId}/types")
    public List<TypeResponse> list(@AuthenticationPrincipal Jwt jwt,
                                   @PathVariable UUID projectId) {
        return service.list(UUID.fromString(jwt.getSubject()), projectId);
    }
}