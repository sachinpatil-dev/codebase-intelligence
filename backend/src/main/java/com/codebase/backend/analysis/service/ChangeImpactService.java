
package com.codebase.backend.analysis.service;

import com.codebase.backend.analysis.dto.graph.DependencyEdge;
import com.codebase.backend.analysis.dto.graph.DependencyGraphResponse;
import com.codebase.backend.analysis.dto.graph.DependencyNode;
import com.codebase.backend.analysis.dto.impact.ChangeImpactResponse;
import com.codebase.backend.analysis.dto.impact.ImpactFile;

import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ChangeImpactService {

    private final DependencyGraphService dependencyGraphService;

    public ChangeImpactService(
            DependencyGraphService dependencyGraphService) {
        this.dependencyGraphService = dependencyGraphService;
    }

    public ChangeImpactResponse analyzeChange(
            String repositoryId,
            String changedFilePath) throws IOException {

        if (changedFilePath == null || changedFilePath.isBlank()) {
            throw new IllegalArgumentException(
                    "Changed file path must not be empty");
        }

        String normalizedChangedPath = normalizePath(changedFilePath);

        DependencyGraphResponse graph =
                dependencyGraphService.getDependencyGraph(repositoryId);

        Map<String, DependencyNode> nodeMap = new HashMap<>();

        for (DependencyNode node : graph.getNodes()) {
            nodeMap.put(normalizePath(node.getFilePath()), node);
        }

        DependencyNode changedNode = nodeMap.get(normalizedChangedPath);

        if (changedNode == null) {
            throw new IllegalArgumentException(
                    "Changed file does not exist in the repository: "
                            + changedFilePath);
        }

        Map<String, List<DependencyEdge>> reverseGraph = new HashMap<>();

        for (DependencyEdge edge : graph.getEdges()) {
            reverseGraph
                    .computeIfAbsent(
                            normalizePath(edge.getTarget()),
                            key -> new ArrayList<>())
                    .add(edge);
        }

        Map<String, Integer> impactDepthMap = new LinkedHashMap<>();
        ArrayDeque<String> queue = new ArrayDeque<>();

        queue.add(normalizedChangedPath);
        impactDepthMap.put(normalizedChangedPath, 0);

        int maximumImpactDepth = 0;

        while (!queue.isEmpty()) {

            String currentPath = queue.poll();
            int currentDepth = impactDepthMap.get(currentPath);

            List<DependencyEdge> dependentEdges =
                    reverseGraph.getOrDefault(currentPath, List.of());

            for (DependencyEdge edge : dependentEdges) {

                String dependentPath = normalizePath(edge.getSource());

                if (impactDepthMap.containsKey(dependentPath)) {
                    continue;
                }

                int nextDepth = currentDepth + 1;

                impactDepthMap.put(dependentPath, nextDepth);

                maximumImpactDepth = Math.max(
                        maximumImpactDepth,
                        nextDepth);

                queue.add(dependentPath);
            }
        }

        List<ImpactFile> affectedFiles = new ArrayList<>();
        List<ImpactFile> affectedTestFiles = new ArrayList<>();

        int directDependencies = 0;
        int transitiveDependencies = 0;

        for (Map.Entry<String, Integer> entry :
                impactDepthMap.entrySet()) {

            String filePath = entry.getKey();
            int depth = entry.getValue();

            if (depth == 0) {
                continue;
            }

            DependencyNode node = nodeMap.get(filePath);

            if (node == null) {
                continue;
            }

            String impactType =
                    depth == 1 ? "DIRECT" : "TRANSITIVE";

            if (depth == 1) {
                directDependencies++;
            } else {
                transitiveDependencies++;
            }

            ImpactFile impactFile = new ImpactFile(
                    node.getFilePath(),
                    node.getFileName(),
                    node.getLanguage(),
                    depth,
                    impactType);

            boolean testFile = isTestFile(node.getFilePath());

            impactFile.setTestFile(testFile);
            affectedFiles.add(impactFile);

            if (testFile) {
                affectedTestFiles.add(impactFile);
            }
        }

        affectedFiles.sort(
                Comparator
                        .comparingInt(ImpactFile::getImpactDepth)
                        .thenComparing(ImpactFile::getFilePath));

        affectedTestFiles.sort(
                Comparator
                        .comparingInt(ImpactFile::getImpactDepth)
                        .thenComparing(ImpactFile::getFilePath));

        int riskScore = calculateRiskScore(
                directDependencies,
                transitiveDependencies,
                maximumImpactDepth);

        String riskLevel = calculateRiskLevel(riskScore);

        List<String> recommendedActions = generateRecommendations(
                riskLevel,
                affectedFiles.size(),
                affectedTestFiles.size(),
                maximumImpactDepth);

        ChangeImpactResponse response = new ChangeImpactResponse(
                graph.getRepositoryId(),
                graph.getRepositoryName(),
                changedNode.getFilePath(),
                changedNode.getFileName(),
                affectedFiles.size(),
                directDependencies,
                transitiveDependencies,
                maximumImpactDepth,
                affectedFiles);

        response.setRiskScore(riskScore);
        response.setRiskLevel(riskLevel);
        response.setTotalAffectedTestFiles(affectedTestFiles.size());
        response.setAffectedTestFiles(affectedTestFiles);
        response.setRecommendedActions(recommendedActions);

        return response;
    }

    private int calculateRiskScore(
            int directDependencies,
            int transitiveDependencies,
            int maximumImpactDepth) {

        int score =
                (directDependencies * 8)
                + (transitiveDependencies * 5)
                + (maximumImpactDepth * 10);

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

        String normalized = filePath
                .replace('\\', '/')
                .toLowerCase();

        String fileName = normalized.substring(
                normalized.lastIndexOf('/') + 1);

        return normalized.matches(
                    ".*(^|/)(test|tests|__tests__|spec)(/|$).*")
                || fileName.contains(".test.")
                || fileName.contains(".spec.")
                || fileName.endsWith("test.java")
                || fileName.endsWith("tests.java")
                || fileName.endsWith("test.py")
                || fileName.endsWith("_test.py")
                || fileName.endsWith("_test.go");
    }

    private List<String> generateRecommendations(
            String riskLevel,
            int totalAffectedFiles,
            int totalAffectedTestFiles,
            int maximumImpactDepth) {

        List<String> actions = new ArrayList<>();

        if (totalAffectedTestFiles > 0) {
            actions.add(
                    "Run the " + totalAffectedTestFiles
                            + " identified affected test file(s).");
        } else {
            actions.add(
                    "No affected test files were identified. Add or locate "
                            + "tests covering the changed component.");
        }

        actions.add(
                "Run unit tests for the changed file and its direct dependents.");

        if (maximumImpactDepth >= 2) {
            actions.add(
                    "Run integration tests because the change has "
                            + "transitive dependencies.");
        }

        if (riskLevel.equals("HIGH") || riskLevel.equals("CRITICAL")) {
            actions.add(
                    "Perform regression testing across the affected modules.");

            actions.add(
                    "Review dependent interfaces and shared functionality "
                            + "before merging.");
        }

        if (totalAffectedFiles == 0) {
            actions.add(
                    "No dependent files were found. Verify whether the "
                            + "changed file is an entry point or isolated module.");
        }

        return actions;
    }

    private String normalizePath(String path) {

        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException(
                    "File path must not be empty");
        }

        String normalized = path
                .replace('\\', '/')
                .trim();

        while (normalized.startsWith("./")) {
            normalized = normalized.substring(2);
        }

        if (normalized.startsWith("/")
                || normalized.matches("^[A-Za-z]:.*")) {
            throw new IllegalArgumentException(
                    "Absolute file paths are not allowed");
        }

        for (String segment : normalized.split("/")) {
            if ("..".equals(segment)) {
                throw new IllegalArgumentException(
                        "File path traversal is not allowed");
            }
        }

        return normalized;
    }
}
