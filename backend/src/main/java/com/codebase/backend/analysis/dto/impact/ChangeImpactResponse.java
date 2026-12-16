
package com.codebase.backend.analysis.dto.impact;

import java.util.List;

public class ChangeImpactResponse {

    private String repositoryId;
    private String repositoryName;

    private String changedFilePath;
    private String changedFileName;

    private int totalAffectedFiles;
    private int totalDirectDependencies;
    private int totalTransitiveDependencies;
    private int maximumImpactDepth;

    private List<ImpactFile> affectedFiles;

    public ChangeImpactResponse() {
    }

    public ChangeImpactResponse(
            String repositoryId,
            String repositoryName,
            String changedFilePath,
            String changedFileName,
            int totalAffectedFiles,
            int totalDirectDependencies,
            int totalTransitiveDependencies,
            int maximumImpactDepth,
            List<ImpactFile> affectedFiles) {

        this.repositoryId = repositoryId;
        this.repositoryName = repositoryName;
        this.changedFilePath = changedFilePath;
        this.changedFileName = changedFileName;
        this.totalAffectedFiles = totalAffectedFiles;
        this.totalDirectDependencies = totalDirectDependencies;
        this.totalTransitiveDependencies = totalTransitiveDependencies;
        this.maximumImpactDepth = maximumImpactDepth;
        this.affectedFiles = affectedFiles;
    }

    public String getRepositoryId() {
        return repositoryId;
    }

    public void setRepositoryId(String repositoryId) {
        this.repositoryId = repositoryId;
    }

    public String getRepositoryName() {
        return repositoryName;
    }

    public void setRepositoryName(String repositoryName) {
        this.repositoryName = repositoryName;
    }

    public String getChangedFilePath() {
        return changedFilePath;
    }

    public void setChangedFilePath(String changedFilePath) {
        this.changedFilePath = changedFilePath;
    }

    public String getChangedFileName() {
        return changedFileName;
    }

    public void setChangedFileName(String changedFileName) {
        this.changedFileName = changedFileName;
    }

    public int getTotalAffectedFiles() {
        return totalAffectedFiles;
    }

    public void setTotalAffectedFiles(int totalAffectedFiles) {
        this.totalAffectedFiles = totalAffectedFiles;
    }

    public int getTotalDirectDependencies() {
        return totalDirectDependencies;
    }

    public void setTotalDirectDependencies(int totalDirectDependencies) {
        this.totalDirectDependencies = totalDirectDependencies;
    }

    public int getTotalTransitiveDependencies() {
        return totalTransitiveDependencies;
    }

    public void setTotalTransitiveDependencies(int totalTransitiveDependencies) {
        this.totalTransitiveDependencies = totalTransitiveDependencies;
    }

    public int getMaximumImpactDepth() {
        return maximumImpactDepth;
    }

    public void setMaximumImpactDepth(int maximumImpactDepth) {
        this.maximumImpactDepth = maximumImpactDepth;
    }

    public List<ImpactFile> getAffectedFiles() {
        return affectedFiles;
    }

    public void setAffectedFiles(List<ImpactFile> affectedFiles) {
        this.affectedFiles = affectedFiles;
    }
}
