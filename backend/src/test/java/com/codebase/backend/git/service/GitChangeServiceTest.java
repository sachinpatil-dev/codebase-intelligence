
package com.codebase.backend.git.service;

import com.codebase.backend.git.dto.GitComparisonResponse;
import com.codebase.backend.git.dto.GitFileChange;
import com.codebase.backend.repository.entity.Repository;
import com.codebase.backend.repository.repository.RepositoryRepository;

import org.eclipse.jgit.api.Git;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GitChangeServiceTest {

    private static final String REPOSITORY_ID = "repo-1";

    @Mock
    private RepositoryRepository repositoryRepository;

    @TempDir
    Path temporaryDirectory;

    private GitChangeService gitChangeService;
    private Git git;
    private Repository repository;

    private String baseCommit;
    private String headCommit;

    @BeforeEach
    void setUp() throws Exception {

        gitChangeService = new GitChangeService(repositoryRepository);

        Path repositoryPath = temporaryDirectory.resolve("repository");

        git = Git.init()
                .setDirectory(repositoryPath.toFile())
                .call();

        repository = mock(Repository.class);

       lenient().when(repository.getId()).thenReturn(REPOSITORY_ID);
lenient().when(repository.getName()).thenReturn("Test Repository");
lenient().when(repository.getLocalPath()).thenReturn(repositoryPath.toString());

lenient().when(repositoryRepository.findById(REPOSITORY_ID))
        .thenReturn(Optional.of(repository));

        Files.writeString(
                repositoryPath.resolve("modified.txt"),
                "old line 1\nold line 2\n"
        );

        Files.writeString(
                repositoryPath.resolve("deleted.txt"),
                "this file will be deleted\n"
        );

        Files.writeString(
                repositoryPath.resolve("old-name.txt"),
                "rename this file\n"
        );

        git.add().addFilepattern(".").call();

        baseCommit = git.commit()
                .setMessage("Base commit")
                .setAuthor("Test User", "test@example.com")
                .call()
                .getName();

        Files.writeString(
                repositoryPath.resolve("modified.txt"),
                "new line 1\nnew line 2\nnew line 3\n"
        );

        Files.writeString(
                repositoryPath.resolve("added.txt"),
                "new file line 1\nnew file line 2\n"
        );

        Files.delete(repositoryPath.resolve("deleted.txt"));

        Files.move(
                repositoryPath.resolve("old-name.txt"),
                repositoryPath.resolve("new-name.txt")
        );

        git.add().addFilepattern(".").call();
        git.rm().addFilepattern("deleted.txt").call();

        headCommit = git.commit()
                .setMessage("Head commit")
                .setAuthor("Test User", "test@example.com")
                .call()
                .getName();
    }

    @AfterEach
    void tearDown() {
        if (git != null) {
            git.close();
        }
    }

    @Test
    void shouldCompareTwoCommitsSuccessfully() throws IOException {

        GitComparisonResponse response =
                gitChangeService.compareCommits(
                        REPOSITORY_ID,
                        baseCommit,
                        headCommit
                );

        assertEquals(REPOSITORY_ID, response.repositoryId());
        assertEquals("Test Repository", response.repositoryName());
        assertEquals(baseCommit, response.baseCommit());
        assertEquals(headCommit, response.headCommit());

        assertEquals(4, response.totalChangedFiles());
        assertEquals(1, response.totalAddedFiles());
        assertEquals(1, response.totalModifiedFiles());
        assertEquals(1, response.totalDeletedFiles());
        assertEquals(1, response.totalRenamedFiles());
    }

    @Test
    void shouldReturnNullOldPathForAddedFile() throws IOException {

        GitComparisonResponse response =
                gitChangeService.compareCommits(
                        REPOSITORY_ID,
                        baseCommit,
                        headCommit
                );

        GitFileChange added = response.changes().stream()
                .filter(change -> "ADD".equals(change.changeType()))
                .findFirst()
                .orElseThrow();

        assertNull(added.oldPath());
        assertEquals("added.txt", added.newPath());
    }

    @Test
    void shouldReturnNullNewPathForDeletedFile() throws IOException {

        GitComparisonResponse response =
                gitChangeService.compareCommits(
                        REPOSITORY_ID,
                        baseCommit,
                        headCommit
                );

        GitFileChange deleted = response.changes().stream()
                .filter(change -> "DELETE".equals(change.changeType()))
                .findFirst()
                .orElseThrow();

        assertEquals("deleted.txt", deleted.oldPath());
        assertNull(deleted.newPath());
    }

    @Test
    void shouldIdentifyRenamedFile() throws IOException {

        GitComparisonResponse response =
                gitChangeService.compareCommits(
                        REPOSITORY_ID,
                        baseCommit,
                        headCommit
                );

        GitFileChange renamed = response.changes().stream()
                .filter(change -> "RENAME".equals(change.changeType()))
                .findFirst()
                .orElseThrow();

        assertEquals("old-name.txt", renamed.oldPath());
        assertEquals("new-name.txt", renamed.newPath());
    }

    @Test
    void shouldRejectSameCommitReferences() {

        assertThrows(
                IllegalArgumentException.class,
                () -> gitChangeService.compareCommits(
                        REPOSITORY_ID,
                        baseCommit,
                        baseCommit
                )
        );
    }

    @Test
    void shouldRejectMissingBaseCommit() {

        assertThrows(
                IllegalArgumentException.class,
                () -> gitChangeService.compareCommits(
                        REPOSITORY_ID,
                        "missing-base-commit",
                        headCommit
                )
        );
    }

    @Test
    void shouldRejectMissingHeadCommit() {

        assertThrows(
                IllegalArgumentException.class,
                () -> gitChangeService.compareCommits(
                        REPOSITORY_ID,
                        baseCommit,
                        "missing-head-commit"
                )
        );
    }

    @Test
    void shouldRejectInvalidReference() {

        assertThrows(
                IllegalArgumentException.class,
                () -> gitChangeService.compareCommits(
                        REPOSITORY_ID,
                        "../invalid",
                        headCommit
                )
        );
    }

    @Test
    void shouldRejectMissingRepository() {

        when(repositoryRepository.findById("missing"))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> gitChangeService.compareCommits(
                        "missing",
                        baseCommit,
                        headCommit
                )
        );
    }

    @Test
    void shouldRejectBlankBaseReference() {

        assertThrows(
                IllegalArgumentException.class,
                () -> gitChangeService.compareCommits(
                        REPOSITORY_ID,
                        " ",
                        headCommit
                )
        );
    }

    @Test
    void shouldReturnDiffForModifiedFile() throws IOException {

        var response = gitChangeService.getFileDiff(
                REPOSITORY_ID, baseCommit, headCommit, "modified.txt"
        );

        assertEquals("MODIFY", response.changeType());
        assertEquals("modified.txt", response.oldPath());
        assertEquals("modified.txt", response.newPath());
        assertTrue(response.oldContent().contains("old line 1"));
        assertTrue(response.newContent().contains("new line 1"));
        assertTrue(response.patch().contains("new line 3"));
        assertFalse(response.binary());
        assertTrue(response.contentAvailable());
    }

    @Test
    void shouldReturnDiffForAddedFile() throws IOException {

        var response = gitChangeService.getFileDiff(
                REPOSITORY_ID, baseCommit, headCommit, "added.txt"
        );

        assertEquals("ADD", response.changeType());
        assertNull(response.oldPath());
        assertEquals("added.txt", response.newPath());
        assertTrue(response.oldContent().isEmpty());
        assertTrue(response.newContent().contains("new file line 1"));
    }

    @Test
    void shouldReturnDiffForDeletedFile() throws IOException {

        var response = gitChangeService.getFileDiff(
                REPOSITORY_ID, baseCommit, headCommit, "deleted.txt"
        );

        assertEquals("DELETE", response.changeType());
        assertEquals("deleted.txt", response.oldPath());
        assertNull(response.newPath());
        assertTrue(response.oldContent().contains("this file will be deleted"));
        assertTrue(response.newContent().isEmpty());
    }

    @Test
    void shouldReturnDiffForRenamedFile() throws IOException {

        var response = gitChangeService.getFileDiff(
                REPOSITORY_ID, baseCommit, headCommit, "new-name.txt"
        );

        assertEquals("RENAME", response.changeType());
        assertEquals("old-name.txt", response.oldPath());
        assertEquals("new-name.txt", response.newPath());
        assertTrue(response.oldContent().contains("rename this file"));
        assertTrue(response.newContent().contains("rename this file"));
    }

    @Test
    void shouldRejectFileNotPresentInCommitComparison() {

        assertThrows(
                IllegalArgumentException.class,
                () -> gitChangeService.getFileDiff(
                        REPOSITORY_ID, baseCommit, headCommit, "missing.txt"
                )
        );
    }

    @Test
    void shouldRejectInvalidFilePath() {

        assertThrows(
                IllegalArgumentException.class,
                () -> gitChangeService.getFileDiff(
                        REPOSITORY_ID, baseCommit, headCommit, "../secret.txt"
                )
        );
    }}
