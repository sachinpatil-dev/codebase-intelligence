package com.codebase.backend.git.service;

import com.codebase.backend.analysis.dto.graph.DependencyEdge;
import com.codebase.backend.analysis.dto.graph.DependencyGraphResponse;
import com.codebase.backend.analysis.dto.graph.DependencyNode;
import com.codebase.backend.analysis.dto.impact.ImpactFile;
import com.codebase.backend.analysis.service.DependencyGraphService;
import com.codebase.backend.git.dto.GitComparisonResponse;
import com.codebase.backend.git.dto.GitFileChange;
import com.codebase.backend.git.dto.GitImpactResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GitImpactServiceTest {

    private static final String REPOSITORY_ID = "repo-1";
    private static final String BASE = "base-commit";
    private static final String HEAD = "head-commit";

    private static final String CORE =
            "src/main/java/com/example/CoreService.java";

    private static final String DEPENDENT =
            "src/main/java/com/example/DependentService.java";

    private static final String TEST =
            "src/test/java/com/example/CoreServiceTest.java";

    @Mock
    private GitChangeService gitChangeService;

    @Mock
    private DependencyGraphService dependencyGraphService;

    private GitImpactService gitImpactService;

    @BeforeEach
    void setUp() {
        gitImpactService = new GitImpactService(
                gitChangeService,
                dependencyGraphService
        );
    }

    @Test
    void shouldIdentifyDirectlyAffectedTestFiles() throws IOException {

        GitImpactResponse response = analyze(
                List.of(
                        change("MODIFY", CORE, CORE)
                ),
                graph(
                        List.of(
                                node(CORE),
                                node(TEST)
                        ),
                        List.of(
                                edge(TEST, CORE)
                        )
                )
        );

        assertEquals(1, response.totalChangedFiles());
        assertEquals(1, response.totalAnalyzedChangedFiles());
        assertEquals(1, response.totalAffectedFiles());
        assertEquals(1, response.totalAffectedTestFiles());
        assertEquals(1, response.totalDirectDependencies());
        assertEquals(0, response.totalTransitiveDependencies());

        ImpactFile affectedTest = response.affectedTestFiles().get(0);

        assertEquals(TEST, affectedTest.getFilePath());
        assertTrue(affectedTest.isTestFile());
        assertEquals(1, affectedTest.getImpactDepth());
        assertEquals("DIRECT", affectedTest.getImpactType());

        assertTrue(
                response.recommendedActions().stream()
                        .anyMatch(action -> action.contains("Run all 1"))
        );
    }

    @Test
    void shouldIdentifyTransitivelyAffectedTestFiles() throws IOException {

        GitImpactResponse response = analyze(
                List.of(
                        change("MODIFY", CORE, CORE)
                ),
                graph(
                        List.of(
                                node(CORE),
                                node(DEPENDENT),
                                node(TEST)
                        ),
                        List.of(
                                edge(DEPENDENT, CORE),
                                edge(TEST, DEPENDENT)
                        )
                )
        );

        assertEquals(2, response.totalAffectedFiles());
        assertEquals(1, response.totalAffectedTestFiles());
        assertEquals(1, response.totalDirectDependencies());
        assertEquals(1, response.totalTransitiveDependencies());
        assertEquals(2, response.maximumImpactDepth());

        ImpactFile affectedTest = response.affectedTestFiles().get(0);

        assertEquals(TEST, affectedTest.getFilePath());
        assertEquals(2, affectedTest.getImpactDepth());
        assertEquals("TRANSITIVE", affectedTest.getImpactType());

        assertTrue(
                response.recommendedActions().stream()
                        .anyMatch(action -> action.contains("integration"))
        );
    }

    @Test
    void shouldAvoidDuplicateAffectedFilesAndKeepShortestImpactDepth()
            throws IOException {

        GitImpactResponse response = analyze(
                List.of(
                        change("MODIFY", CORE, CORE),
                        change("MODIFY", DEPENDENT, DEPENDENT)
                ),
                graph(
                        List.of(
                                node(CORE),
                                node(DEPENDENT),
                                node(TEST)
                        ),
                        List.of(
                                edge(DEPENDENT, CORE),
                                edge(TEST, DEPENDENT),
                                edge(TEST, CORE)
                        )
                )
        );

        long testOccurrences = response.affectedFiles().stream()
                .filter(file -> TEST.equals(file.getFilePath()))
                .count();

        assertEquals(1, testOccurrences);
        assertEquals(1, response.totalAffectedTestFiles());

        ImpactFile affectedTest = response.affectedTestFiles().get(0);

        assertEquals(1, affectedTest.getImpactDepth());
        assertEquals("DIRECT", affectedTest.getImpactType());
    }

    @Test
    void shouldUseOldPathForDeletedSourceFiles() throws IOException {

        GitImpactResponse response = analyze(
                List.of(
                        change("DELETE", CORE, null)
                ),
                graph(
                        List.of(
                                node(CORE),
                                node(TEST)
                        ),
                        List.of(
                                edge(TEST, CORE)
                        )
                )
        );

        assertEquals(1, response.totalAnalyzedChangedFiles());
        assertEquals(1, response.totalAffectedFiles());
        assertEquals(1, response.totalAffectedTestFiles());
    }

    @Test
    void shouldIgnoreNonSourceFiles() throws IOException {

        GitImpactResponse response = analyze(
                List.of(
                        change(
                                "MODIFY",
                                "pom.xml",
                                "pom.xml"
                        )
                ),
                graph(
                        List.of(node(CORE)),
                        List.of()
                )
        );

        assertEquals(1, response.totalChangedFiles());
        assertEquals(0, response.totalAnalyzedChangedFiles());
        assertEquals(0, response.totalUnanalyzedChangedFiles());
        assertEquals(1, response.totalIgnoredChangedFiles());
        assertEquals(0, response.totalAffectedFiles());
        assertEquals(0, response.riskScore());
        assertEquals("LOW", response.riskLevel());

        assertTrue(
                response.recommendedActions().stream()
                        .anyMatch(action -> action.contains("non-source"))
        );
    }

    @Test
    void shouldReportUnmatchedSourceFiles() throws IOException {

        GitImpactResponse response = analyze(
                List.of(
                        change(
                                "MODIFY",
                                "src/main/java/com/example/Missing.java",
                                "src/main/java/com/example/Missing.java"
                        )
                ),
                graph(
                        List.of(node(CORE)),
                        List.of()
                )
        );

        assertEquals(1, response.totalChangedFiles());
        assertEquals(0, response.totalAnalyzedChangedFiles());
        assertEquals(1, response.totalUnanalyzedChangedFiles());
        assertEquals(0, response.totalAffectedFiles());

        assertTrue(
                response.recommendedActions().stream()
                        .anyMatch(action -> action.contains("Re-analyze"))
        );
    }

    @Test
    void shouldReturnZeroRiskWhenNoChangedSourceFilesAreAnalyzed()
            throws IOException {

        GitImpactResponse response = analyze(
                List.of(
                        change("MODIFY", "README.md", "README.md")
                ),
                graph(
                        List.of(node(CORE)),
                        List.of()
                )
        );

        assertEquals(0, response.totalAnalyzedChangedFiles());
        assertEquals(0, response.totalAffectedFiles());
        assertEquals(0, response.totalAffectedTestFiles());
        assertEquals(0, response.riskScore());
        assertEquals("LOW", response.riskLevel());
    }

    @Test
    void shouldNormalizeWindowsStyleDependencyPaths() throws IOException {

        String windowsCore =
                "src\\main\\java\\com\\example\\CoreService.java";

        String windowsTest =
                "src\\test\\java\\com\\example\\CoreServiceTest.java";

        GitImpactResponse response = analyze(
                List.of(
                        change("MODIFY", CORE, CORE)
                ),
                graph(
                        List.of(
                                node(windowsCore),
                                node(windowsTest)
                        ),
                        List.of(
                                edge(windowsTest, windowsCore)
                        )
                )
        );

        assertEquals(1, response.totalAffectedTestFiles());
        assertEquals(
                windowsTest,
                response.affectedTestFiles().get(0).getFilePath()
        );
        assertTrue(response.affectedTestFiles().get(0).isTestFile());
    }

    @Test
    void shouldReportPerProductionFileTestImpactAndSharedTests()
            throws IOException {

        String firstProduction =
                "src/main/java/com/example/FirstService.java";

        String secondProduction =
                "src/main/java/com/example/SecondService.java";

        String uncoveredProduction =
                "src/main/java/com/example/UncoveredService.java";

        String firstTest =
                "src/test/java/com/example/FirstServiceTest.java";

        String sharedTest =
                "src/test/java/com/example/SharedServiceTest.java";

        GitImpactResponse response = analyze(
                List.of(
                        change("MODIFY", firstProduction, firstProduction),
                        change("MODIFY", secondProduction, secondProduction),
                        change("MODIFY", uncoveredProduction, uncoveredProduction)
                ),
                graph(
                        List.of(
                                node(firstProduction),
                                node(secondProduction),
                                node(uncoveredProduction),
                                node(firstTest),
                                node(sharedTest)
                        ),
                        List.of(
                                edge(firstTest, firstProduction),
                                edge(sharedTest, firstProduction),
                                edge(sharedTest, secondProduction)
                        )
                )
        );

        assertEquals(3, response.totalChangedProductionFiles());
        assertEquals(2, response.totalProductionFilesWithTests());
        assertEquals(1, response.totalProductionFilesWithoutTests());
        assertEquals(3, response.testCoverageImpacts().size());

        var firstImpact = response.testCoverageImpacts().stream()
                .filter(item -> item.productionFilePath().equals(firstProduction))
                .findFirst()
                .orElseThrow();

        var secondImpact = response.testCoverageImpacts().stream()
                .filter(item -> item.productionFilePath().equals(secondProduction))
                .findFirst()
                .orElseThrow();

        var uncoveredImpact = response.testCoverageImpacts().stream()
                .filter(item -> item.productionFilePath().equals(uncoveredProduction))
                .findFirst()
                .orElseThrow();

        assertTrue(firstImpact.hasAffectedTests());
        assertEquals(2, firstImpact.affectedTestFiles().size());

        assertTrue(secondImpact.hasAffectedTests());
        assertEquals(1, secondImpact.affectedTestFiles().size());
        assertEquals(
                sharedTest,
                secondImpact.affectedTestFiles().get(0).getFilePath()
        );

        assertFalse(uncoveredImpact.hasAffectedTests());
        assertTrue(uncoveredImpact.affectedTestFiles().isEmpty());

        assertTrue(
                firstImpact.affectedTestFiles().stream()
                        .anyMatch(file -> file.getFilePath().equals(sharedTest))
        );

        assertTrue(
                secondImpact.affectedTestFiles().stream()
                        .anyMatch(file -> file.getFilePath().equals(sharedTest))
        );

        assertEquals(2, response.totalAffectedTestFiles());
    }

    @Test
    void shouldRecognizeAdditionalTestFileNamingConventions()
            throws IOException {

        List<String> testPaths = List.of(
                "src/main/python/test_parser.py",
                "src/main/python/parser_test.py",
                "src/main/go/parser_test.go",
                "src/main/typescript/user_test.ts",
                "src/main/typescript/view_test.tsx",
                "src/main/rust/parser_test.rs",
                "src/main/ruby/account_spec.rb",
                "src/main/csharp/AccountTests.cs",
                "src/main/php/UserTest.php",
                "src/main/cpp/test_parser.cpp",
                "src/main/cpp/parser_test.cc",
                "src/main/cpp/parser_test.cxx",
                "src/main/javascript/service.test.js",
                "src/main/typescript/service.spec.ts"
        );

        List<DependencyNode> nodes = new java.util.ArrayList<>();
        List<DependencyEdge> edges = new java.util.ArrayList<>();

        nodes.add(node(CORE));

        for (String testPath : testPaths) {
            nodes.add(node(testPath));
            edges.add(edge(testPath, CORE));
        }

        GitImpactResponse response = analyze(
                List.of(change("MODIFY", CORE, CORE)),
                graph(nodes, edges)
        );

        assertEquals(
                testPaths.size(),
                response.totalAffectedTestFiles()
        );

        for (String testPath : testPaths) {
            assertTrue(
                    response.affectedTestFiles().stream()
                            .anyMatch(file ->
                                    file.getFilePath().equals(testPath)
                                            && file.isTestFile()),
                    "Expected test file to be detected: " + testPath
            );
        }
    }
    private GitImpactResponse analyze(
            List<GitFileChange> changes,
            DependencyGraphResponse dependencyGraph) throws IOException {

        GitComparisonResponse comparison = new GitComparisonResponse(
                REPOSITORY_ID,
                "Test Repository",
                BASE,
                HEAD,
                changes.size(),
                0,
                changes.size(),
                0,
                0,
                0,
                0,
                changes
        );

        when(gitChangeService.compareCommits(
                REPOSITORY_ID, BASE, HEAD
        )).thenReturn(comparison);

        when(dependencyGraphService.getDependencyGraph(REPOSITORY_ID))
                .thenReturn(dependencyGraph);

        return gitImpactService.analyzeGitImpact(
                REPOSITORY_ID,
                BASE,
                HEAD
        );
    }

    private DependencyGraphResponse graph(
            List<DependencyNode> nodes,
            List<DependencyEdge> edges) {

        return new DependencyGraphResponse(
                REPOSITORY_ID,
                "Test Repository",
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

    private DependencyNode node(String path) {

        String normalized = path.replace('\\', '/');

        String fileName = normalized.substring(
                normalized.lastIndexOf('/') + 1
        );

        return new DependencyNode(
                normalized,
                path,
                fileName,
                "Java",
                100,
                10,
                8,
                0,
                2
        );
    }

    private DependencyEdge edge(String source, String target) {

        return new DependencyEdge(
                source + "->" + target,
                source,
                target,
                target,
                "IMPORT",
                "internal",
                1,
                1
        );
    }

    private GitFileChange change(
            String type,
            String oldPath,
            String newPath) {

        return new GitFileChange(
                type,
                oldPath,
                newPath,
                1,
                0
        );
    }
}