package com.codebase.backend.analysis.dto.graph;

import java.util.List;

public class DependencyGraphResponse {

    private String repositoryId;
    private String repositoryName;

    private int totalNodes;
    private int totalEdges;

    private int totalImports;
    private int totalInternalDependencies;
    private int totalExternalDependencies;
    private int totalUnresolvedDependencies;

    private List<DependencyNode> nodes;
    private List<DependencyEdge> edges;

    public DependencyGraphResponse() {
    }

    public DependencyGraphResponse(
            String repositoryId,
            String repositoryName,
            int totalNodes,
            int totalEdges,
            int totalImports,
            int totalInternalDependencies,
            int totalExternalDependencies,
            int totalUnresolvedDependencies,
            List<DependencyNode> nodes,
            List<DependencyEdge> edges) {

        this.repositoryId = repositoryId;
        this.repositoryName = repositoryName;
        this.totalNodes = totalNodes;
        this.totalEdges = totalEdges;
        this.totalImports = totalImports;
        this.totalInternalDependencies = totalInternalDependencies;
        this.totalExternalDependencies = totalExternalDependencies;
        this.totalUnresolvedDependencies = totalUnresolvedDependencies;
        this.nodes = nodes;
        this.edges = edges;
    }

    public String getRepositoryId() {
        return repositoryId;
    }

    public void setRepositoryId(String repositoryId) {
        this.repositoryId = repositoryId;
    }

    public String getRepositoryName() {
        return repositoryName;
    }

    public void setRepositoryName(String repositoryName) {
        this.repositoryName = repositoryName;
    }

    public int getTotalNodes() {
        return totalNodes;
    }

    public void setTotalNodes(int totalNodes) {
        this.totalNodes = totalNodes;
    }

    public int getTotalEdges() {
        return totalEdges;
    }

    public void setTotalEdges(int totalEdges) {
        this.totalEdges = totalEdges;
    }

    public int getTotalImports() {
        return totalImports;
    }

    public void setTotalImports(int totalImports) {
        this.totalImports = totalImports;
    }

    public int getTotalInternalDependencies() {
        return totalInternalDependencies;
    }

    public void setTotalInternalDependencies(int totalInternalDependencies) {
        this.totalInternalDependencies = totalInternalDependencies;
    }

    public int getTotalExternalDependencies() {
        return totalExternalDependencies;
    }

    public void setTotalExternalDependencies(int totalExternalDependencies) {
        this.totalExternalDependencies = totalExternalDependencies;
    }

    public int getTotalUnresolvedDependencies() {
        return totalUnresolvedDependencies;
    }

    public void setTotalUnresolvedDependencies(int totalUnresolvedDependencies) {
        this.totalUnresolvedDependencies = totalUnresolvedDependencies;
    }

    public List<DependencyNode> getNodes() {
        return nodes;
    }

    public void setNodes(List<DependencyNode> nodes) {
        this.nodes = nodes;
    }

    public List<DependencyEdge> getEdges() {
        return edges;
    }

    public void setEdges(List<DependencyEdge> edges) {
        this.edges = edges;
    }
}
