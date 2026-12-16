
package com.codebase.backend.analysis.service;

import com.codebase.backend.analysis.model.SourceFile;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class SourceFileDiscoveryService {

    private static final Set<String> IGNORED_DIRECTORIES = Set.of(
            ".git",
            "node_modules",
            "target",
            "build",
            "dist",
            ".idea",
            ".vscode",
            "__pycache__",
            ".gradle",
            "venv",
            ".venv",
            "vendor",
            "coverage",
            ".next",
            ".nuxt",
            "out"
    );

    private static final Map<String, String> LANGUAGE_MAP = Map.ofEntries(
            Map.entry("java", "Java"),
            Map.entry("py", "Python"),
            Map.entry("cpp", "C++"),
            Map.entry("cc", "C++"),
            Map.entry("cxx", "C++"),
            Map.entry("hpp", "C++"),
            Map.entry("h", "C/C++"),
            Map.entry("c", "C"),
            Map.entry("js", "JavaScript"),
            Map.entry("jsx", "JavaScript"),
            Map.entry("mjs", "JavaScript"),
            Map.entry("cjs", "JavaScript"),
            Map.entry("ts", "TypeScript"),
            Map.entry("tsx", "TypeScript"),
            Map.entry("cs", "C#"),
            Map.entry("go", "Go"),
            Map.entry("rs", "Rust"),
            Map.entry("php", "PHP"),
            Map.entry("rb", "Ruby")
    );

    private static final long MAX_FILE_SIZE_BYTES = 2L * 1024 * 1024;
    private static final int MAX_SOURCE_FILES = 10000;
    private static final int MAX_DIRECTORY_DEPTH = 50;

    private final SourceCodeMetricsService sourceCodeMetricsService;

    public SourceFileDiscoveryService(
            SourceCodeMetricsService sourceCodeMetricsService) {
        this.sourceCodeMetricsService = sourceCodeMetricsService;
    }

    public List<SourceFile> discoverSourceFiles(Path repositoryPath)
            throws IOException {

        if (repositoryPath == null || !Files.isDirectory(repositoryPath)) {
            throw new IllegalArgumentException(
                    "Repository directory does not exist");
        }

        Path rootPath = repositoryPath.toRealPath();
        List<SourceFile> sourceFiles = new ArrayList<>();

        Files.walkFileTree(rootPath, new SimpleFileVisitor<>() {

            @Override
            public FileVisitResult preVisitDirectory(
                    Path directory,
                    BasicFileAttributes attributes) {

                if (!directory.equals(rootPath)
                        && IGNORED_DIRECTORIES.contains(
                                directory.getFileName().toString())) {
                    return FileVisitResult.SKIP_SUBTREE;
                }

                if (rootPath.relativize(directory).getNameCount()
                        > MAX_DIRECTORY_DEPTH) {
                    return FileVisitResult.SKIP_SUBTREE;
                }

                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(
                    Path file,
                    BasicFileAttributes attributes) throws IOException {

                if (!attributes.isRegularFile()
                        || attributes.isSymbolicLink()) {
                    return FileVisitResult.CONTINUE;
                }

                String fileName = file.getFileName().toString();
                int dotIndex = fileName.lastIndexOf('.');

                if (dotIndex <= 0 || dotIndex == fileName.length() - 1) {
                    return FileVisitResult.CONTINUE;
                }

                String extension = fileName.substring(dotIndex + 1)
                        .toLowerCase();

                String language = LANGUAGE_MAP.get(extension);

                if (language == null
                        || attributes.size() > MAX_FILE_SIZE_BYTES) {
                    return FileVisitResult.CONTINUE;
                }

                if (sourceFiles.size() >= MAX_SOURCE_FILES) {
                    throw new IOException(
                            "Repository exceeds the maximum limit of 10000 source files");
                }

                String relativePath = rootPath.relativize(file)
                        .toString()
                        .replace('\\', '/');

                List<String> lines = Files.readAllLines(
                        file,
                        StandardCharsets.UTF_8
                );

                SourceFile sourceFile = new SourceFile(
                        relativePath,
                        fileName,
                        extension,
                        language,
                        attributes.size()
                );

                SourceCodeMetricsService.LineMetrics metrics =
                        sourceCodeMetricsService.analyzeLines(lines, language);

                sourceFile.setTotalLines(metrics.getTotalLines());
                sourceFile.setCodeLines(metrics.getCodeLines());
                sourceFile.setCommentLines(metrics.getCommentLines());
                sourceFile.setBlankLines(metrics.getBlankLines());

                sourceFiles.add(sourceFile);

                return FileVisitResult.CONTINUE;
            }
        });

        return sourceFiles;
    }
}
