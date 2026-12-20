
package com.codebase.backend.analysis.dto.impact;

public class ImpactFile {

    private String filePath;
    private String fileName;
    private String language;
    private int impactDepth;
    private String impactType;
    private boolean testFile;

    public ImpactFile() {
    }

    public ImpactFile(
            String filePath,
            String fileName,
            String language,
            int impactDepth,
            String impactType) {

        this.filePath = filePath;
        this.fileName = fileName;
        this.language = language;
        this.impactDepth = impactDepth;
        this.impactType = impactType;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public int getImpactDepth() {
        return impactDepth;
    }

    public void setImpactDepth(int impactDepth) {
        this.impactDepth = impactDepth;
    }

    public String getImpactType() {
        return impactType;
    }

    public void setImpactType(String impactType) {
        this.impactType = impactType;
    }

    public boolean isTestFile() {
        return testFile;
    }

    public void setTestFile(boolean testFile) {
        this.testFile = testFile;
    }
}
