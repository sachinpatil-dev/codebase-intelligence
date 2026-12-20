
package com.codebase.backend.analysis.service;

import com.codebase.backend.analysis.dto.graph.DependencyGraphResponse;
import com.codebase.backend.analysis.model.SourceFile;
import com.codebase.backend.parser.ParserWorkerClient;
import com.codebase.backend.parser.dto.RepositoryParseResponse;
import com.codebase.backend.parser.dto.RepositoryParseResponse.DependencyAnalysis;
import com.codebase.backend.parser.dto.RepositoryParseResponse.DependencyImport;
import com.codebase.backend.repository.entity.Repository;
import com.codebase.backend.repository.entity.RepositoryStatus;
import com.codebase.backend.repository.repository.RepositoryRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DependencyGraphServiceTest {

    @TempDir
    Path tempDirectory;

    private RepositoryRepository repositoryRepository;
    private SourceFileDiscoveryService sourceFileDiscoveryService;
    private ParserWorkerClient parserWorkerClient;

    private DependencyGraphService dependencyGraphService;

    @BeforeEach
    void setUp() {
        repositoryRepository = mock(RepositoryRepository.class);
        sourceFileDiscoveryService = mock(SourceFileDiscoveryService.class);
        parserWorkerClient = mock(ParserWorkerClient.class);

        dependencyGraphService = new DependencyGraphService(
                repositoryRepository,
                sourceFileDiscoveryService,
                parserWorkerClient
        );
    }

    @Test
    void shouldThrowExceptionWhenRepositoryDoesNotExist() {

        when(repositoryRepository.findById("repo-1"))
                .thenReturn(Optional.empty());

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> dependencyGraphService.getDependencyGraph("repo-1")
        );

        assertEquals("Repository not found", exception.getMessage());

        verifyNoInteractions(sourceFileDiscoveryService);
        verifyNoInteractions(parserWorkerClient);
    }

    @Test
    void shouldRejectRepositoryThatIsNotCloned() throws Exception {

        Repository repository = createRepository(
                RepositoryStatus.REGISTERED,
                tempDirectory.toString()
        );

        when(repositoryRepository.findById("repo-1"))
                .thenReturn(Optional.of(repository));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> dependencyGraphService.getDependencyGraph("repo-1")
        );

        assertEquals(
                "Repository must be cloned before dependency analysis",
                exception.getMessage()
        );

        verifyNoInteractions(sourceFileDiscoveryService);
        verifyNoInteractions(parserWorkerClient);
    }

    @Test
    void shouldRejectRepositoryWithoutLocalPath() throws Exception {

        Repository repository = createRepository(
                RepositoryStatus.CLONED,
                null
        );

        when(repositoryRepository.findById("repo-1"))
                .thenReturn(Optional.of(repository));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> dependencyGraphService.getDependencyGraph("repo-1")
        );

        assertEquals(
                "Repository local path is not available",
                exception.getMessage()
        );
    }

    @Test
    void shouldRejectNonExistentRepositoryDirectory() throws Exception {

        Path missingPath = tempDirectory.resolve("missing-repository");

        Repository repository = createRepository(
                RepositoryStatus.CLONED,
                missingPath.toString()
        );

        when(repositoryRepository.findById("repo-1"))
                .thenReturn(Optional.of(repository));

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> dependencyGraphService.getDependencyGraph("repo-1")
        );

        assertEquals(
                "Cloned repository directory does not exist",
                exception.getMessage()
        );

        verifyNoInteractions(sourceFileDiscoveryService);
        verifyNoInteractions(parserWorkerClient);
    }

    @Test
    void shouldBuildGraphNodesAndInternalDependencyEdges()
            throws Exception {

        Repository repository = createRepository(
                RepositoryStatus.CLONED,
                tempDirectory.toString()
        );

        when(repositoryRepository.findById("repo-1"))
                .thenReturn(Optional.of(repository));

        SourceFile sourceFileA = createSourceFile(
                "src/A.java", "A.java", "java", "Java", 100, 10, 7, 2, 1
        );

        SourceFile sourceFileB = createSourceFile(
                "src/B.java", "B.java", "java", "Java", 200, 20, 15, 3, 2
        );

        when(sourceFileDiscoveryService.discoverSourceFiles(tempDirectory))
                .thenReturn(List.of(sourceFileA, sourceFileB));

        DependencyImport internalImport = createImport(
                "src/A.java",
                "./src/B.java",
                null,
                "internal",
                "import",
                3,
                3
        );

        DependencyImport externalImport = createImport(
                "src/A.java",
                null,
                null,
                "external",
                "import",
                4,
                4
        );
        externalImport.setImportPath("java.util.List");

        DependencyImport unresolvedImport = createImport(
                "src/B.java",
                null,
                null,
                "unresolved",
                "import",
                5,
                5
        );
        unresolvedImport.setImportPath("missing.package");

        DependencyAnalysis dependencyAnalysis = createDependencyAnalysis(
                3, 1, 1, 1,
                List.of(internalImport, externalImport, unresolvedImport)
        );

        RepositoryParseResponse parseResponse = createParseResponse(
                dependencyAnalysis
        );

        when(parserWorkerClient.parseRepository(tempDirectory.toString()))
                .thenReturn(parseResponse);

        DependencyGraphResponse response =
                dependencyGraphService.getDependencyGraph("repo-1");

        assertNotNull(response);

        assertEquals("repo-1", response.getRepositoryId());
        assertEquals("Codebase Intelligence", response.getRepositoryName());

        assertEquals(2, response.getTotalNodes());
        assertEquals(1, response.getTotalEdges());

        assertEquals(3, response.getTotalImports());
        assertEquals(1, response.getTotalInternalDependencies());
        assertEquals(1, response.getTotalExternalDependencies());
        assertEquals(1, response.getTotalUnresolvedDependencies());

        assertEquals(2, response.getNodes().size());
        assertEquals(1, response.getEdges().size());

        assertEquals("src/A.java", response.getNodes().get(0).getFilePath());
        assertEquals("A.java", response.getNodes().get(0).getFileName());
        assertEquals("Java", response.getNodes().get(0).getLanguage());
        assertEquals(100, response.getNodes().get(0).getFileSizeBytes());
        assertEquals(10, response.getNodes().get(0).getTotalLines());

        assertEquals("src/A.java", response.getEdges().get(0).getSource());
        assertEquals("src/B.java", response.getEdges().get(0).getTarget());
        assertEquals("./src/B.java", response.getEdges().get(0).getImportPath());

        verify(sourceFileDiscoveryService).discoverSourceFiles(tempDirectory);
        verify(parserWorkerClient).parseRepository(tempDirectory.toString());
    }

    @Test
    void shouldSupportMultipleTargetsForInternalImport()
            throws Exception {

        Repository repository = createRepository(
                RepositoryStatus.CLONED,
                tempDirectory.toString()
        );

        when(repositoryRepository.findById("repo-1"))
                .thenReturn(Optional.of(repository));

        List<SourceFile> sourceFiles = List.of(
                createSourceFile("A.java", "A.java", "java", "Java", 50, 5, 4, 0, 1),
                createSourceFile("B.java", "B.java", "java", "Java", 60, 6, 5, 0, 1),
                createSourceFile("C.java", "C.java", "java", "Java", 70, 7, 6, 0, 1)
        );

        when(sourceFileDiscoveryService.discoverSourceFiles(tempDirectory))
                .thenReturn(sourceFiles);

        DependencyImport dependencyImport = createImport(
                "A.java",
                null,
                List.of("./B.java", "./C.java"),
                "internal",
                "import",
                2,
                2
        );

        DependencyAnalysis analysis = createDependencyAnalysis(
                1, 1, 0, 0, List.of(dependencyImport)
        );

        when(parserWorkerClient.parseRepository(tempDirectory.toString()))
                .thenReturn(createParseResponse(analysis));

        DependencyGraphResponse response =
                dependencyGraphService.getDependencyGraph("repo-1");

        assertEquals(3, response.getTotalNodes());
        assertEquals(2, response.getTotalEdges());

        assertEquals("B.java", response.getEdges().get(0).getTarget());
        assertEquals("C.java", response.getEdges().get(1).getTarget());
    }

    @Test
    void shouldIgnoreImportsWithUnknownSourceOrTargetFiles()
            throws Exception {

        Repository repository = createRepository(
                RepositoryStatus.CLONED,
                tempDirectory.toString()
        );

        when(repositoryRepository.findById("repo-1"))
                .thenReturn(Optional.of(repository));

        when(sourceFileDiscoveryService.discoverSourceFiles(tempDirectory))
                .thenReturn(List.of(
                        createSourceFile(
                                "A.java", "A.java", "java", "Java",
                                50, 5, 4, 0, 1
                        )
                ));

        DependencyImport unknownSource = createImport(
                "Unknown.java", "B.java", null,
                "internal", "import", 1, 1
        );

        DependencyImport unknownTarget = createImport(
                "A.java", "Unknown.java", null,
                "internal", "import", 2, 2
        );

        DependencyAnalysis analysis = createDependencyAnalysis(
                2, 2, 0, 0,
                List.of(unknownSource, unknownTarget)
        );

        when(parserWorkerClient.parseRepository(tempDirectory.toString()))
                .thenReturn(createParseResponse(analysis));

        DependencyGraphResponse response =
                dependencyGraphService.getDependencyGraph("repo-1");

        assertEquals(1, response.getTotalNodes());
        assertEquals(0, response.getTotalEdges());

        // Import counters come from the parser response.
        assertEquals(2, response.getTotalImports());
        assertEquals(2, response.getTotalInternalDependencies());
    }

    @Test
    void shouldHandleNullDependencyAnalysis() throws Exception {

        Repository repository = createRepository(
                RepositoryStatus.CLONED,
                tempDirectory.toString()
        );

        when(repositoryRepository.findById("repo-1"))
                .thenReturn(Optional.of(repository));

        when(sourceFileDiscoveryService.discoverSourceFiles(tempDirectory))
                .thenReturn(List.of(
                        createSourceFile(
                                "A.java", "A.java", "java", "Java",
                                50, 5, 4, 0, 1
                        )
                ));

        RepositoryParseResponse parseResponse = createParseResponse(null);

        when(parserWorkerClient.parseRepository(tempDirectory.toString()))
                .thenReturn(parseResponse);

        DependencyGraphResponse response =
                dependencyGraphService.getDependencyGraph("repo-1");

        assertEquals(1, response.getTotalNodes());
        assertEquals(0, response.getTotalEdges());
        assertEquals(0, response.getTotalImports());
        assertEquals(0, response.getTotalInternalDependencies());
        assertEquals(0, response.getTotalExternalDependencies());
        assertEquals(0, response.getTotalUnresolvedDependencies());
    }

    @Test
    void shouldHandleEmptySourceFilesAndImports() throws Exception {

        Repository repository = createRepository(
                RepositoryStatus.ANALYZED,
                tempDirectory.toString()
        );

        when(repositoryRepository.findById("repo-1"))
                .thenReturn(Optional.of(repository));

        when(sourceFileDiscoveryService.discoverSourceFiles(tempDirectory))
                .thenReturn(new ArrayList<>());

        DependencyAnalysis analysis = createDependencyAnalysis(
                0, 0, 0, 0, new ArrayList<>()
        );

        when(parserWorkerClient.parseRepository(tempDirectory.toString()))
                .thenReturn(createParseResponse(analysis));

        DependencyGraphResponse response =
                dependencyGraphService.getDependencyGraph("repo-1");

        assertNotNull(response);
        assertEquals(0, response.getTotalNodes());
        assertEquals(0, response.getTotalEdges());
        assertTrue(response.getNodes().isEmpty());
        assertTrue(response.getEdges().isEmpty());
    }

    private Repository createRepository(
            RepositoryStatus status,
            String localPath) throws Exception {

        Repository repository = new Repository();

        setRepositoryId(repository, "repo-1");

        repository.setName("Codebase Intelligence");
        repository.setStatus(status);
        repository.setLocalPath(localPath);

        return repository;
    }

    private void setRepositoryId(
            Repository repository,
            String id) throws Exception {

        Field field = Repository.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(repository, id);
    }

    private SourceFile createSourceFile(
            String filePath,
            String fileName,
            String extension,
            String language,
            long size,
            long totalLines,
            long codeLines,
            long commentLines,
            long blankLines) {

        SourceFile sourceFile = new SourceFile(
                filePath,
                fileName,
                extension,
                language,
                size
        );

        sourceFile.setTotalLines(totalLines);
        sourceFile.setCodeLines(codeLines);
        sourceFile.setCommentLines(commentLines);
        sourceFile.setBlankLines(blankLines);

        return sourceFile;
    }

    private DependencyImport createImport(
            String sourceFile,
            String targetFile,
            List<String> targets,
            String dependencyType,
            String importType,
            int startLine,
            int endLine) {

        DependencyImport dependencyImport = new DependencyImport();

        dependencyImport.setSourceFile(sourceFile);
        dependencyImport.setTargetFile(targetFile);
        dependencyImport.setTargets(targets);
        dependencyImport.setDependencyType(dependencyType);
        dependencyImport.setImportType(importType);
        dependencyImport.setImportPath(targetFile);
        dependencyImport.setStartLine(startLine);
        dependencyImport.setEndLine(endLine);

        return dependencyImport;
    }

    private DependencyAnalysis createDependencyAnalysis(
            int totalImports,
            int internalDependencies,
            int externalDependencies,
            int unresolvedDependencies,
            List<DependencyImport> imports) {

        DependencyAnalysis analysis = new DependencyAnalysis();

        analysis.setTotalImports(totalImports);
        analysis.setInternalDependencies(internalDependencies);
        analysis.setExternalDependencies(externalDependencies);
        analysis.setUnresolvedDependencies(unresolvedDependencies);
        analysis.setImports(imports);

        return analysis;
    }

    private RepositoryParseResponse createParseResponse(
            DependencyAnalysis dependencyAnalysis) {

        RepositoryParseResponse response = new RepositoryParseResponse();
        response.setDependencyAnalysis(dependencyAnalysis);

        return response;
    }
}
