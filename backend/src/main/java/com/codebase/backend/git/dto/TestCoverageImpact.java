package com.codebase.backend.git.dto;

import com.codebase.backend.analysis.dto.impact.ImpactFile;

import java.util.List;

public record TestCoverageImpact(
        String productionFilePath,
        String productionFileName,
        String language,
        boolean hasAffectedTests,
        List<ImpactFile> affectedTestFiles
) {
}