package org.example.ai.platform.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProjectRequest(
        @NotBlank(message = "Project name cannot be blank")
        @Size(max = 255, message = "Project name is too long")
        String name,

        @Size(max = 5000, message = "Description is too long")
        String description
) {
}
