
package com.codebase.backend.analysis.service;

import com.codebase.backend.analysis.model.SourceFile;
import com.codebase.backend.parser.ParserWorkerClient;
import com.codebase.backend.parser.dto.RepositoryParseResponse;
import com.codebase.backend.repository.entity.Repository;
import com.codebase.backend.repository.entity.RepositoryStatus;
import com.codebase.backend.repository.repository.RepositoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RepositoryAnalysisServiceTest {

    private RepositoryRepository repositoryRepository;
    private SourceFileDiscoveryService sourceFileDiscoveryService;
    private ParserWorkerClient parserWorkerClient;
    private RepositoryAnalysisService service;

    @TempDir
    Path tempDirectory;

    private static final String REPOSITORY_ID =
            "c7f2c9aa-675f-4f66-924b-5534e319e942";

    @BeforeEach
    void setUp() {
        repositoryRepository = mock(RepositoryRepository.class);
        sourceFileDiscoveryService = mock(SourceFileDiscoveryService.class);
        parserWorkerClient = mock(ParserWorkerClient.class);

        service = new RepositoryAnalysisService(
                repositoryRepository,
                sourceFileDiscoveryService,
                parserWorkerClient
        );
    }

    @Test
    void shouldThrowExceptionWhenRepositoryDoesNotExist() {
        when(repositoryRepository.findById(REPOSITORY_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> service.analyzeRepository(REPOSITORY_ID)
        );

        verifyNoInteractions(sourceFileDiscoveryService, parserWorkerClient);
    }

    @Test
    void shouldRejectRepositoryThatIsNotCloned() throws Exception {
        Repository repository = createRepository();
        repository.setStatus(RepositoryStatus.REGISTERED);

        when(repositoryRepository.findById(REPOSITORY_ID))
                .thenReturn(Optional.of(repository));

        assertThrows(
                IllegalStateException.class,
                () -> service.analyzeRepository(REPOSITORY_ID)
        );

        verifyNoInteractions(sourceFileDiscoveryService, parserWorkerClient);
    }

    @Test
    void shouldRejectRepositoryWithoutLocalPath() throws Exception {
        Repository repository = createRepository();
        repository.setStatus(RepositoryStatus.CLONED);
        repository.setLocalPath(null);

        when(repositoryRepository.findById(REPOSITORY_ID))
                .thenReturn(Optional.of(repository));

        assertThrows(
                IllegalStateException.class,
                () -> service.analyzeRepository(REPOSITORY_ID)
        );

        verifyNoInteractions(sourceFileDiscoveryService, parserWorkerClient);
    }

    @Test
    void shouldRejectNonExistentRepositoryDirectory() throws Exception {
        Repository repository = createRepository();
        repository.setStatus(RepositoryStatus.CLONED);
        repository.setLocalPath(
                tempDirectory.resolve("missing-repository").toString()
        );

        when(repositoryRepository.findById(REPOSITORY_ID))
                .thenReturn(Optional.of(repository));

        assertThrows(
                IllegalStateException.class,
                () -> service.analyzeRepository(REPOSITORY_ID)
        );

        verifyNoInteractions(sourceFileDiscoveryService, parserWorkerClient);
    }

    @Test
    void shouldAggregateRepositoryMetricsCorrectly() throws Exception {
        Repository repository = createRepository();
        repository.setStatus(RepositoryStatus.CLONED);
        repository.setLocalPath(tempDirectory.toString());

        List<SourceFile> files = List.of(
                createSourceFile("Main.java", "Java", "java", 100, 10, 6, 2, 2),
                createSourceFile("App.java", "Java", "java", 200, 20, 12, 4, 4),
                createSourceFile("app.py", "Python", "py", 50, 10, 5, 3, 2)
        );

        RepositoryParseResponse parserResponse =
                mock(RepositoryParseResponse.class);

        when(repositoryRepository.findById(REPOSITORY_ID))
                .thenReturn(Optional.of(repository));
        when(sourceFileDiscoveryService.discoverSourceFiles(
                tempDirectory.toAbsolutePath().normalize()
        )).thenReturn(files);
        when(parserWorkerClient.parseRepository(
                tempDirectory.toAbsolutePath().normalize().toString()
        )).thenReturn(parserResponse);

        var response = service.analyzeRepository(REPOSITORY_ID);

        assertEquals(3, response.getTotalSourceFiles());
        assertEquals(350, response.getTotalSourceCodeSizeBytes());

        assertEquals(40, response.getTotalLines());
        assertEquals(23, response.getTotalCodeLines());
        assertEquals(9, response.getTotalCommentLines());
        assertEquals(8, response.getTotalBlankLines());

        assertEquals(57.5, response.getCodeLinePercentage(), 0.01);
        assertEquals(22.5, response.getCommentLinePercentage(), 0.01);
        assertEquals(23.0 / 9.0, response.getCodeToCommentRatio(), 0.01);
        assertEquals(40.0 / 3.0, response.getAverageLinesPerFile(), 0.01);

        assertEquals(2, response.getLanguageDistribution().get("Java"));
        assertEquals(1, response.getLanguageDistribution().get("Python"));

        assertEquals(300L, response.getLanguageSourceCodeSizeBytes().get("Java"));
        assertEquals(50L, response.getLanguageSourceCodeSizeBytes().get("Python"));

        assertEquals(2, response.getExtensionDistribution().get("java"));
        assertEquals(1, response.getExtensionDistribution().get("py"));

        assertEquals(300L, response.getExtensionSourceCodeSizeBytes().get("java"));
        assertEquals(50L, response.getExtensionSourceCodeSizeBytes().get("py"));

        assertEquals(parserResponse, response.getParserAnalysis());

        verify(sourceFileDiscoveryService).discoverSourceFiles(
                tempDirectory.toAbsolutePath().normalize()
        );
        verify(parserWorkerClient).parseRepository(
                tempDirectory.toAbsolutePath().normalize().toString()
        );
    }

    @Test
    void shouldReturnLargestFiveFilesInDescendingOrder() throws Exception {
        Repository repository = createRepository();
        repository.setStatus(RepositoryStatus.CLONED);
        repository.setLocalPath(tempDirectory.toString());

        List<SourceFile> files = List.of(
                createSourceFile("A.java", "Java", "java", 100, 10, 8, 1, 1),
                createSourceFile("B.java", "Java", "java", 100, 50, 40, 5, 5),
                createSourceFile("C.java", "Java", "java", 100, 30, 25, 3, 2),
                createSourceFile("D.java", "Java", "java", 100, 20, 15, 3, 2),
                createSourceFile("E.java", "Java", "java", 100, 40, 30, 5, 5),
                createSourceFile("F.java", "Java", "java", 100, 5, 4, 0, 1)
        );

        when(repositoryRepository.findById(REPOSITORY_ID))
                .thenReturn(Optional.of(repository));
        when(sourceFileDiscoveryService.discoverSourceFiles(
                tempDirectory.toAbsolutePath().normalize()
        )).thenReturn(files);
        when(parserWorkerClient.parseRepository(anyString()))
                .thenReturn(mock(RepositoryParseResponse.class));

        var response = service.analyzeRepository(REPOSITORY_ID);

        List<SourceFile> largestFiles = response.getLargestFiles();

        assertEquals(5, largestFiles.size());
        assertEquals("B.java", largestFiles.get(0).getFileName());
        assertEquals("E.java", largestFiles.get(1).getFileName());
        assertEquals("C.java", largestFiles.get(2).getFileName());
        assertEquals("D.java", largestFiles.get(3).getFileName());
        assertEquals("A.java", largestFiles.get(4).getFileName());
    }

    @Test
    void shouldHandleEmptyRepositoryMetrics() throws Exception {
        Repository repository = createRepository();
        repository.setStatus(RepositoryStatus.CLONED);
        repository.setLocalPath(tempDirectory.toString());

        when(repositoryRepository.findById(REPOSITORY_ID))
                .thenReturn(Optional.of(repository));
        when(sourceFileDiscoveryService.discoverSourceFiles(
                tempDirectory.toAbsolutePath().normalize()
        )).thenReturn(new ArrayList<>());
        when(parserWorkerClient.parseRepository(anyString()))
                .thenReturn(mock(RepositoryParseResponse.class));

        var response = service.analyzeRepository(REPOSITORY_ID);

        assertEquals(0, response.getTotalSourceFiles());
        assertEquals(0, response.getTotalSourceCodeSizeBytes());
        assertEquals(0, response.getTotalLines());
        assertEquals(0, response.getTotalCodeLines());
        assertEquals(0, response.getTotalCommentLines());
        assertEquals(0, response.getTotalBlankLines());
        assertEquals(0.0, response.getCodeLinePercentage());
        assertEquals(0.0, response.getCommentLinePercentage());
        assertTrue(response.getLargestFiles().isEmpty());
        assertTrue(response.getLanguageDistribution().isEmpty());
        assertTrue(response.getExtensionDistribution().isEmpty());
    }

    private Repository createRepository() throws Exception {
        Repository repository = new Repository();
        setRepositoryId(repository, REPOSITORY_ID);
        repository.setName("Test Repository");
        repository.setRepositoryUrl(
                "https://github.com/example/test-repository"
        );
        repository.setDefaultBranch("main");
        return repository;
    }

    private void setRepositoryId(Repository repository, String id)
            throws Exception {
        Field field = Repository.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(repository, id);
    }

    private SourceFile createSourceFile(
            String fileName,
            String language,
            String extension,
            long size,
            long totalLines,
            long codeLines,
            long commentLines,
            long blankLines
    ) {
        SourceFile file = new SourceFile(
                "src/" + fileName,
                fileName,
                extension,
                language,
                size
        );

        file.setTotalLines(totalLines);
        file.setCodeLines(codeLines);
        file.setCommentLines(commentLines);
        file.setBlankLines(blankLines);

        return file;
    }
}
