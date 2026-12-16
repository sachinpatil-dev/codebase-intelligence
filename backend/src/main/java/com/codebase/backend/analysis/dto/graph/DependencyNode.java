package com.codebase.backend.analysis.dto.graph;

public class DependencyNode {

    private String id;
    private String filePath;
    private String fileName;
    private String language;
    private long fileSizeBytes;
    private int totalLines;
    private int codeLines;
    private int commentLines;
    private int blankLines;

    public DependencyNode() {
    }

    public DependencyNode(
            String id,
            String filePath,
            String fileName,
            String language,
            long fileSizeBytes,
            int totalLines,
            int codeLines,
            int commentLines,
            int blankLines) {

        this.id = id;
        this.filePath = filePath;
        this.fileName = fileName;
        this.language = language;
        this.fileSizeBytes = fileSizeBytes;
        this.totalLines = totalLines;
        this.codeLines = codeLines;
        this.commentLines = commentLines;
        this.blankLines = blankLines;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public long getFileSizeBytes() {
        return fileSizeBytes;
    }

    public void setFileSizeBytes(long fileSizeBytes) {
        this.fileSizeBytes = fileSizeBytes;
    }

    public int getTotalLines() {
        return totalLines;
    }

    public void setTotalLines(int totalLines) {
        this.totalLines = totalLines;
    }

    public int getCodeLines() {
        return codeLines;
    }

    public void setCodeLines(int codeLines) {
        this.codeLines = codeLines;
    }

    public int getCommentLines() {
        return commentLines;
    }

    public void setCommentLines(int commentLines) {
        this.commentLines = commentLines;
    }

    public int getBlankLines() {
        return blankLines;
    }

    public void setBlankLines(int blankLines) {
        this.blankLines = blankLines;
    }
}
