package com.codebase.backend.git.dto;

import java.util.List;

public record GitComparisonResponse(
        String repositoryId,
        String repositoryName,
        String baseCommit,
        String headCommit,
        int totalChangedFiles,
        int totalAddedFiles,
        int totalModifiedFiles,
        int totalDeletedFiles,
        int totalRenamedFiles,
        int totalAdditions,
        int totalDeletions,
        List<GitFileChange> changes
) {
}