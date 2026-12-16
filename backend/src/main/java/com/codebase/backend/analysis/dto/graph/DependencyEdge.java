package com.codebase.backend.analysis.dto.graph;

public class DependencyEdge {

    private String id;
    private String source;
    private String target;
    private String importPath;
    private String importType;
    private String dependencyType;
    private int startLine;
    private int endLine;

    public DependencyEdge() {
    }

    public DependencyEdge(
            String id,
            String source,
            String target,
            String importPath,
            String importType,
            String dependencyType,
            int startLine,
            int endLine) {

        this.id = id;
        this.source = source;
        this.target = target;
        this.importPath = importPath;
        this.importType = importType;
        this.dependencyType = dependencyType;
        this.startLine = startLine;
        this.endLine = endLine;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSource() {
        return source;
    }

    public void setSource(String source) {
        this.source = source;
    }

    public String getTarget() {
        return target;
    }

    public void setTarget(String target) {
        this.target = target;
    }

    public String getImportPath() {
        return importPath;
    }

    public void setImportPath(String importPath) {
        this.importPath = importPath;
    }

    public String getImportType() {
        return importType;
    }

    public void setImportType(String importType) {
        this.importType = importType;
    }

    public String getDependencyType() {
        return dependencyType;
    }

    public void setDependencyType(String dependencyType) {
        this.dependencyType = dependencyType;
    }

    public int getStartLine() {
        return startLine;
    }

    public void setStartLine(int startLine) {
        this.startLine = startLine;
    }

    public int getEndLine() {
        return endLine;
    }

    public void setEndLine(int endLine) {
        this.endLine = endLine;
    }
}
