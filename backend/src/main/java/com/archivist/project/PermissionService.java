package com.archivist.project;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PermissionService {

    private final ProjectRepository projects;

    public PermissionService(ProjectRepository projects) {
        this.projects = projects;
    }

    public Project requireOwnedProject(UUID userId, UUID projectId) {
        return projects.findByIdAndOwnerId(projectId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found"));
    }
}