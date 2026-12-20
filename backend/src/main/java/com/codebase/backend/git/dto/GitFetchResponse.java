package com.codebase.backend.git.dto;

public record GitFetchResponse(
        String repositoryId,
        String repositoryName,
        String remote,
        String branch,
        int requestedDepth,
        String latestFetchedCommit,
        String message
) {
}