package com.codebase.backend.git.dto;

import com.codebase.backend.analysis.dto.impact.ImpactFile;

import java.util.List;

public record GitImpactResponse(
        String repositoryId,
        String repositoryName,
        String baseCommit,
        String headCommit,
        int totalChangedFiles,
        int totalAnalyzedChangedFiles,
        int totalUnanalyzedChangedFiles,
        int totalIgnoredChangedFiles,
        int totalAffectedFiles,
        int totalAffectedTestFiles,
        int totalDirectDependencies,
        int totalTransitiveDependencies,
        int maximumImpactDepth,
        int riskScore,
        String riskLevel,
        List<GitFileChange> changes,
        List<ImpactFile> affectedFiles,
        List<ImpactFile> affectedTestFiles,
        List<String> recommendedActions,
        int totalChangedProductionFiles,
        int totalProductionFilesWithTests,
        int totalProductionFilesWithoutTests,
        List<TestCoverageImpact> testCoverageImpacts
) {

    // Backward-compatible constructor for existing callers.
    public GitImpactResponse(
            String repositoryId,
            String repositoryName,
            String baseCommit,
            String headCommit,
            int totalChangedFiles,
            int totalAnalyzedChangedFiles,
            int totalUnanalyzedChangedFiles,
            int totalIgnoredChangedFiles,
            int totalAffectedFiles,
            int totalAffectedTestFiles,
            int totalDirectDependencies,
            int totalTransitiveDependencies,
            int maximumImpactDepth,
            int riskScore,
            String riskLevel,
            List<GitFileChange> changes,
            List<ImpactFile> affectedFiles,
            List<ImpactFile> affectedTestFiles,
            List<String> recommendedActions
    ) {
        this(
                repositoryId,
                repositoryName,
                baseCommit,
                headCommit,
                totalChangedFiles,
                totalAnalyzedChangedFiles,
                totalUnanalyzedChangedFiles,
                totalIgnoredChangedFiles,
                totalAffectedFiles,
                totalAffectedTestFiles,
                totalDirectDependencies,
                totalTransitiveDependencies,
                maximumImpactDepth,
                riskScore,
                riskLevel,
                changes,
                affectedFiles,
                affectedTestFiles,
                recommendedActions,
                0,
                0,
                0,
                List.of()
        );
    }

    // Backward-compatible constructor for callers without ignored-file count.
    public GitImpactResponse(
            String repositoryId,
            String repositoryName,
            String baseCommit,
            String headCommit,
            int totalChangedFiles,
            int totalAnalyzedChangedFiles,
            int totalUnanalyzedChangedFiles,
            int totalAffectedFiles,
            int totalAffectedTestFiles,
            int totalDirectDependencies,
            int totalTransitiveDependencies,
            int maximumImpactDepth,
            int riskScore,
            String riskLevel,
            List<GitFileChange> changes,
            List<ImpactFile> affectedFiles,
            List<ImpactFile> affectedTestFiles,
            List<String> recommendedActions
    ) {
        this(
                repositoryId,
                repositoryName,
                baseCommit,
                headCommit,
                totalChangedFiles,
                totalAnalyzedChangedFiles,
                totalUnanalyzedChangedFiles,
                0,
                totalAffectedFiles,
                totalAffectedTestFiles,
                totalDirectDependencies,
                totalTransitiveDependencies,
                maximumImpactDepth,
                riskScore,
                riskLevel,
                changes,
                affectedFiles,
                affectedTestFiles,
                recommendedActions,
                0,
                0,
                0,
                List.of()
        );
    }
}