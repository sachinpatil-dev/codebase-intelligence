
package com.codebase.backend.analysis.dto;
import com.codebase.backend.parser.dto.RepositoryParseResponse;
import com.codebase.backend.analysis.model.SourceFile;
import com.codebase.backend.parser.dto.RepositoryParseResponse;

import java.util.List;
import java.util.Map;

public class RepositoryAnalysisResponse {

    private String repositoryId;
    private String repositoryName;
    private int totalSourceFiles;
    private long totalSourceCodeSizeBytes;
    private long totalLines;
    private long totalCodeLines;
    private long totalCommentLines;
    private long totalBlankLines;
    private RepositoryParseResponse parserAnalysis;

    private double codeLinePercentage;
    private double commentLinePercentage;
    private double codeToCommentRatio;
    private double averageLinesPerFile;
    private List<SourceFile> largestFiles;
    private Map<String, Long> languageDistribution;
    private Map<String, Long> languageSourceCodeSizeBytes;
    private Map<String, Long> extensionDistribution;
    private Map<String, Long> extensionSourceCodeSizeBytes;
    private List<SourceFile> sourceFiles;

    public RepositoryAnalysisResponse() {
    }

    public RepositoryAnalysisResponse(
            String repositoryId,
            String repositoryName,
            int totalSourceFiles,
            long totalSourceCodeSizeBytes,
            long totalLines,
            long totalCodeLines,
            long totalCommentLines,
            long totalBlankLines,
            double codeLinePercentage,
            double commentLinePercentage,
            double codeToCommentRatio,
            double averageLinesPerFile,
            List<SourceFile> largestFiles,
            Map<String, Long> languageDistribution,
            Map<String, Long> languageSourceCodeSizeBytes,
            Map<String, Long> extensionDistribution,
            Map<String, Long> extensionSourceCodeSizeBytes,
            List<SourceFile> sourceFiles) {

        this.repositoryId = repositoryId;
        this.repositoryName = repositoryName;
        this.totalSourceFiles = totalSourceFiles;
        this.totalSourceCodeSizeBytes = totalSourceCodeSizeBytes;
        this.totalLines = totalLines;
        this.totalCodeLines = totalCodeLines;
        this.totalCommentLines = totalCommentLines;
        this.totalBlankLines = totalBlankLines;
        this.codeLinePercentage = codeLinePercentage;
        this.commentLinePercentage = commentLinePercentage;
        this.codeToCommentRatio = codeToCommentRatio;
        this.averageLinesPerFile = averageLinesPerFile;
        this.largestFiles = largestFiles;
        this.languageDistribution = languageDistribution;
        this.languageSourceCodeSizeBytes = languageSourceCodeSizeBytes;
        this.extensionDistribution = extensionDistribution;
        this.extensionSourceCodeSizeBytes = extensionSourceCodeSizeBytes;
        this.sourceFiles = sourceFiles;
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

    public int getTotalSourceFiles() {
        return totalSourceFiles;
    }

    public void setTotalSourceFiles(int totalSourceFiles) {
        this.totalSourceFiles = totalSourceFiles;
    }

    public long getTotalSourceCodeSizeBytes() {
        return totalSourceCodeSizeBytes;
    }

    public void setTotalSourceCodeSizeBytes(long totalSourceCodeSizeBytes) {
        this.totalSourceCodeSizeBytes = totalSourceCodeSizeBytes;
    }

    public long getTotalLines() {
        return totalLines;
    }

    public void setTotalLines(long totalLines) {
        this.totalLines = totalLines;
    }

    public long getTotalCodeLines() {
        return totalCodeLines;
    }

    public void setTotalCodeLines(long totalCodeLines) {
        this.totalCodeLines = totalCodeLines;
    }

    public long getTotalCommentLines() {
        return totalCommentLines;
    }

    public void setTotalCommentLines(long totalCommentLines) {
        this.totalCommentLines = totalCommentLines;
    }

    public long getTotalBlankLines() {
        return totalBlankLines;
    }

    public void setTotalBlankLines(long totalBlankLines) {
        this.totalBlankLines = totalBlankLines;
    }

    public double getCodeLinePercentage() {
        return codeLinePercentage;
    }

    public void setCodeLinePercentage(double codeLinePercentage) {
        this.codeLinePercentage = codeLinePercentage;
    }

    public double getCommentLinePercentage() {
        return commentLinePercentage;
    }

    public void setCommentLinePercentage(double commentLinePercentage) {
        this.commentLinePercentage = commentLinePercentage;
    }

    public double getCodeToCommentRatio() {
        return codeToCommentRatio;
    }

    public void setCodeToCommentRatio(double codeToCommentRatio) {
        this.codeToCommentRatio = codeToCommentRatio;
    }

    public double getAverageLinesPerFile() {
        return averageLinesPerFile;
    }

    public void setAverageLinesPerFile(double averageLinesPerFile) {
        this.averageLinesPerFile = averageLinesPerFile;
    }

    public List<SourceFile> getLargestFiles() {
        return largestFiles;
    }

    public void setLargestFiles(List<SourceFile> largestFiles) {
        this.largestFiles = largestFiles;
    }

    public Map<String, Long> getLanguageDistribution() {
        return languageDistribution;
    }

    public void setLanguageDistribution(Map<String, Long> languageDistribution) {
        this.languageDistribution = languageDistribution;
    }

    public Map<String, Long> getLanguageSourceCodeSizeBytes() {
        return languageSourceCodeSizeBytes;
    }

    public void setLanguageSourceCodeSizeBytes(
            Map<String, Long> languageSourceCodeSizeBytes) {
        this.languageSourceCodeSizeBytes = languageSourceCodeSizeBytes;
    }

    public Map<String, Long> getExtensionDistribution() {
        return extensionDistribution;
    }

    public void setExtensionDistribution(
            Map<String, Long> extensionDistribution) {
        this.extensionDistribution = extensionDistribution;
    }

    public Map<String, Long> getExtensionSourceCodeSizeBytes() {
        return extensionSourceCodeSizeBytes;
    }

    public void setExtensionSourceCodeSizeBytes(
            Map<String, Long> extensionSourceCodeSizeBytes) {
        this.extensionSourceCodeSizeBytes = extensionSourceCodeSizeBytes;
    }

    public List<SourceFile> getSourceFiles() {
        return sourceFiles;
    }

    public void setSourceFiles(List<SourceFile> sourceFiles) {
        this.sourceFiles = sourceFiles;
    }
    public RepositoryParseResponse getParserAnalysis() {
    return parserAnalysis;
}

public void setParserAnalysis(RepositoryParseResponse parserAnalysis) {
    this.parserAnalysis = parserAnalysis;
}
}
