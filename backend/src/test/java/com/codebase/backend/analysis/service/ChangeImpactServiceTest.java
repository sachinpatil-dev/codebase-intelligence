
package com.codebase.backend.analysis.service;

import com.codebase.backend.analysis.dto.graph.DependencyEdge;
import com.codebase.backend.analysis.dto.graph.DependencyGraphResponse;
import com.codebase.backend.analysis.dto.graph.DependencyNode;
import com.codebase.backend.analysis.dto.impact.ChangeImpactResponse;
import com.codebase.backend.analysis.dto.impact.ImpactFile;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChangeImpactServiceTest {

    private DependencyGraphService dependencyGraphService;
    private ChangeImpactService changeImpactService;

    @BeforeEach
    void setUp() {
        dependencyGraphService = mock(DependencyGraphService.class);
        changeImpactService =
                new ChangeImpactService(dependencyGraphService);
    }

    @Test
    void shouldRejectNullChangedFilePath() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> changeImpactService.analyzeChange("repo-1", null)
        );

        assertEquals(
                "Changed file path must not be empty",
                exception.getMessage()
        );

        verifyNoInteractions(dependencyGraphService);
    }

    @Test
    void shouldRejectBlankChangedFilePath() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> changeImpactService.analyzeChange("repo-1", "   ")
        );

        assertEquals(
                "Changed file path must not be empty",
                exception.getMessage()
        );

        verifyNoInteractions(dependencyGraphService);
    }

    @Test
    void shouldRejectFileThatDoesNotExistInGraph() throws IOException {

        DependencyGraphResponse graph = createGraph(
                List.of(node("A.java")),
                List.of()
        );

        when(dependencyGraphService.getDependencyGraph("repo-1"))
                .thenReturn(graph);

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> changeImpactService.analyzeChange(
                        "repo-1", "Missing.java"
                )
        );

        assertTrue(exception.getMessage().contains(
                "Changed file does not exist in the repository"
        ));
    }

    @Test
    void shouldIdentifyDirectAndTransitiveDependencies()
            throws IOException {

        DependencyGraphResponse graph = createGraph(
                List.of(
                        node("A.java"),
                        node("B.java"),
                        node("C.java"),
                        node("D.java")
                ),
                List.of(
                        edge("B.java", "C.java"),
                        edge("A.java", "B.java"),
                        edge("D.java", "C.java")
                )
        );

        when(dependencyGraphService.getDependencyGraph("repo-1"))
                .thenReturn(graph);

        ChangeImpactResponse response =
                changeImpactService.analyzeChange("repo-1", "C.java");

        assertEquals(3, response.getTotalAffectedFiles());
        assertEquals(2, response.getTotalDirectDependencies());
        assertEquals(1, response.getTotalTransitiveDependencies());
        assertEquals(2, response.getMaximumImpactDepth());

        assertEquals("repo-1", response.getRepositoryId());
        assertEquals("Codebase Intelligence", response.getRepositoryName());
        assertEquals("C.java", response.getChangedFilePath());
        assertEquals("C.java", response.getChangedFileName());

        ImpactFile first = response.getAffectedFiles().get(0);
        assertEquals("B.java", first.getFilePath());
        assertEquals(1, first.getImpactDepth());
        assertEquals("DIRECT", first.getImpactType());

        ImpactFile second = response.getAffectedFiles().get(1);
        assertEquals("D.java", second.getFilePath());
        assertEquals(1, second.getImpactDepth());
        assertEquals("DIRECT", second.getImpactType());

        ImpactFile third = response.getAffectedFiles().get(2);
        assertEquals("A.java", third.getFilePath());
        assertEquals(2, third.getImpactDepth());
        assertEquals("TRANSITIVE", third.getImpactType());
    }

    @Test
    void shouldHandleCircularDependenciesWithoutInfiniteLoop()
            throws IOException {

        DependencyGraphResponse graph = createGraph(
                List.of(
                        node("A.java"),
                        node("B.java"),
                        node("C.java")
                ),
                List.of(
                        edge("A.java", "B.java"),
                        edge("B.java", "C.java"),
                        edge("C.java", "A.java")
                )
        );

        when(dependencyGraphService.getDependencyGraph("repo-1"))
                .thenReturn(graph);

        ChangeImpactResponse response =
                changeImpactService.analyzeChange("repo-1", "A.java");

        assertEquals(2, response.getTotalAffectedFiles());
        assertEquals(1, response.getTotalDirectDependencies());
        assertEquals(1, response.getTotalTransitiveDependencies());
        assertEquals(2, response.getMaximumImpactDepth());

        assertFalse(
                response.getAffectedFiles().stream()
                        .anyMatch(file ->
                                file.getFilePath().equals("A.java"))
        );
    }

    @Test
    void shouldNotReturnDuplicateAffectedFiles() throws IOException {

        DependencyGraphResponse graph = createGraph(
                List.of(
                        node("A.java"),
                        node("B.java"),
                        node("C.java")
                ),
                List.of(
                        edge("A.java", "C.java"),
                        edge("B.java", "C.java"),
                        edge("A.java", "B.java")
                )
        );

        when(dependencyGraphService.getDependencyGraph("repo-1"))
                .thenReturn(graph);

        ChangeImpactResponse response =
                changeImpactService.analyzeChange("repo-1", "C.java");

        assertEquals(2, response.getTotalAffectedFiles());

        long uniquePaths = response.getAffectedFiles()
                .stream()
                .map(ImpactFile::getFilePath)
                .distinct()
                .count();

        assertEquals(2, uniquePaths);
    }

    @Test
    void shouldNormalizeWindowsStyleChangedFilePath()
            throws IOException {

        DependencyGraphResponse graph = createGraph(
                List.of(
                        node("src/A.java"),
                        node("src/B.java")
                ),
                List.of(
                        edge("src/A.java", "src/B.java")
                )
        );

        when(dependencyGraphService.getDependencyGraph("repo-1"))
                .thenReturn(graph);

        ChangeImpactResponse response =
                changeImpactService.analyzeChange(
                        "repo-1", ".\\src\\B.java"
                );

        assertEquals("src/B.java", response.getChangedFilePath());
        assertEquals(1, response.getTotalAffectedFiles());
        assertEquals("src/A.java",
                response.getAffectedFiles().get(0).getFilePath());
    }

    @Test
    void shouldSortAffectedFilesByDepthAndFilePath()
            throws IOException {

        DependencyGraphResponse graph = createGraph(
                List.of(
                        node("A.java"),
                        node("B.java"),
                        node("C.java"),
                        node("D.java"),
                        node("E.java")
                ),
                List.of(
                        edge("D.java", "E.java"),
                        edge("C.java", "E.java"),
                        edge("B.java", "E.java"),
                        edge("A.java", "B.java")
                )
        );

        when(dependencyGraphService.getDependencyGraph("repo-1"))
                .thenReturn(graph);

        ChangeImpactResponse response =
                changeImpactService.analyzeChange("repo-1", "E.java");

        assertEquals(4, response.getTotalAffectedFiles());

        List<ImpactFile> affected = response.getAffectedFiles();

        assertEquals("B.java", affected.get(0).getFilePath());
        assertEquals("C.java", affected.get(1).getFilePath());
        assertEquals("D.java", affected.get(2).getFilePath());
        assertEquals("A.java", affected.get(3).getFilePath());

        assertEquals(1, affected.get(0).getImpactDepth());
        assertEquals(1, affected.get(1).getImpactDepth());
        assertEquals(1, affected.get(2).getImpactDepth());
        assertEquals(2, affected.get(3).getImpactDepth());
    }

    @Test
    void shouldReturnEmptyImpactWhenNoDependenciesExist()
            throws IOException {

        DependencyGraphResponse graph = createGraph(
                List.of(node("A.java")),
                List.of()
        );

        when(dependencyGraphService.getDependencyGraph("repo-1"))
                .thenReturn(graph);

        ChangeImpactResponse response =
                changeImpactService.analyzeChange("repo-1", "A.java");

        assertEquals(0, response.getTotalAffectedFiles());
        assertEquals(0, response.getTotalDirectDependencies());
        assertEquals(0, response.getTotalTransitiveDependencies());
        assertEquals(0, response.getMaximumImpactDepth());
        assertTrue(response.getAffectedFiles().isEmpty());
    }

    @Test
    void shouldRejectAbsoluteChangedFilePath() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> changeImpactService.analyzeChange(
                        "repo-1", "C:\\Users\\test\\A.java"
                )
        );

        assertEquals(
                "Absolute file paths are not allowed",
                exception.getMessage()
        );

        verifyNoInteractions(dependencyGraphService);
    }

    @Test
    void shouldRejectPathTraversal() {

        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> changeImpactService.analyzeChange(
                        "repo-1", "../outside/A.java"
                )
        );

        assertEquals(
                "File path traversal is not allowed",
                exception.getMessage()
        );

        verifyNoInteractions(dependencyGraphService);
    }

    private DependencyNode node(String path) {

        String fileName = path.substring(path.lastIndexOf('/') + 1);

        return new DependencyNode(
                path,
                path,
                fileName,
                "Java",
                100,
                10,
                7,
                2,
                1
        );
    }

    private DependencyEdge edge(String source, String target) {

        return new DependencyEdge(
                source + "->" + target,
                source,
                target,
                target,
                "import",
                "internal",
                1,
                1
        );
    }

    private DependencyGraphResponse createGraph(
            List<DependencyNode> nodes,
            List<DependencyEdge> edges) {

        return new DependencyGraphResponse(
                "repo-1",
                "Codebase Intelligence",
                nodes.size(),
                edges.size(),
                edges.size(),
                edges.size(),
                0,
                0,
                nodes,
                edges
        );
    }
}
