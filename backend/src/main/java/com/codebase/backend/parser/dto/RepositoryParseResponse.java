
package com.codebase.backend.parser.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

public class RepositoryParseResponse {

    @JsonProperty("repository_path")
    private String repositoryPath;

    @JsonProperty("total_files_discovered")
    private int totalFilesDiscovered;

    @JsonProperty("total_files_parsed")
    private int totalFilesParsed;

    @JsonProperty("total_syntax_errors")
    private int totalSyntaxErrors;

    @JsonProperty("total_files_skipped")
    private int totalFilesSkipped;

    @JsonProperty("language_statistics")
    private Map<String, LanguageStatistics> languageStatistics;

    private List<ParsedFile> files;

    @JsonProperty("dependency_analysis")
    private DependencyAnalysis dependencyAnalysis;

    public RepositoryParseResponse() {
    }

    public String getRepositoryPath() {
        return repositoryPath;
    }

    public void setRepositoryPath(String repositoryPath) {
        this.repositoryPath = repositoryPath;
    }

    public int getTotalFilesDiscovered() {
        return totalFilesDiscovered;
    }

    public void setTotalFilesDiscovered(int totalFilesDiscovered) {
        this.totalFilesDiscovered = totalFilesDiscovered;
    }

    public int getTotalFilesParsed() {
        return totalFilesParsed;
    }

    public void setTotalFilesParsed(int totalFilesParsed) {
        this.totalFilesParsed = totalFilesParsed;
    }

    public int getTotalSyntaxErrors() {
        return totalSyntaxErrors;
    }

    public void setTotalSyntaxErrors(int totalSyntaxErrors) {
        this.totalSyntaxErrors = totalSyntaxErrors;
    }

    public int getTotalFilesSkipped() {
        return totalFilesSkipped;
    }

    public void setTotalFilesSkipped(int totalFilesSkipped) {
        this.totalFilesSkipped = totalFilesSkipped;
    }

    public Map<String, LanguageStatistics> getLanguageStatistics() {
        return languageStatistics;
    }

    public void setLanguageStatistics(
            Map<String, LanguageStatistics> languageStatistics) {
        this.languageStatistics = languageStatistics;
    }

    public List<ParsedFile> getFiles() {
        return files;
    }

    public void setFiles(List<ParsedFile> files) {
        this.files = files;
    }

    public DependencyAnalysis getDependencyAnalysis() {
        return dependencyAnalysis;
    }

    public void setDependencyAnalysis(DependencyAnalysis dependencyAnalysis) {
        this.dependencyAnalysis = dependencyAnalysis;
    }

    public static class DependencyAnalysis {

        @JsonProperty("total_imports")
        private int totalImports;

        @JsonProperty("internal_dependencies")
        private int internalDependencies;

        @JsonProperty("external_dependencies")
        private int externalDependencies;

        @JsonProperty("unresolved_dependencies")
        private int unresolvedDependencies;

        private List<DependencyImport> imports;

        public DependencyAnalysis() {
        }

        public int getTotalImports() {
            return totalImports;
        }

        public void setTotalImports(int totalImports) {
            this.totalImports = totalImports;
        }

        public int getInternalDependencies() {
            return internalDependencies;
        }

        public void setInternalDependencies(int internalDependencies) {
            this.internalDependencies = internalDependencies;
        }

        public int getExternalDependencies() {
            return externalDependencies;
        }

        public void setExternalDependencies(int externalDependencies) {
            this.externalDependencies = externalDependencies;
        }

        public int getUnresolvedDependencies() {
            return unresolvedDependencies;
        }

        public void setUnresolvedDependencies(int unresolvedDependencies) {
            this.unresolvedDependencies = unresolvedDependencies;
        }

        public List<DependencyImport> getImports() {
            return imports;
        }

        public void setImports(List<DependencyImport> imports) {
            this.imports = imports;
        }
    }

    public static class DependencyImport {

        @JsonProperty("source_file")
        private String sourceFile;

        @JsonProperty("import_path")
        private String importPath;

        @JsonProperty("import_type")
        private String importType;

        @JsonProperty("start_line")
        private int startLine;

        @JsonProperty("end_line")
        private int endLine;

        @JsonProperty("is_resolved")
        private boolean isResolved;

        @JsonProperty("target_file")
        private String targetFile;

        private List<String> targets;

        @JsonProperty("dependency_type")
        private String dependencyType;

        public DependencyImport() {
        }

        public String getSourceFile() {
            return sourceFile;
        }

        public void setSourceFile(String sourceFile) {
            this.sourceFile = sourceFile;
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

        public boolean isResolved() {
            return isResolved;
        }

        public void setResolved(boolean resolved) {
            isResolved = resolved;
        }

        public String getTargetFile() {
            return targetFile;
        }

        public void setTargetFile(String targetFile) {
            this.targetFile = targetFile;
        }

        public List<String> getTargets() {
            return targets;
        }

        public void setTargets(List<String> targets) {
            this.targets = targets;
        }

        public String getDependencyType() {
            return dependencyType;
        }

        public void setDependencyType(String dependencyType) {
            this.dependencyType = dependencyType;
        }
    }

    public static class LanguageStatistics {

        private int files;

        @JsonProperty("syntax_errors")
        private int syntaxErrors;

        public LanguageStatistics() {
        }

        public int getFiles() {
            return files;
        }

        public void setFiles(int files) {
            this.files = files;
        }

        public int getSyntaxErrors() {
            return syntaxErrors;
        }

        public void setSyntaxErrors(int syntaxErrors) {
            this.syntaxErrors = syntaxErrors;
        }
    }

    public static class ParsedFile {

        @JsonProperty("file_name")
        private String fileName;

        private String extension;
        private String language;
        private String grammar;

        @JsonProperty("root_node_type")
        private String rootNodeType;

        @JsonProperty("has_syntax_errors")
        private boolean hasSyntaxErrors;

        @JsonProperty("file_path")
        private String filePath;

        @JsonProperty("file_size_bytes")
        private long fileSizeBytes;

        private Map<String, Object> ast;

        public ParsedFile() {
        }

        public String getFileName() {
            return fileName;
        }

        public void setFileName(String fileName) {
            this.fileName = fileName;
        }

        public String getExtension() {
            return extension;
        }

        public void setExtension(String extension) {
            this.extension = extension;
        }

        public String getLanguage() {
            return language;
        }

        public void setLanguage(String language) {
            this.language = language;
        }

        public String getGrammar() {
            return grammar;
        }

        public void setGrammar(String grammar) {
            this.grammar = grammar;
        }

        public String getRootNodeType() {
            return rootNodeType;
        }

        public void setRootNodeType(String rootNodeType) {
            this.rootNodeType = rootNodeType;
        }

        public boolean isHasSyntaxErrors() {
            return hasSyntaxErrors;
        }

        public void setHasSyntaxErrors(boolean hasSyntaxErrors) {
            this.hasSyntaxErrors = hasSyntaxErrors;
        }

        public String getFilePath() {
            return filePath;
        }

        public void setFilePath(String filePath) {
            this.filePath = filePath;
        }

        public long getFileSizeBytes() {
            return fileSizeBytes;
        }

        public void setFileSizeBytes(long fileSizeBytes) {
            this.fileSizeBytes = fileSizeBytes;
        }

        public Map<String, Object> getAst() {
            return ast;
        }

        public void setAst(Map<String, Object> ast) {
            this.ast = ast;
        }
    }
}
