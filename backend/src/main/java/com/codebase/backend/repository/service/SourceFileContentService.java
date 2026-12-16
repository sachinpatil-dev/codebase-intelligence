
package com.codebase.backend.repository.service;

import com.codebase.backend.repository.dto.SourceFileContentResponse;
import com.codebase.backend.repository.entity.Repository;
import com.codebase.backend.repository.repository.RepositoryRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class SourceFileContentService {

    private static final long MAX_FILE_SIZE = 1024 * 1024;

    private final RepositoryRepository repositoryRepository;

    public SourceFileContentService(
            RepositoryRepository repositoryRepository) {
        this.repositoryRepository = repositoryRepository;
    }

    @Transactional(readOnly = true)
    public SourceFileContentResponse getFileContent(
            String repositoryId,
            String requestedPath) {

        Repository repository = repositoryRepository.findById(repositoryId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Repository not found"));

        if (repository.getLocalPath() == null
                || repository.getLocalPath().isBlank()) {
            throw new IllegalStateException("Repository has not been cloned");
        }

        if (requestedPath == null || requestedPath.isBlank()) {
            throw new IllegalArgumentException("File path is required");
        }

        try {
            Path root = Path.of(repository.getLocalPath())
                    .toRealPath();

            Path relativePath = Path.of(requestedPath);

            if (relativePath.isAbsolute()) {
                throw new IllegalArgumentException("Invalid file path");
            }

            Path file = root.resolve(relativePath).normalize();

            if (!file.startsWith(root) || file.equals(root)) {
                throw new IllegalArgumentException("Invalid file path");
            }

            Path realFile = file.toRealPath();

            if (!realFile.startsWith(root)) {
                throw new IllegalArgumentException("Access denied");
            }

            if (!Files.isRegularFile(realFile)
                    || Files.isSymbolicLink(file)) {
                throw new IllegalArgumentException("Invalid source file");
            }

            String normalizedPath = root.relativize(realFile)
                    .toString()
                    .replace('\\', '/');

            if (normalizedPath.equals(".git")
                    || normalizedPath.startsWith(".git/")) {
                throw new IllegalArgumentException(
                        "Git internal files cannot be accessed");
            }

            long size = Files.size(realFile);

            if (size > MAX_FILE_SIZE) {
                throw new IllegalArgumentException(
                        "File exceeds the 1 MB preview limit");
            }

            String content = Files.readString(
                    realFile,
                    StandardCharsets.UTF_8
            );

            String fileName = realFile.getFileName().toString();
            String extension = getExtension(fileName);

            return new SourceFileContentResponse(
                    repositoryId,
                    normalizedPath,
                    fileName,
                    extension,
                    size,
                    content
            );

        } catch (IOException exception) {
            throw new IllegalArgumentException(
                    "Unable to read the requested source file",
                    exception
            );
        }
    }

    private String getExtension(String fileName) {

        int dotIndex = fileName.lastIndexOf('.');

        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return "unknown";
        }

        return fileName.substring(dotIndex + 1).toLowerCase();
    }
}
