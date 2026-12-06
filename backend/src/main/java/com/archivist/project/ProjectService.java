package com.archivist.project;

import com.archivist.document.type.ProjectTemplateService;
import com.archivist.user.User;
import com.archivist.user.UserRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProjectService {

    private final ProjectRepository projects;
    private final UserRepository users;
    private final ProjectTemplateService templates;

    public ProjectService(ProjectRepository projects, UserRepository users,
                          ProjectTemplateService templates) {
        this.projects = projects;
        this.users = users;
        this.templates = templates;
    }

    @Transactional
    public ProjectResponse create(UUID userId, CreateProjectRequest request) {
        User owner = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        Project project = new Project(
                request.name().trim(), cleanDescription(request.description()), owner);
        Project saved = projects.saveAndFlush(project);
        templates.createDefaultTypes(saved);
        return ProjectResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> list(UUID userId) {
        return projects.findAllByOwnerIdOrderByUpdatedAtDesc(userId).stream()
                .map(ProjectResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProjectResponse get(UUID userId, UUID projectId) {
        return ProjectResponse.from(findOwned(userId, projectId));
    }

    @Transactional
    public ProjectResponse update(UUID userId, UUID projectId, UpdateProjectRequest request) {
        Project project = findOwned(userId, projectId);

        if (request.name() != null && request.name().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name must not be blank");
        }
        String newName = request.name() != null ? request.name().trim() : project.getName();
        String newDescription = request.description() != null
                ? cleanDescription(request.description())
                : project.getDescription();

        project.updateDetails(newName, newDescription);
        return ProjectResponse.from(projects.saveAndFlush(project));
    }

    @Transactional
    public void delete(UUID userId, UUID projectId) {
        projects.delete(findOwned(userId, projectId));
    }

    /** The single gate: a project is only ever loaded together with its owner. */
    private Project findOwned(UUID userId, UUID projectId) {
        return projects.findByIdAndOwnerId(projectId, userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Project not found"));
    }

    private String cleanDescription(String description) {
        return (description == null || description.isBlank()) ? null : description.trim();
    }

    

}