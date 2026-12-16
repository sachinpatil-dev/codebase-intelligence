package com.codebase.backend.analysis.service;

import com.codebase.backend.analysis.dto.graph.DependencyEdge;
import com.codebase.backend.analysis.dto.graph.DependencyGraphResponse;
import com.codebase.backend.analysis.dto.graph.DependencyNode;
import com.codebase.backend.analysis.model.SourceFile;
import com.codebase.backend.parser.ParserWorkerClient;
import com.codebase.backend.parser.dto.RepositoryParseResponse;
import com.codebase.backend.parser.dto.RepositoryParseResponse.DependencyAnalysis;
import com.codebase.backend.parser.dto.RepositoryParseResponse.DependencyImport;
import com.codebase.backend.repository.entity.Repository;
import com.codebase.backend.repository.entity.RepositoryStatus;
import com.codebase.backend.repository.repository.RepositoryRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DependencyGraphService {

    private final RepositoryRepository repositoryRepository;
    private final SourceFileDiscoveryService sourceFileDiscoveryService;
    private final ParserWorkerClient parserWorkerClient;

    public DependencyGraphService(
            RepositoryRepository repositoryRepository,
            SourceFileDiscoveryService sourceFileDiscoveryService,
            ParserWorkerClient parserWorkerClient) {

        this.repositoryRepository = repositoryRepository;
        this.sourceFileDiscoveryService = sourceFileDiscoveryService;
        this.parserWorkerClient = parserWorkerClient;
    }

    @Transactional(readOnly = true)
    public DependencyGraphResponse getDependencyGraph(String repositoryId)
            throws IOException {

        Repository repository = repositoryRepository.findById(repositoryId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Repository not found"));

        if (repository.getStatus() != RepositoryStatus.CLONED
                && repository.getStatus() != RepositoryStatus.ANALYZED) {
            throw new IllegalStateException(
                    "Repository must be cloned before dependency analysis");
        }

        if (repository.getLocalPath() == null
                || repository.getLocalPath().isBlank()) {
            throw new IllegalStateException(
                    "Repository local path is not available");
        }

        Path repositoryPath = Path.of(repository.getLocalPath())
                .toAbsolutePath()
                .normalize();

        if (!Files.isDirectory(repositoryPath)) {
            throw new IllegalStateException(
                    "Cloned repository directory does not exist");
        }

        List<SourceFile> sourceFiles =
                sourceFileDiscoveryService.discoverSourceFiles(repositoryPath);

        Map<String, DependencyNode> nodeMap = new LinkedHashMap<>();

        for (SourceFile sourceFile : sourceFiles) {

            String filePath = sourceFile.getFilePath();

            DependencyNode node = new DependencyNode(
                    filePath,
                    filePath,
                    sourceFile.getFileName(),
                    sourceFile.getLanguage(),
                    sourceFile.getSizeInBytes(),
                    Math.toIntExact(sourceFile.getTotalLines()),
                    Math.toIntExact(sourceFile.getCodeLines()),
                    Math.toIntExact(sourceFile.getCommentLines()),
                    Math.toIntExact(sourceFile.getBlankLines())
            );

            nodeMap.put(filePath, node);
        }

        RepositoryParseResponse parseResponse =
                parserWorkerClient.parseRepository(
                        repositoryPath.toString()
                );

        List<DependencyEdge> edges = new ArrayList<>();

        int totalImports = 0;
        int totalInternalDependencies = 0;
        int totalExternalDependencies = 0;
        int totalUnresolvedDependencies = 0;

        DependencyAnalysis dependencyAnalysis =
                parseResponse.getDependencyAnalysis();

        if (dependencyAnalysis != null) {

            totalImports = dependencyAnalysis.getTotalImports();
            totalInternalDependencies =
                    dependencyAnalysis.getInternalDependencies();
            totalExternalDependencies =
                    dependencyAnalysis.getExternalDependencies();
            totalUnresolvedDependencies =
                    dependencyAnalysis.getUnresolvedDependencies();

            List<DependencyImport> imports =
                    dependencyAnalysis.getImports();

            if (imports != null) {

                for (DependencyImport dependencyImport : imports) {

                    if (!"internal".equalsIgnoreCase(
                            dependencyImport.getDependencyType())) {
                        continue;
                    }

                    String source = normalizePath(
                            dependencyImport.getSourceFile()
                    );

                    if (source == null || !nodeMap.containsKey(source)) {
                        continue;
                    }

                    List<String> targets = new ArrayList<>();

                    if (dependencyImport.getTargetFile() != null
                            && !dependencyImport.getTargetFile().isBlank()) {

                        targets.add(dependencyImport.getTargetFile());

                    } else if (dependencyImport.getTargets() != null) {

                        targets.addAll(dependencyImport.getTargets());
                    }

                    for (String targetValue : targets) {

                        String target = normalizePath(targetValue);

                        if (target == null
                                || !nodeMap.containsKey(target)) {
                            continue;
                        }

                        String edgeId = source + "->" + target
                                + ":" + dependencyImport.getStartLine()
                                + ":" + dependencyImport.getImportPath();

                        DependencyEdge edge = new DependencyEdge(
                                edgeId,
                                source,
                                target,
                                dependencyImport.getImportPath(),
                                dependencyImport.getImportType(),
                                dependencyImport.getDependencyType(),
                                dependencyImport.getStartLine(),
                                dependencyImport.getEndLine()
                        );

                        edges.add(edge);
                    }
                }
            }
        }

        return new DependencyGraphResponse(
                repository.getId(),
                repository.getName(),
                nodeMap.size(),
                edges.size(),
                totalImports,
                totalInternalDependencies,
                totalExternalDependencies,
                totalUnresolvedDependencies,
                new ArrayList<>(nodeMap.values()),
                edges
        );
    }

    private String normalizePath(String filePath) {

        if (filePath == null || filePath.isBlank()) {
            return null;
        }

        String normalized = filePath.replace('\\', '/');

        while (normalized.startsWith("./")) {
            normalized = normalized.substring(2);
        }

        if (normalized.startsWith("/")
                || normalized.matches("^[A-Za-z]:.*")) {
            return null;
        }

        Path path = Path.of(normalized).normalize();

        if (path.isAbsolute() || path.startsWith("..")) {
            return null;
        }

        return path.toString().replace('\\', '/');
    }
}
