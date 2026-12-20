package com.codebase.backend.git.service;

import com.codebase.backend.git.dto.GitComparisonResponse;
import com.codebase.backend.git.dto.GitFetchResponse;
import com.codebase.backend.git.dto.GitFileChange;
import com.codebase.backend.git.dto.GitFileDiffResponse;
import com.codebase.backend.repository.entity.Repository;
import com.codebase.backend.repository.repository.RepositoryRepository;

import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.diff.DiffEntry;
import org.eclipse.jgit.diff.DiffFormatter;
import org.eclipse.jgit.diff.Edit;
import org.eclipse.jgit.lib.ObjectId;
import org.eclipse.jgit.lib.ObjectLoader;
import org.eclipse.jgit.lib.ObjectReader;
import org.eclipse.jgit.treewalk.TreeWalk;
import org.eclipse.jgit.transport.RefSpec;
import org.eclipse.jgit.revwalk.RevCommit;
import org.eclipse.jgit.revwalk.RevWalk;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Service
public class GitChangeService {

    private static final int DEFAULT_DEPTH = 50;
    private static final int MAX_DIFF_FILE_SIZE = 1024 * 1024;
    private static final int MAX_DEPTH = 500;
    private static final int FETCH_TIMEOUT_SECONDS = 60;

    private final RepositoryRepository repositoryRepository;

    public GitChangeService(RepositoryRepository repositoryRepository) {
        this.repositoryRepository = repositoryRepository;
    }

    @Transactional(readOnly = true)
    public GitFetchResponse fetchHistory(String repositoryId, int depth)
            throws IOException {

        if (depth < 2 || depth > MAX_DEPTH) {
            throw new IllegalArgumentException(
                    "Fetch depth must be between 2 and " + MAX_DEPTH
            );
        }

        Repository repository = getRepository(repositoryId);
        Path repositoryPath = getRepositoryPath(repository);

        String branch = repository.getDefaultBranch();

        if (branch == null || !isValidBranchName(branch)) {
            throw new IllegalArgumentException(
                    "Repository has an invalid default branch"
            );
        }

        try (Git git = Git.open(repositoryPath.toFile())) {

            String refSpec =
                    "+refs/heads/" + branch
                    + ":refs/remotes/origin/" + branch;

            git.fetch()
                    .setRemote("origin")
                    .setRefSpecs(new RefSpec(refSpec))
                    .setDepth(depth)
                    .setTimeout(FETCH_TIMEOUT_SECONDS)
                    .call();

            ObjectId fetchedHead = git.getRepository().resolve(
                    "refs/remotes/origin/" + branch
            );

            if (fetchedHead == null) {
                throw new IllegalStateException(
                        "Remote branch could not be resolved after fetching"
                );
            }

            return new GitFetchResponse(
                    repository.getId(),
                    repository.getName(),
                    "origin",
                    branch,
                    depth,
                    fetchedHead.name(),
                    "Git history fetched successfully"
            );

        } catch (org.eclipse.jgit.api.errors.GitAPIException exception) {

            throw new IllegalStateException(
                    "Unable to fetch Git history: " + exception.getMessage(),
                    exception
            );
        }
    }

