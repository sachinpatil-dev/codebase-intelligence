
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

        DependencyNode changedNode =
                nodeMap.get(normalizedChangedPath);

        if (changedNode == null) {
            throw new IllegalArgumentException(
                    "Changed file does not exist in the repository: "
                            + changedFilePath);
        }

        Map<String, List<DependencyEdge>> reverseGraph =
                new HashMap<>();

        for (DependencyEdge edge : graph.getEdges()) {

            reverseGraph
                    .computeIfAbsent(
                            normalizePath(edge.getTarget()),
                            key -> new ArrayList<>())
                    .add(edge);
        }

        Map<String, Integer> impactDepthMap =
                new LinkedHashMap<>();

        ArrayDeque<String> queue = new ArrayDeque<>();

        queue.add(normalizedChangedPath);
        impactDepthMap.put(normalizedChangedPath, 0);

        int maximumImpactDepth = 0;

        while (!queue.isEmpty()) {

            String currentPath = queue.poll();

            int currentDepth =
                    impactDepthMap.get(currentPath);

            List<DependencyEdge> dependentEdges =
                    reverseGraph.getOrDefault(
                            currentPath,
                            List.of());

            for (DependencyEdge edge : dependentEdges) {

                String dependentPath =
                        normalizePath(edge.getSource());

                if (impactDepthMap.containsKey(dependentPath)) {
                    continue;
                }

                int nextDepth = currentDepth + 1;

                impactDepthMap.put(
                        dependentPath,
                        nextDepth);

                maximumImpactDepth = Math.max(
                        maximumImpactDepth,
                        nextDepth);

                queue.add(dependentPath);
            }
        }

        List<ImpactFile> affectedFiles =
                new ArrayList<>();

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

            affectedFiles.add(
                    new ImpactFile(
                            node.getFilePath(),
                            node.getFileName(),
                            node.getLanguage(),
                            depth,
                            impactType));
        }

        affectedFiles.sort(
                Comparator
                        .comparingInt(ImpactFile::getImpactDepth)
                        .thenComparing(ImpactFile::getFilePath));

        return new ChangeImpactResponse(
                graph.getRepositoryId(),
                graph.getRepositoryName(),
                changedNode.getFilePath(),
                changedNode.getFileName(),
                affectedFiles.size(),
                directDependencies,
                transitiveDependencies,
                maximumImpactDepth,
                affectedFiles);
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
