package com.archivist.document.type;

import com.archivist.project.PermissionService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DocumentTypeService {

    private final PermissionService permissions;
    private final DocumentTypeRepository types;
    private final DocumentTypeFieldRepository fields;

    public DocumentTypeService(PermissionService permissions, DocumentTypeRepository types,
                               DocumentTypeFieldRepository fields) {
        this.permissions = permissions;
        this.types = types;
        this.fields = fields;
    }

    @Transactional(readOnly = true)
    public List<TypeResponse> list(UUID userId, UUID projectId) {
        permissions.requireOwnedProject(userId, projectId);

        Map<UUID, List<DocumentTypeField>> fieldsByType = fields.findAllInProject(projectId)
                .stream()
                .collect(Collectors.groupingBy(f -> f.getType().getId()));

        return types.findAllByProjectIdOrderBySortOrderAsc(projectId).stream()
                .map(t -> TypeResponse.from(t, fieldsByType.getOrDefault(t.getId(), List.of())))
                .toList();
    }
}