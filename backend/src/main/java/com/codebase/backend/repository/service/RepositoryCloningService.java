
package com.codebase.backend.repository.service;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.api.errors.GitAPIException;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;

@Service
public class RepositoryCloningService {

    private static final int CLONE_TIMEOUT_SECONDS = 60;
    private static final int MAX_FILES = 20000;
    private static final long MAX_SIZE_BYTES = 500L * 1024 * 1024;

    private final Path repositoryWorkspace;

    public RepositoryCloningService(Path repositoryWorkspace) {
        this.repositoryWorkspace = repositoryWorkspace;
    }

    public Path cloneRepository(
            String repositoryId,
            String repositoryUrl,
            String branch) throws IOException, GitAPIException {

        validateGitHubUrl(repositoryUrl);

        Path targetDirectory = repositoryWorkspace
                .resolve(repositoryId)
                .normalize();

        if (!targetDirectory.startsWith(repositoryWorkspace)
                || targetDirectory.equals(repositoryWorkspace)) {
            throw new IllegalArgumentException("Invalid repository directory");
        }

        if (Files.exists(targetDirectory)) {
            throw new IllegalArgumentException(
                    "Repository directory already exists"
            );
        }

        try {
            try (Git git = Git.cloneRepository()
                    .setURI(repositoryUrl)
                    .setDirectory(targetDirectory.toFile())
                    .setBranch(branch)
                    .setDepth(1)
                    .setTimeout(CLONE_TIMEOUT_SECONDS)
                    .call()) {

                validateClonedFiles(targetDirectory);
            }

            return targetDirectory;

        } catch (IOException | GitAPIException | RuntimeException exception) {
            deleteDirectory(targetDirectory);
            throw exception;
        }
    }

    private void validateGitHubUrl(String repositoryUrl) {

        try {
            URI uri = URI.create(repositoryUrl);

            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || !"github.com".equalsIgnoreCase(uri.getHost())
                    || uri.getPort() != -1
                    || uri.getUserInfo() != null) {
                throw new IllegalArgumentException(
                        "Only HTTPS GitHub repositories are allowed"
                );
            }

        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Invalid GitHub repository URL");
        }
    }

    private void validateClonedFiles(Path directory) throws IOException {

        int[] fileCount = {0};
        long[] totalSize = {0};

        Files.walkFileTree(directory, new SimpleFileVisitor<>() {

            @Override
            public FileVisitResult preVisitDirectory(
                    Path dir, BasicFileAttributes attributes) {

                if (!dir.equals(directory)
                        && dir.getFileName().toString().equals(".git")) {
                    return FileVisitResult.SKIP_SUBTREE;
                }

                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(
                    Path file, BasicFileAttributes attributes) throws IOException {

                if (attributes.isSymbolicLink()) {
                    throw new IOException("Symbolic links are not allowed");
                }

                fileCount[0]++;
                totalSize[0] += attributes.size();

                if (fileCount[0] > MAX_FILES) {
                    throw new IOException("Repository contains too many files");
                }

                if (totalSize[0] > MAX_SIZE_BYTES) {
                    throw new IOException("Repository exceeds the size limit");
                }

                return FileVisitResult.CONTINUE;
            }
        });
    }

    private void deleteDirectory(Path directory) throws IOException {

        if (!Files.exists(directory)) {
            return;
        }

        Files.walkFileTree(directory, new SimpleFileVisitor<>() {

            @Override
            public FileVisitResult visitFile(
                    Path file, BasicFileAttributes attributes) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(
                    Path dir, IOException exception) throws IOException {

                if (exception != null) {
                    throw exception;
                }

                Files.delete(dir);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}
