
package com.codebase.backend.repository.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegisterRepositoryRequest {

    @NotBlank(message = "Repository name is required")
    @Size(max = 150, message = "Repository name cannot exceed 150 characters")
    private String name;

    @NotBlank(message = "Repository URL is required")
    @Size(max = 500, message = "Repository URL cannot exceed 500 characters")
    @Pattern(
        regexp = "^https://github\\.com/[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+/?$",
        message = "Only valid HTTPS GitHub repository URLs are allowed"
    )
    private String repositoryUrl;

    @Size(max = 100, message = "Branch name cannot exceed 100 characters")
    private String defaultBranch;

    @NotBlank(message = "Project ID is required")
    private String projectId;

    public RegisterRepositoryRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRepositoryUrl() {
        return repositoryUrl;
    }

    public void setRepositoryUrl(String repositoryUrl) {
        this.repositoryUrl = repositoryUrl;
    }

    public String getDefaultBranch() {
        return defaultBranch;
    }

    public void setDefaultBranch(String defaultBranch) {
        this.defaultBranch = defaultBranch;
    }

    public String getProjectId() {
        return projectId;
    }

    public void setProjectId(String projectId) {
        this.projectId = projectId;
    }
}
