
package com.codebase.backend.analysis.model;

public class SourceFile {

    private String filePath;
    private String fileName;
    private String extension;
    private String language;
    private long sizeInBytes;
    private long totalLines;
    private long codeLines;
    private long commentLines;
    private long blankLines;

    public SourceFile() {
    }

    public SourceFile(
            String filePath,
            String fileName,
            String extension,
            String language,
            long sizeInBytes) {

        this.filePath = filePath;
        this.fileName = fileName;
        this.extension = extension;
        this.language = language;
        this.sizeInBytes = sizeInBytes;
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

    public String getExtension() {
        return extension;
    }

    public void setExtension(String extension) {
        this.extension = extension;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public long getSizeInBytes() {
        return sizeInBytes;
    }

    public void setSizeInBytes(long sizeInBytes) {
        this.sizeInBytes = sizeInBytes;
    }

    public long getTotalLines() {
        return totalLines;
    }

    public void setTotalLines(long totalLines) {
        this.totalLines = totalLines;
    }

    public long getCodeLines() {
        return codeLines;
    }

    public void setCodeLines(long codeLines) {
        this.codeLines = codeLines;
    }

    public long getCommentLines() {
        return commentLines;
    }

    public void setCommentLines(long commentLines) {
        this.commentLines = commentLines;
    }

    public long getBlankLines() {
        return blankLines;
    }

    public void setBlankLines(long blankLines) {
        this.blankLines = blankLines;
    }
}
