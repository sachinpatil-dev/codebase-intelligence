package com.codebase.backend.parser.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public class RepositoryParseRequest {

    @JsonProperty("repository_path")
    private String repositoryPath;

    public RepositoryParseRequest() {
    }

    public RepositoryParseRequest(String repositoryPath) {
        this.repositoryPath = repositoryPath;
    }

    public String getRepositoryPath() {
        return repositoryPath;
    }

    public void setRepositoryPath(String repositoryPath) {
        this.repositoryPath = repositoryPath;
    }
}