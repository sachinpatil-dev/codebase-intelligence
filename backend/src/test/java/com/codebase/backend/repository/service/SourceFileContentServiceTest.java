package com.codebase.backend.repository.service;

import com.codebase.backend.repository.dto.SourceFileContentResponse;
import com.codebase.backend.repository.entity.Repository;
import com.codebase.backend.repository.repository.RepositoryRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.Assumptions;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SourceFileContentServiceTest {

    @TempDir
    Path temporaryDirectory;

    private RepositoryRepository repositoryRepository;
    private SourceFileContentService sourceFileContentService;
    private Path repositoryRoot;
    private Repository repository;

    @BeforeEach
    void setUp() throws IOException {
        repositoryRepository = mock(RepositoryRepository.class);
        sourceFileContentService =
                new SourceFileContentService(repositoryRepository);

        repositoryRoot = temporaryDirectory.resolve("repository");
        Files.createDirectories(repositoryRoot);

        repository = new Repository();
        repository.setLocalPath(repositoryRoot.toString());

        when(repositoryRepository.findById("repo-1"))
                .thenReturn(Optional.of(repository));
    }

    @Test
    void shouldReturnSourceFileContentSuccessfully() throws IOException {
        String content = "public class Student {}";
        Files.writeString(repositoryRoot.resolve("Student.java"), content);

        SourceFileContentResponse response =
                sourceFileContentService.getFileContent(
                        "repo-1",
                        "Student.java"
                );

        assertEquals("repo-1", response.getRepositoryId());
        assertEquals("Student.java", response.getFilePath());
        assertEquals("Student.java", response.getFileName());
        assertEquals("java", response.getLanguage());
        assertEquals(content, response.getContent());
        assertEquals(content.length(), response.getSizeInBytes());
    }

    @Test
    void shouldRejectMissingRepository() {
        when(repositoryRepository.findById("missing"))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> sourceFileContentService.getFileContent(
                        "missing",
                        "Student.java"
                )
        );

        assertEquals("Repository not found", exception.getMessage());
    }

    @Test
    void shouldRejectRepositoryWithoutLocalPath() {
        repository.setLocalPath(null);

        assertThrows(
                IllegalStateException.class,
                () -> sourceFileContentService.getFileContent(
                        "repo-1",
                        "Student.java"
                )
        );
    }

    @Test
    void shouldRejectBlankRepositoryPath() {
        repository.setLocalPath("   ");

        assertThrows(
                IllegalStateException.class,
                () -> sourceFileContentService.getFileContent(
                        "repo-1",
                        "Student.java"
                )
        );
    }

    @Test
    void shouldRejectNullRequestedPath() {
        assertThrows(
                IllegalArgumentException.class,
                () -> sourceFileContentService.getFileContent(
                        "repo-1",
                        null
                )
        );
    }

    @Test
    void shouldRejectBlankRequestedPath() {
        assertThrows(
                IllegalArgumentException.class,
                () -> sourceFileContentService.getFileContent(
                        "repo-1",
                        "   "
                )
        );
    }

    @Test
    void shouldRejectAbsoluteFilePath() {
        Path outsideFile = temporaryDirectory.resolve("outside.java");

        assertThrows(
                IllegalArgumentException.class,
                () -> sourceFileContentService.getFileContent(
                        "repo-1",
                        outsideFile.toString()
                )
        );
    }

    @Test
    void shouldRejectPathTraversal() {
        assertThrows(
                IllegalArgumentException.class,
                () -> sourceFileContentService.getFileContent(
                        "repo-1",
                        "../outside.java"
                )
        );
    }

    @Test
    void shouldRejectFileOutsideRepositoryUsingNestedTraversal() {
        assertThrows(
                IllegalArgumentException.class,
                () -> sourceFileContentService.getFileContent(
                        "repo-1",
                        "nested/../../outside.java"
                )
        );
    }

    @Test
    void shouldRejectMissingSourceFile() {
        assertThrows(
                IllegalArgumentException.class,
                () -> sourceFileContentService.getFileContent(
                        "repo-1",
                        "Missing.java"
                )
        );
    }

    @Test
    void shouldRejectDirectoryInsteadOfFile() throws IOException {
        Files.createDirectories(repositoryRoot.resolve("src"));

        assertThrows(
                IllegalArgumentException.class,
                () -> sourceFileContentService.getFileContent(
                        "repo-1",
                        "src"
                )
        );
    }

    @Test
    void shouldRejectGitInternalFiles() throws IOException {
        Path gitDirectory = repositoryRoot.resolve(".git");
        Files.createDirectories(gitDirectory);
        Files.writeString(
                gitDirectory.resolve("config"),
                "[core]\n"
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> sourceFileContentService.getFileContent(
                        "repo-1",
                        ".git/config"
                )
        );

        assertEquals(
                "Git internal files cannot be accessed",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectFileLargerThanOneMegabyte() throws IOException {
        Path largeFile = repositoryRoot.resolve("large.java");

        Files.write(
                largeFile,
                new byte[1024 * 1024 + 1]
        );

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> sourceFileContentService.getFileContent(
                        "repo-1",
                        "large.java"
                )
        );

        assertEquals(
                "File exceeds the 1 MB preview limit",
                exception.getMessage()
        );
    }

    @Test
    void shouldAcceptFileExactlyOneMegabyte() throws IOException {
        Path file = repositoryRoot.resolve("limit.java");
        byte[] content = new byte[1024 * 1024];

        Files.write(file, content);

        SourceFileContentResponse response =
                sourceFileContentService.getFileContent(
                        "repo-1",
                        "limit.java"
                );

        assertEquals(1024 * 1024, response.getSizeInBytes());
        assertEquals(1024 * 1024, response.getContent().length());
    }

    @Test
    void shouldReturnUnknownForFileWithoutExtension() throws IOException {
        Files.writeString(
                repositoryRoot.resolve("Makefile"),
                "build:"
        );

        SourceFileContentResponse response =
                sourceFileContentService.getFileContent(
                        "repo-1",
                        "Makefile"
                );

        assertEquals("unknown", response.getLanguage());
    }

    @Test
    void shouldReturnUnknownForFileEndingWithDot() throws IOException {
        Files.writeString(
                repositoryRoot.resolve("README."),
                "Documentation"
        );

        SourceFileContentResponse response =
                sourceFileContentService.getFileContent(
                        "repo-1",
                        "README."
                );

        assertEquals("unknown", response.getLanguage());
    }

    @Test
    void shouldConvertExtensionToLowercase() throws IOException {
        Files.writeString(
                repositoryRoot.resolve("Student.JAVA"),
                "class Student {}"
        );

        SourceFileContentResponse response =
                sourceFileContentService.getFileContent(
                        "repo-1",
                        "Student.JAVA"
                );

        assertEquals("java", response.getLanguage());
    }

    @Test
    void shouldReturnNestedFileWithNormalizedPath() throws IOException {
        Path nestedDirectory = repositoryRoot.resolve("src/main/java");
        Files.createDirectories(nestedDirectory);

        Files.writeString(
                nestedDirectory.resolve("Student.java"),
                "class Student {}"
        );

        SourceFileContentResponse response =
                sourceFileContentService.getFileContent(
                        "repo-1",
                        "src/main/java/Student.java"
                );

        assertEquals(
                "src/main/java/Student.java",
                response.getFilePath()
        );
    }

    @Test
    void shouldRejectSymbolicLinkWhenSupported() throws IOException {
        Path outsideFile = temporaryDirectory.resolve("outside.java");
        Files.writeString(outsideFile, "class Outside {}");

        Path symbolicLink = repositoryRoot.resolve("linked.java");

        try {
            Files.createSymbolicLink(symbolicLink, outsideFile);
        } catch (UnsupportedOperationException | IOException
                 | SecurityException exception) {
            Assumptions.abort(
                    "Symbolic links are unavailable in this environment"
            );
        }

        assertThrows(
                IllegalArgumentException.class,
                () -> sourceFileContentService.getFileContent(
                        "repo-1",
                        "linked.java"
                )
        );
    }
}
