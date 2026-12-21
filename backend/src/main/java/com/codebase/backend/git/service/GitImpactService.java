package com.codebase.backend.git.service;

import com.codebase.backend.analysis.dto.graph.DependencyEdge;
import com.codebase.backend.analysis.dto.graph.DependencyGraphResponse;
import com.codebase.backend.analysis.dto.graph.DependencyNode;
import com.codebase.backend.analysis.dto.impact.ImpactFile;
import com.codebase.backend.analysis.service.DependencyGraphService;
import com.codebase.backend.git.dto.GitComparisonResponse;
import com.codebase.backend.git.dto.GitFileChange;
import com.codebase.backend.git.dto.GitImpactResponse;
import com.codebase.backend.git.dto.TestCoverageImpact;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class GitImpactService {

    private static final Set<String> SOURCE_EXTENSIONS = Set.of(
            "java", "py",
            "cpp", "cc", "cxx", "hpp", "h", "c",
            "js", "jsx", "mjs", "cjs",
            "ts", "tsx",
            "cs", "go", "rs", "php", "rb"
    );

    private final GitChangeService gitChangeService;
    private final DependencyGraphService dependencyGraphService;

    public GitImpactService(
            GitChangeService gitChangeService,
            DependencyGraphService dependencyGraphService) {

        this.gitChangeService = gitChangeService;
        this.dependencyGraphService = dependencyGraphService;
    }

    public GitImpactResponse analyzeGitImpact(
            String repositoryId,
            String base,
            String head) throws IOException {

        GitComparisonResponse comparison =
                gitChangeService.compareCommits(repositoryId, base, head);

        // Build the current dependency graph only once.
        DependencyGraphResponse graph =
                dependencyGraphService.getDependencyGraph(repositoryId);

        Map<String, DependencyNode> nodeMap = new HashMap<>();

        for (DependencyNode node : graph.getNodes()) {
            String path = normalizePath(node.getFilePath());

            if (!path.isBlank()) {
                nodeMap.put(path, node);
            }
        }

        // Build reverse dependency relationships.
        Map<String, List<String>> reverseGraph = new HashMap<>();

        for (DependencyEdge edge : graph.getEdges()) {
            String source = normalizePath(edge.getSource());
            String target = normalizePath(edge.getTarget());

            if (source.isBlank() || target.isBlank()) {
                continue;
            }

            reverseGraph
                    .computeIfAbsent(target, key -> new ArrayList<>())
                    .add(source);
        }

        Map<String, ImpactFile> affectedFileMap =
                new LinkedHashMap<>();

        Map<String, DependencyNode> changedProductionNodes =
                new LinkedHashMap<>();

        Map<String, Map<String, ImpactFile>> testCoverageMap =
                new LinkedHashMap<>();

        int analyzedChangedFiles = 0;
        int unanalyzedChangedFiles = 0;
        int ignoredChangedFiles = 0;

        for (GitFileChange change : comparison.changes()) {

            String changedPath = getChangedPath(change);

            if (changedPath == null || changedPath.isBlank()) {
                unanalyzedChangedFiles++;
                continue;
            }

            String normalizedPath = normalizePath(changedPath);

            if (normalizedPath.isBlank()) {
                unanalyzedChangedFiles++;
                continue;
            }

            // Documentation, configuration, images and other
            // non-source files are not dependency graph nodes.
            if (!isSupportedSourceFile(normalizedPath)) {
                ignoredChangedFiles++;
                continue;
            }

            DependencyNode changedNode = nodeMap.get(normalizedPath);

            // This is a genuine unmatched source file.
            if (changedNode == null) {
                unanalyzedChangedFiles++;
                continue;
            }

            analyzedChangedFiles++;

            boolean changedFileIsTest =
                    isTestFile(changedNode.getFilePath());

            if (!changedFileIsTest) {
                changedProductionNodes.put(
                        normalizedPath,
                        changedNode
                );

                testCoverageMap.putIfAbsent(
                        normalizedPath,
                        new LinkedHashMap<>()
                );
            }

            Map<String, Integer> impactDepthMap =
                    findAffectedFiles(normalizedPath, reverseGraph);

            for (Map.Entry<String, Integer> entry :
                    impactDepthMap.entrySet()) {

                String filePath = entry.getKey();
                int depth = entry.getValue();

                // Exclude the changed file itself.
                if (depth == 0) {
                    continue;
                }

                DependencyNode node = nodeMap.get(filePath);

                if (node == null) {
                    continue;
                }

                ImpactFile impactFile = new ImpactFile(
                        node.getFilePath(),
                        node.getFileName(),
                        node.getLanguage(),
                        depth,
                        depth == 1 ? "DIRECT" : "TRANSITIVE"
                );

                impactFile.setTestFile(isTestFile(node.getFilePath()));

                if (impactFile.isTestFile() && !changedFileIsTest) {
                    testCoverageMap
                            .computeIfAbsent(
                                    normalizedPath,
                                    key -> new LinkedHashMap<>()
                            )
                            .put(filePath, impactFile);
                }

                ImpactFile existing = affectedFileMap.get(filePath);

                // Keep the shortest impact distance when multiple
                // changed files affect the same dependent file.
                if (existing == null
                        || depth < existing.getImpactDepth()) {

                    affectedFileMap.put(filePath, impactFile);
                }
            }
        }

        List<ImpactFile> affectedFiles =
                new ArrayList<>(affectedFileMap.values());

        affectedFiles.sort(
                Comparator
                        .comparingInt(ImpactFile::getImpactDepth)
                        .thenComparing(ImpactFile::getFilePath)
        );

        List<ImpactFile> affectedTestFiles =
                affectedFiles.stream()
                        .filter(ImpactFile::isTestFile)
                        .toList();

        List<TestCoverageImpact> testCoverageImpacts =
                new ArrayList<>();

        int productionFilesWithTests = 0;

        for (Map.Entry<String, DependencyNode> entry :
                changedProductionNodes.entrySet()) {

            String productionPath = entry.getKey();
            DependencyNode productionNode = entry.getValue();

            List<ImpactFile> relatedTests = new ArrayList<>(
                    testCoverageMap.getOrDefault(
                            productionPath,
                            Map.of()
                    ).values()
            );

            relatedTests.sort(
                    Comparator
                            .comparingInt(ImpactFile::getImpactDepth)
                            .thenComparing(ImpactFile::getFilePath)
            );

            boolean hasAffectedTests = !relatedTests.isEmpty();

            if (hasAffectedTests) {
                productionFilesWithTests++;
            }

            testCoverageImpacts.add(
                    new TestCoverageImpact(
                            productionNode.getFilePath(),
                            productionNode.getFileName(),
                            productionNode.getLanguage(),
                            hasAffectedTests,
                            relatedTests
                    )
            );
        }

        int productionFilesWithoutTests =
                changedProductionNodes.size() - productionFilesWithTests;

        int directDependencies = 0;
        int transitiveDependencies = 0;
        int maximumImpactDepth = 0;

        for (ImpactFile file : affectedFiles) {

            if (file.getImpactDepth() == 1) {
                directDependencies++;
            } else {
                transitiveDependencies++;
            }

            maximumImpactDepth = Math.max(
                    maximumImpactDepth,
                    file.getImpactDepth()
            );
        }

        int riskScore = calculateRiskScore(
                directDependencies,
                transitiveDependencies,
                maximumImpactDepth,
                analyzedChangedFiles,
                affectedFiles.size(),
                affectedTestFiles.size()
        );

        String riskLevel = calculateRiskLevel(riskScore);

        List<String> recommendations = generateRecommendations(
                riskLevel,
                comparison.totalChangedFiles(),
                analyzedChangedFiles,
                unanalyzedChangedFiles,
                ignoredChangedFiles,
                affectedFiles.size(),
                affectedTestFiles.size(),
                maximumImpactDepth
        );

        return new GitImpactResponse(
                comparison.repositoryId(),
                comparison.repositoryName(),
                comparison.baseCommit(),
                comparison.headCommit(),
                comparison.totalChangedFiles(),
                analyzedChangedFiles,
                unanalyzedChangedFiles,
                ignoredChangedFiles,
                affectedFiles.size(),
                affectedTestFiles.size(),
                directDependencies,
                transitiveDependencies,
                maximumImpactDepth,
                riskScore,
                riskLevel,
                comparison.changes(),
                affectedFiles,
                affectedTestFiles,
                recommendations,
                changedProductionNodes.size(),
                productionFilesWithTests,
                productionFilesWithoutTests,
                testCoverageImpacts
        );
    }

    private Map<String, Integer> findAffectedFiles(
            String changedPath,
            Map<String, List<String>> reverseGraph) {

        Map<String, Integer> depthMap = new LinkedHashMap<>();
        ArrayDeque<String> queue = new ArrayDeque<>();

        queue.add(changedPath);
        depthMap.put(changedPath, 0);

        while (!queue.isEmpty()) {

            String currentPath = queue.poll();
            int currentDepth = depthMap.get(currentPath);

            for (String dependentPath :
                    reverseGraph.getOrDefault(currentPath, List.of())) {

                if (depthMap.containsKey(dependentPath)) {
                    continue;
                }

                depthMap.put(dependentPath, currentDepth + 1);
                queue.add(dependentPath);
            }
        }

        return depthMap;
    }

    private String getChangedPath(GitFileChange change) {

        if (change == null) {
            return null;
        }

        return switch (change.changeType()) {
            case "DELETE" -> change.oldPath();
            default -> change.newPath();
        };
    }

    private boolean isSupportedSourceFile(String path) {

        int separatorIndex = path.lastIndexOf('/');
        int dotIndex = path.lastIndexOf('.');

        if (dotIndex <= separatorIndex || dotIndex == path.length() - 1) {
            return false;
        }

        String extension = path.substring(dotIndex + 1)
                .toLowerCase(Locale.ROOT);

        return SOURCE_EXTENSIONS.contains(extension);
    }

    private int calculateRiskScore(
            int directDependencies,
            int transitiveDependencies,
            int maximumImpactDepth,
            int analyzedChangedFiles,
            int totalAffectedFiles,
            int totalAffectedTestFiles) {

        if (analyzedChangedFiles <= 0) {
            return 0;
        }

        int impactedFiles = directDependencies + transitiveDependencies;

        // Measure impact breadth relative to analyzed changed source files.
        int breadthRisk = (int) Math.ceil(
                impactedFiles * 60.0 / analyzedChangedFiles
        );

        // Deeper dependency chains increase regression risk.
        int depthRisk = Math.min(maximumImpactDepth, 5) * 8;

        // No affected tests in the dependency graph warrants additional review.
        int testCoverageRisk =
                totalAffectedFiles > 0 && totalAffectedTestFiles == 0
                        ? 10 : 0;

        int score = breadthRisk + depthRisk + testCoverageRisk;

        return Math.min(100, score);
    }

    private String calculateRiskLevel(int score) {

        if (score <= 20) {
            return "LOW";
        }

        if (score <= 45) {
            return "MEDIUM";
        }

        if (score <= 70) {
            return "HIGH";
        }

        return "CRITICAL";
    }

    private boolean isTestFile(String filePath) {

        if (filePath == null || filePath.isBlank()) {
            return false;
        }

        String normalized = filePath
                .replace('\\', '/')
                .toLowerCase(Locale.ROOT);

        String[] segments = normalized.split("/");
        String fileName = segments[segments.length - 1];

        for (String segment : segments) {
            if (segment.equals("test")
                    || segment.equals("tests")
                    || segment.equals("__tests__")
                    || segment.equals("spec")) {
                return true;
            }
        }

        return fileName.contains(".test.")
                || fileName.contains(".spec.")
                || fileName.startsWith("test_")
                || fileName.startsWith("test-")
                || fileName.startsWith("spec_")
                || fileName.startsWith("spec-")
                || fileName.endsWith("test.java")
                || fileName.endsWith("tests.java")
                || fileName.endsWith("test.py")
                || fileName.endsWith("_test.py")
                || fileName.endsWith("_test.go")
                || fileName.endsWith("_test.ts")
                || fileName.endsWith("_test.tsx")
                || fileName.endsWith("_test.rs")
                || fileName.endsWith("_spec.rb")
                || fileName.endsWith("tests.cs")
                || fileName.endsWith("test.cs")
                || fileName.endsWith("test.php")
                || fileName.endsWith("tests.php")
                || fileName.endsWith("_test.cpp")
                || fileName.endsWith("_test.cc")
                || fileName.endsWith("_test.cxx");
    }

    private String normalizePath(String path) {

        if (path == null || path.isBlank()) {
            return "";
        }

        String normalized = path
                .replace('\\', '/')
                .trim();

        while (normalized.startsWith("./")) {
            normalized = normalized.substring(2);
        }

        // Repository paths must be relative and must not escape
        // the repository root.
        if (normalized.startsWith("/")
                || normalized.matches("^[A-Za-z]:.*")) {
            return "";
        }

        for (String segment : normalized.split("/")) {
            if (segment.equals("..")) {
                return "";
            }
        }

        return normalized;
    }

    private List<String> generateRecommendations(
            String riskLevel,
            int totalChangedFiles,
            int analyzedChangedFiles,
            int unanalyzedChangedFiles,
            int ignoredChangedFiles,
            int totalAffectedFiles,
            int totalAffectedTestFiles,
            int maximumImpactDepth) {

        List<String> actions = new ArrayList<>();

        if (totalAffectedTestFiles > 0) {
            actions.add(
                    "Run all " + totalAffectedTestFiles
                    + " identified affected test file(s)."
            );
        } else {
            actions.add(
                    "No affected test files were identified through "
                    + "dependency relationships. Verify test coverage "
                    + "for the changed components."
            );
        }

        if (totalAffectedFiles > 0) {
            actions.add(
                    "Review the " + totalAffectedFiles
                    + " affected dependent file(s) before merging."
            );
        }

        if (maximumImpactDepth >= 2) {
            actions.add(
                    "Run integration and regression tests because "
                    + "the changes affect transitive dependencies."
            );
        }

        if (unanalyzedChangedFiles > 0) {
            actions.add(
                    unanalyzedChangedFiles
                    + " source file(s) could not be matched against "
                    + "the current dependency graph. Re-analyze the "
                    + "repository and inspect those source files."
            );
        }

        if (ignoredChangedFiles > 0) {
            actions.add(
                    ignoredChangedFiles
                    + " non-source file(s) were excluded from dependency "
                    + "analysis. These files may still need configuration, "
                    + "build or documentation review."
            );
        }

        if (analyzedChangedFiles == 0 && totalChangedFiles > 0) {
            actions.add(
                    "No changed source files could be matched to the "
                    + "dependency graph. Verify repository analysis."
            );
        }

        if ("HIGH".equals(riskLevel)
                || "CRITICAL".equals(riskLevel)) {

            actions.add(
                    "Perform broader regression testing across affected modules."
            );

            actions.add(
                    "Review shared interfaces and dependent functionality "
                    + "before merging."
            );
        }

        return actions;
    }
}
