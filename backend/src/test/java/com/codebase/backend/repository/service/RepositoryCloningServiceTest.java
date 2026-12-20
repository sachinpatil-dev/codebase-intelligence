package com.codebase.backend.repository.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class RepositoryCloningServiceTest {

    @TempDir
    Path temporaryDirectory;

    private Path workspace;
    private RepositoryCloningService cloningService;

    @BeforeEach
    void setUp() throws IOException {
        workspace = temporaryDirectory.resolve("repositories");
        Files.createDirectories(workspace);

        cloningService = new RepositoryCloningService(workspace);
    }

    @Test
    void shouldRejectHttpRepositoryUrl() {
        assertThrows(
                IllegalArgumentException.class,
                () -> cloningService.cloneRepository(
                        "repo-1",
                        "http://github.com/example/project.git",
                        "main"
                )
        );
    }

    @Test
    void shouldRejectNonGitHubRepositoryUrl() {
        assertThrows(
                IllegalArgumentException.class,
                () -> cloningService.cloneRepository(
                        "repo-1",
                        "https://gitlab.com/example/project.git",
                        "main"
                )
        );
    }

    @Test
    void shouldRejectGitHubUrlWithCustomPort() {
        assertThrows(
                IllegalArgumentException.class,
                () -> cloningService.cloneRepository(
                        "repo-1",
                        "https://github.com:8443/example/project.git",
                        "main"
                )
        );
    }

    @Test
    void shouldRejectGitHubUrlWithEmbeddedCredentials() {
        assertThrows(
                IllegalArgumentException.class,
                () -> cloningService.cloneRepository(
                        "repo-1",
                        "https://user:password@github.com/example/project.git",
                        "main"
                )
        );
    }

    @Test
    void shouldRejectMalformedRepositoryUrl() {
        assertThrows(
                IllegalArgumentException.class,
                () -> cloningService.cloneRepository(
                        "repo-1",
                        "not-a-valid-url",
                        "main"
                )
        );
    }

    @Test
    void shouldRejectNullRepositoryUrl() {
        assertThrows(
                NullPointerException.class,
                () -> cloningService.cloneRepository(
                        "repo-1",
                        null,
                        "main"
                )
        );
    }

    @Test
    void shouldRejectRepositoryIdThatEscapesWorkspace() {
        assertThrows(
                IllegalArgumentException.class,
                () -> cloningService.cloneRepository(
                        "../outside",
                        "https://github.com/example/project.git",
                        "main"
                )
        );
    }

    @Test
    void shouldRejectRepositoryIdEqualToWorkspace() {
        assertThrows(
                IllegalArgumentException.class,
                () -> cloningService.cloneRepository(
                        ".",
                        "https://github.com/example/project.git",
                        "main"
                )
        );
    }

    @Test
    void shouldRejectExistingRepositoryDirectory() throws IOException {
        Path existingDirectory = workspace.resolve("repo-1");
        Files.createDirectories(existingDirectory);

        assertThrows(
                IllegalArgumentException.class,
                () -> cloningService.cloneRepository(
                        "repo-1",
                        "https://github.com/example/project.git",
                        "main"
                )
        );

        assertTrue(Files.exists(existingDirectory));
    }

    @Test
    void shouldDeleteDirectoryAndItsContentsAfterFailure() throws Exception {
        Path directory = workspace.resolve("cleanup-test");
        Path nestedDirectory = directory.resolve("nested");
        Files.createDirectories(nestedDirectory);

        Path file = nestedDirectory.resolve("sample.txt");
        Files.writeString(file, "temporary content");

        Method deleteDirectoryMethod =
                RepositoryCloningService.class.getDeclaredMethod(
                        "deleteDirectory",
                        Path.class
                );

        deleteDirectoryMethod.setAccessible(true);
        deleteDirectoryMethod.invoke(cloningService, directory);

        assertFalse(Files.exists(directory));
    }

    @Test
    void shouldAllowDeletingNonExistingDirectory() throws Exception {
        Path missingDirectory = workspace.resolve("missing");

        Method deleteDirectoryMethod =
                RepositoryCloningService.class.getDeclaredMethod(
                        "deleteDirectory",
                        Path.class
                );

        deleteDirectoryMethod.setAccessible(true);
        assertDoesNotThrow(
                () -> deleteDirectoryMethod.invoke(
                        cloningService,
                        missingDirectory
                )
        );
    }

    @Test
    void shouldRejectEmptyRepositoryIdThatResolvesToWorkspace() {
        assertThrows(
                IllegalArgumentException.class,
                () -> cloningService.cloneRepository(
                        "",
                        "https://github.com/example/project.git",
                        "main"
                )
        );
    }
}
