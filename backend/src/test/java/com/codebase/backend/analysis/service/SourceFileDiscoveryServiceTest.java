package com.codebase.backend.analysis.service;

import com.codebase.backend.analysis.model.SourceFile;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SourceFileDiscoveryServiceTest {

    @TempDir
    Path tempDir;

    private final SourceFileDiscoveryService service =
            new SourceFileDiscoveryService(new SourceCodeMetricsService());

    @Test
    void shouldDiscoverSupportedSourceFiles() throws IOException {

        Files.writeString(tempDir.resolve("Main.java"),
                "class Main {\n}\n");

        Files.writeString(tempDir.resolve("script.py"),
                "print('hello')\n");

        Files.writeString(tempDir.resolve("app.js"),
                "console.log('hello');\n");

        Files.writeString(tempDir.resolve("main.cpp"),
                "int main() {}\n");

        List<SourceFile> files = service.discoverSourceFiles(tempDir);

        assertEquals(4, files.size());

        assertTrue(files.stream().anyMatch(
                file -> file.getFileName().equals("Main.java")
                        && file.getLanguage().equals("Java")));

        assertTrue(files.stream().anyMatch(
                file -> file.getFileName().equals("script.py")
                        && file.getLanguage().equals("Python")));

        assertTrue(files.stream().anyMatch(
                file -> file.getFileName().equals("app.js")
                        && file.getLanguage().equals("JavaScript")));

        assertTrue(files.stream().anyMatch(
                file -> file.getFileName().equals("main.cpp")
                        && file.getLanguage().equals("C++")));
    }

    @Test
    void shouldCalculateSourceFileMetrics() throws IOException {

        Files.writeString(tempDir.resolve("Metrics.java"),
                "class Metrics {\n"
                        + "    // comment\n"
                        + "\n"
                        + "    int value = 10;\n"
                        + "}\n");

        List<SourceFile> files = service.discoverSourceFiles(tempDir);

        assertEquals(1, files.size());

        SourceFile file = files.get(0);

        assertEquals(5, file.getTotalLines());
        assertEquals(3, file.getCodeLines());
        assertEquals(1, file.getCommentLines());
        assertEquals(1, file.getBlankLines());
        assertTrue(file.getSizeInBytes() > 0);
    }

    @Test
    void shouldIgnoreUnsupportedFileExtensions() throws IOException {

        Files.writeString(tempDir.resolve("notes.txt"), "notes");
        Files.writeString(tempDir.resolve("data.json"), "{}");
        Files.writeString(tempDir.resolve("README"), "readme");

        List<SourceFile> files = service.discoverSourceFiles(tempDir);

        assertTrue(files.isEmpty());
    }

    @Test
    void shouldIgnoreHiddenFilesAndFilesWithoutExtensions()
            throws IOException {

        Files.writeString(tempDir.resolve(".gitignore"), "*.class");
        Files.writeString(tempDir.resolve("LICENSE"), "license");
        Files.writeString(tempDir.resolve("filename."), "content");

        List<SourceFile> files = service.discoverSourceFiles(tempDir);

        assertTrue(files.isEmpty());
    }

    @Test
    void shouldIgnoreConfiguredDirectories() throws IOException {

        String[] ignoredDirectories = {
                ".git",
                "node_modules",
                "target",
                "build",
                "dist",
                ".idea",
                ".vscode",
                "__pycache__",
                ".gradle",
                "venv",
                ".venv",
                "vendor",
                "coverage",
                ".next",
                ".nuxt",
                "out"
        };

        for (String directory : ignoredDirectories) {
            Path ignored = Files.createDirectories(
                    tempDir.resolve(directory));

            Files.writeString(
                    ignored.resolve("Ignored.java"),
                    "class Ignored {}");
        }

        Files.writeString(
                tempDir.resolve("Included.java"),
                "class Included {}");

        List<SourceFile> files = service.discoverSourceFiles(tempDir);

        assertEquals(1, files.size());
        assertEquals("Included.java", files.get(0).getFileName());
    }

    @Test
    void shouldReturnNormalizedRelativePathsForNestedFiles()
            throws IOException {

        Path nestedDirectory = Files.createDirectories(
                tempDir.resolve("src").resolve("main").resolve("java"));

        Files.writeString(
                nestedDirectory.resolve("App.java"),
                "class App {}");

        List<SourceFile> files = service.discoverSourceFiles(tempDir);

        assertEquals(1, files.size());
        assertEquals(
                "src/main/java/App.java",
                files.get(0).getFilePath());
    }

    @Test
    void shouldIgnoreFilesLargerThanTwoMegabytes()
            throws IOException {

        byte[] largeContent = new byte[2 * 1024 * 1024 + 1];

        Files.write(
                tempDir.resolve("Large.java"),
                largeContent);

        Files.writeString(
                tempDir.resolve("Small.java"),
                "class Small {}");

        List<SourceFile> files = service.discoverSourceFiles(tempDir);

        assertEquals(1, files.size());
        assertEquals("Small.java", files.get(0).getFileName());
    }

    @Test
    void shouldRejectNullRepositoryPath() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.discoverSourceFiles(null));
    }

    @Test
    void shouldRejectNonExistentRepositoryPath() {

        Path missing = tempDir.resolve("does-not-exist");

        assertFalse(Files.exists(missing));

        assertThrows(
                IllegalArgumentException.class,
                () -> service.discoverSourceFiles(missing));
    }

    @Test
    void shouldRejectRegularFileAsRepositoryPath() throws IOException {

        Path regularFile = tempDir.resolve("not-a-directory.java");
        Files.writeString(regularFile, "class Example {}");

        assertThrows(
                IllegalArgumentException.class,
                () -> service.discoverSourceFiles(regularFile));
    }
}