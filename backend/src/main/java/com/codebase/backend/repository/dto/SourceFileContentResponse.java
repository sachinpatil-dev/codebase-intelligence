
package com.codebase.backend.repository.dto;

public class SourceFileContentResponse {

    private String repositoryId;
    private String filePath;
    private String fileName;
    private String language;
    private long sizeInBytes;
    private String content;

    public SourceFileContentResponse(
            String repositoryId,
            String filePath,
            String fileName,
            String language,
            long sizeInBytes,
            String content) {

        this.repositoryId = repositoryId;
        this.filePath = filePath;
        this.fileName = fileName;
        this.language = language;
        this.sizeInBytes = sizeInBytes;
        this.content = content;
    }

    public String getRepositoryId() {
        return repositoryId;
    }

    public String getFilePath() {
        return filePath;
    }

    public String getFileName() {
        return fileName;
    }

    public String getLanguage() {
        return language;
    }

    public long getSizeInBytes() {
        return sizeInBytes;
    }

    public String getContent() {
        return content;
    }
}
