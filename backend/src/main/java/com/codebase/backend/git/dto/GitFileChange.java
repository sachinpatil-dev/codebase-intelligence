package com.codebase.backend.git.dto;

public record GitFileChange(
        String changeType,
        String oldPath,
        String newPath,
        int additions,
        int deletions
) {
}