    @Transactional(readOnly = true)
    public GitComparisonResponse compareCommits(
            String repositoryId,
            String base,
            String head
    ) throws IOException {

        validateReference(base, "base");
        validateReference(head, "head");

        Repository repository = getRepository(repositoryId);
        Path repositoryPath = getRepositoryPath(repository);

        try (Git git = Git.open(repositoryPath.toFile())) {

            org.eclipse.jgit.lib.Repository jgitRepository =
                    git.getRepository();

            ObjectId baseId = jgitRepository.resolve(base + "^{commit}");
            ObjectId headId = jgitRepository.resolve(head + "^{commit}");

            if (baseId == null) {
                throw new IllegalArgumentException(
                        "Base Git reference not found: " + base
                );
            }

            if (headId == null) {
                throw new IllegalArgumentException(
                        "Head Git reference not found: " + head
                );
            }

            if (baseId.equals(headId)) {
                throw new IllegalArgumentException(
                        "Base and head references point to the same commit"
                );
            }

            List<GitFileChange> changes = new ArrayList<>();

            int additions = 0;
            int deletions = 0;

            try (
                    RevWalk revWalk = new RevWalk(jgitRepository);
                    DiffFormatter formatter =
                            new DiffFormatter(new ByteArrayOutputStream())
            ) {

                RevCommit baseCommit = revWalk.parseCommit(baseId);
                RevCommit headCommit = revWalk.parseCommit(headId);

                formatter.setRepository(jgitRepository);
                formatter.setDetectRenames(true);

                List<DiffEntry> entries = formatter.scan(
                        baseCommit.getTree(),
                        headCommit.getTree()
                );

                for (DiffEntry entry : entries) {

                    int fileAdditions = 0;
                    int fileDeletions = 0;

                    var fileHeader = formatter.toFileHeader(entry);

                    for (Edit edit : fileHeader.toEditList()) {
                        fileDeletions += edit.getLengthA();
                        fileAdditions += edit.getLengthB();
                    }

                    additions += fileAdditions;
                    deletions += fileDeletions;

                    String changeType = entry.getChangeType().name();

String oldPath = switch (changeType) {
    case "ADD" -> null;
    default -> entry.getOldPath();
};

String newPath = switch (changeType) {
    case "DELETE" -> null;
    default -> entry.getNewPath();
};

changes.add(new GitFileChange(
        changeType,
        oldPath,
        newPath,
        fileAdditions,
        fileDeletions
));
                }
            }

            int addedFiles = countChanges(changes, "ADD");
            int modifiedFiles = countChanges(changes, "MODIFY");
            int deletedFiles = countChanges(changes, "DELETE");
            int renamedFiles = countChanges(changes, "RENAME");

            return new GitComparisonResponse(
                    repository.getId(),
                    repository.getName(),
                    baseId.name(),
                    headId.name(),
                    changes.size(),
                    addedFiles,
                    modifiedFiles,
                    deletedFiles,
                    renamedFiles,
                    additions,
                    deletions,
                    changes
            );

        }
    }


