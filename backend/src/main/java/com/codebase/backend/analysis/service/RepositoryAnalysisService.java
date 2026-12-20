
package com.codebase.backend.analysis.service;

import com.codebase.backend.analysis.dto.RepositoryAnalysisResponse;
import com.codebase.backend.analysis.model.SourceFile;
import com.codebase.backend.parser.ParserWorkerClient;
import com.codebase.backend.parser.dto.RepositoryParseResponse;
import com.codebase.backend.repository.entity.Repository;
import com.codebase.backend.repository.entity.RepositoryStatus;
import com.codebase.backend.repository.repository.RepositoryRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
public class RepositoryAnalysisService {

    private final RepositoryRepository repositoryRepository;
    private final SourceFileDiscoveryService sourceFileDiscoveryService;
    private final ParserWorkerClient parserWorkerClient;

    public RepositoryAnalysisService(
            RepositoryRepository repositoryRepository,
            SourceFileDiscoveryService sourceFileDiscoveryService,
            ParserWorkerClient parserWorkerClient) {

        this.repositoryRepository = repositoryRepository;
        this.sourceFileDiscoveryService = sourceFileDiscoveryService;
        this.parserWorkerClient = parserWorkerClient;
    }

    @Transactional
    public RepositoryAnalysisResponse analyzeRepository(String repositoryId)
            throws IOException {

        Repository repository = repositoryRepository.findById(repositoryId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Repository not found"));

        if (repository.getStatus() != RepositoryStatus.CLONED
                && repository.getStatus() != RepositoryStatus.ANALYZED) {
            throw new IllegalStateException(
                    "Repository must be cloned before analysis");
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

        Map<String, Long> languageDistribution = sourceFiles.stream()
                .collect(Collectors.groupingBy(
                        SourceFile::getLanguage,
                        TreeMap::new,
                        Collectors.counting()
                ));

        long totalSourceCodeSizeBytes = sourceFiles.stream()
                .mapToLong(SourceFile::getSizeInBytes)
                .sum();

        Map<String, Long> languageSourceCodeSizeBytes = sourceFiles.stream()
                .collect(Collectors.groupingBy(
                        SourceFile::getLanguage,
                        TreeMap::new,
                        Collectors.summingLong(SourceFile::getSizeInBytes)
                ));

        Map<String, Long> extensionDistribution = sourceFiles.stream()
                .collect(Collectors.groupingBy(
                        SourceFile::getExtension,
                        TreeMap::new,
                        Collectors.counting()
                ));

        Map<String, Long> extensionSourceCodeSizeBytes = sourceFiles.stream()
                .collect(Collectors.groupingBy(
                        SourceFile::getExtension,
                        TreeMap::new,
                        Collectors.summingLong(SourceFile::getSizeInBytes)
                ));

        long totalLines = sourceFiles.stream()
                .mapToLong(SourceFile::getTotalLines)
                .sum();

        long totalCodeLines = sourceFiles.stream()
                .mapToLong(SourceFile::getCodeLines)
                .sum();

        long totalCommentLines = sourceFiles.stream()
                .mapToLong(SourceFile::getCommentLines)
                .sum();

        long totalBlankLines = sourceFiles.stream()
                .mapToLong(SourceFile::getBlankLines)
                .sum();

        double codeLinePercentage = totalLines == 0
                ? 0.0
                : (totalCodeLines * 100.0) / totalLines;

        double commentLinePercentage = totalLines == 0
                ? 0.0
                : (totalCommentLines * 100.0) / totalLines;

        double codeToCommentRatio = totalCommentLines == 0
                ? totalCodeLines
                : (double) totalCodeLines / totalCommentLines;

        double averageLinesPerFile = sourceFiles.isEmpty()
                ? 0.0
                : (double) totalLines / sourceFiles.size();

        List<SourceFile> largestFiles = sourceFiles.stream()
                .sorted((first, second) ->
                        Long.compare(
                                second.getTotalLines(),
                                first.getTotalLines()
                        ))
                .limit(5)
                .toList();

        RepositoryParseResponse parserAnalysis =
                parserWorkerClient.parseRepository(
                        repositoryPath.toString()
                );

        RepositoryAnalysisResponse response =
                new RepositoryAnalysisResponse(
                        repository.getId(),
                        repository.getName(),
                        sourceFiles.size(),
                        totalSourceCodeSizeBytes,
                        totalLines,
                        totalCodeLines,
                        totalCommentLines,
                        totalBlankLines,
                        codeLinePercentage,
                        commentLinePercentage,
                        codeToCommentRatio,
                        averageLinesPerFile,
                        largestFiles,
                        languageDistribution,
                        languageSourceCodeSizeBytes,
                        extensionDistribution,
                        extensionSourceCodeSizeBytes,
                        sourceFiles
                );

        response.setParserAnalysis(parserAnalysis);

        // Mark the repository as analyzed only after analysis succeeds.
        repository.setStatus(RepositoryStatus.ANALYZED);
        repositoryRepository.save(repository);

        return response;
    }
}
