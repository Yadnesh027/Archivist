package com.archivist.project;

import jakarta.validation.constraints.Size;

public record UpdateProjectRequest(
    @Size(max = 150) String name,
    @Size(max = 2000) String description
) {}