    @Transactional(readOnly = true)
    public GitFileDiffResponse getFileDiff(
            String repositoryId,
            String base,
            String head,
            String filePath
    ) throws IOException {

        validateReference(base, "base");
        validateReference(head, "head");
        validateFilePath(filePath);

        Repository repository = getRepository(repositoryId);
        Path repositoryPath = getRepositoryPath(repository);

        try (Git git = Git.open(repositoryPath.toFile())) {

            org.eclipse.jgit.lib.Repository jgitRepository =
                    git.getRepository();

            ObjectId baseId = jgitRepository.resolve(base + "^{commit}");
            ObjectId headId = jgitRepository.resolve(head + "^{commit}");

            if (baseId == null || headId == null) {
                throw new IllegalArgumentException(
                        "Base or head Git reference could not be found"
                );
            }

            if (baseId.equals(headId)) {
                throw new IllegalArgumentException(
                        "Base and head references point to the same commit"
                );
            }

            try (
                    RevWalk revWalk = new RevWalk(jgitRepository);
                    DiffFormatter formatter =
                            new DiffFormatter(new ByteArrayOutputStream());
                    ObjectReader reader = jgitRepository.newObjectReader()
            ) {

                RevCommit baseCommit = revWalk.parseCommit(baseId);
                RevCommit headCommit = revWalk.parseCommit(headId);

                formatter.setRepository(jgitRepository);
                formatter.setDetectRenames(true);

                List<DiffEntry> entries = formatter.scan(
                        baseCommit.getTree(),
                        headCommit.getTree()
                );

                DiffEntry selected = entries.stream()
                        .filter(entry ->
                                filePath.equals(entry.getOldPath())
                                || filePath.equals(entry.getNewPath()))
                        .findFirst()
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "File was not changed between these commits: "
                                                + filePath
                                )
                        );

                String oldPath = selected.getOldPath()
                        .equals(DiffEntry.DEV_NULL)
                        ? null : selected.getOldPath();

                String newPath = selected.getNewPath()
                        .equals(DiffEntry.DEV_NULL)
                        ? null : selected.getNewPath();

                BlobData oldBlob = oldPath == null
                        ? BlobData.empty()
                        : readBlob(
                                reader,
                                baseCommit.getTree(),
                                oldPath
                        );

                BlobData newBlob = newPath == null
                        ? BlobData.empty()
                        : readBlob(
                                reader,
                                headCommit.getTree(),
                                newPath
                        );

                boolean binary = oldBlob.binary() || newBlob.binary();

                boolean tooLarge =
                        oldBlob.tooLarge() || newBlob.tooLarge();

                if (binary || tooLarge) {

                    String message = binary
                            ? "Binary files cannot be displayed as text."
                            : "File exceeds the 1 MB diff viewer content limit.";

                    return new GitFileDiffResponse(
                            repository.getId(),
                            repository.getName(),
                            baseId.name(),
                            headId.name(),
                            selected.getChangeType().name(),
                            oldPath,
                            newPath,
                            null,
                            null,
                            null,
                            binary,
                            false,
                            message
                    );
                }

                ByteArrayOutputStream patchOutput =
                        new ByteArrayOutputStream();

                try (DiffFormatter patchFormatter =
                             new DiffFormatter(patchOutput)) {

                    patchFormatter.setRepository(jgitRepository);
                    patchFormatter.setDetectRenames(true);
                    patchFormatter.format(selected);
                }

                return new GitFileDiffResponse(
                        repository.getId(),
                        repository.getName(),
                        baseId.name(),
                        headId.name(),
                        selected.getChangeType().name(),
                        oldPath,
                        newPath,
                        new String(
                                oldBlob.bytes(),
                                java.nio.charset.StandardCharsets.UTF_8
                        ),
                        new String(
                                newBlob.bytes(),
                                java.nio.charset.StandardCharsets.UTF_8
                        ),
                        patchOutput.toString(
                                java.nio.charset.StandardCharsets.UTF_8
                        ),
                        false,
                        true,
                        "File diff loaded successfully"
                );
            }
        }
    }

    private BlobData readBlob(
            ObjectReader reader,
            org.eclipse.jgit.revwalk.RevTree tree,
            String path
    ) throws IOException {

        try (TreeWalk treeWalk = TreeWalk.forPath(reader, path, tree)) {

            if (treeWalk == null) {
                throw new IllegalArgumentException(
                        "File could not be found in the requested commit: " + path
                );
            }

            ObjectLoader loader = reader.open(treeWalk.getObjectId(0));

            if (loader.getSize() > MAX_DIFF_FILE_SIZE) {
                return new BlobData(null, false, true);
            }

            byte[] bytes = loader.getBytes(MAX_DIFF_FILE_SIZE);

            boolean binary = org.eclipse.jgit.diff.RawText.isBinary(bytes);

            return new BlobData(
                    binary ? null : bytes,
                    binary,
                    false
            );
        }
    }

    private void validateFilePath(String filePath) {

        if (filePath == null || filePath.isBlank()
                || filePath.length() > 1000
                || filePath.startsWith("/")
                || filePath.contains("\\")
                || filePath.contains("\0")) {

            throw new IllegalArgumentException("Invalid Git file path");
        }

        for (String segment : filePath.split("/")) {
            if (segment.equals("..") || segment.isBlank()) {
                throw new IllegalArgumentException("Invalid Git file path");
            }
        }
    }

    private record BlobData(
            byte[] bytes,
            boolean binary,
            boolean tooLarge
    ) {
        private static BlobData empty() {
            return new BlobData(new byte[0], false, false);
        }
    }
    private Repository getRepository(String repositoryId) {

        return repositoryRepository.findById(repositoryId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Repository not found")
                );
    }

    private Path getRepositoryPath(Repository repository) {

        String localPath = repository.getLocalPath();

        if (localPath == null || localPath.isBlank()) {
            throw new IllegalStateException(
                    "Repository has not been cloned yet"
            );
        }

        Path path = Path.of(localPath).toAbsolutePath().normalize();

        if (!Files.isDirectory(path)
                || !Files.isDirectory(path.resolve(".git"))) {

            throw new IllegalStateException(
                    "Local Git repository directory does not exist or is invalid"
            );
        }

        return path;
    }

    private void validateReference(String reference, String fieldName) {

        if (reference == null || reference.isBlank()) {
            throw new IllegalArgumentException(
                    fieldName + " Git reference cannot be blank"
            );
        }

        if (reference.length() > 200
                || reference.startsWith("-")
                || reference.contains("..")
                || reference.contains("@{")
                || reference.contains("\\")
                || reference.contains(" ")) {

            throw new IllegalArgumentException(
                    "Invalid " + fieldName + " Git reference"
            );
        }
    }

    private boolean isValidBranchName(String branch) {

        return branch.matches("[A-Za-z0-9._/-]+")
                && !branch.startsWith("-")
                && !branch.startsWith("/")
                && !branch.endsWith("/")
                && !branch.contains("..")
                && !branch.contains("//")
                && !branch.contains("@{");
    }

    private int countChanges(List<GitFileChange> changes, String type) {

        return (int) changes.stream()
                .filter(change -> change.changeType().equals(type))
                .count();
    }
}

