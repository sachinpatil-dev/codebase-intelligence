package com.codebase.backend.git.dto;

public record GitFileDiffResponse(
        String repositoryId,
        String repositoryName,
        String baseCommit,
        String headCommit,
        String changeType,
        String oldPath,
        String newPath,
        String oldContent,
        String newContent,
        String patch,
        boolean binary,
        boolean contentAvailable,
        String message
) {
}
