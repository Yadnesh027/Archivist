package com.archivist.project;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class PermissionServiceTest {

    @Mock
    private ProjectRepository projects;

    @InjectMocks
    private PermissionService permissions;

    private final UUID userId = UUID.randomUUID();
    private final UUID projectId = UUID.randomUUID();

    @Test
    void returnsTheProjectWhenTheUserOwnsIt() {
        Project project = mock(Project.class);
        when(projects.findByIdAndOwnerId(projectId, userId)).thenReturn(Optional.of(project));

        Project result = permissions.requireOwnedProject(userId, projectId);

        assertSame(project, result);
    }

    @Test
    void throwsNotFoundWhenTheProjectIsNotOwnedByTheUser() {
        when(projects.findByIdAndOwnerId(projectId, userId)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> permissions.requireOwnedProject(userId, projectId));

        assertEquals(404, error.getStatusCode().value());
    }

    @Test
    void alwaysLooksUpTheProjectTogetherWithItsOwner() {
        when(projects.findByIdAndOwnerId(projectId, userId)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class,
                () -> permissions.requireOwnedProject(userId, projectId));

        verify(projects).findByIdAndOwnerId(projectId, userId);
        verify(projects, never()).findById(any(UUID.class));
    }
}