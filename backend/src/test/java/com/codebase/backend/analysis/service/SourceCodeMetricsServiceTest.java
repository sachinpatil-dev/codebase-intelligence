package com.codebase.backend.analysis.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SourceCodeMetricsServiceTest {

    private SourceCodeMetricsService metricsService;

    @BeforeEach
    void setUp() {
        metricsService = new SourceCodeMetricsService();
    }

    @Test
    void shouldCountJavaCodeCommentAndBlankLines() {
        List<String> lines = List.of(
                "public class Example {",
                "    // This is a comment",
                "    /* Block comment",
                "       continues here */",
                "",
                "    int value = 10;",
                "}"
        );

        var result = metricsService.analyzeLines(lines, "Java");

        assertEquals(7, result.getTotalLines());
        assertEquals(3, result.getCodeLines());
        assertEquals(3, result.getCommentLines());
        assertEquals(1, result.getBlankLines());
    }

    @Test
    void shouldCountEmptyFileCorrectly() {
        var result = metricsService.analyzeLines(List.of(), "Java");

        assertEquals(0, result.getTotalLines());
        assertEquals(0, result.getCodeLines());
        assertEquals(0, result.getCommentLines());
        assertEquals(0, result.getBlankLines());
    }

    @Test
    void shouldCountOnlyBlankLines() {
        var result = metricsService.analyzeLines(
                List.of("", "   ", "\t"), "Java"
        );

        assertEquals(3, result.getTotalLines());
        assertEquals(0, result.getCodeLines());
        assertEquals(0, result.getCommentLines());
        assertEquals(3, result.getBlankLines());
    }

    @Test
    void shouldRecognizePythonHashComments() {
        List<String> lines = List.of(
                "name = 'Codebase Intelligence'",
                "# This is a comment",
                "age = 21",
                ""
        );

        var result = metricsService.analyzeLines(lines, "Python");

        assertEquals(4, result.getTotalLines());
        assertEquals(2, result.getCodeLines());
        assertEquals(1, result.getCommentLines());
        assertEquals(1, result.getBlankLines());
    }

    @Test
    void shouldNotTreatCommentMarkersInsideStringsAsComments() {
        List<String> lines = List.of(
                "String url = \"https://example.com\";",
                "String text = \"/* not a comment */\";",
                "String message = \"// not a comment\";"
        );

        var result = metricsService.analyzeLines(lines, "Java");

        assertEquals(3, result.getTotalLines());
        assertEquals(3, result.getCodeLines());
        assertEquals(0, result.getCommentLines());
        assertEquals(0, result.getBlankLines());
    }

    @Test
    void shouldCountInlineCommentsAsCodeLines() {
        List<String> lines = List.of(
                "int value = 10; // inline comment",
                "int result = value + 5;"
        );

        var result = metricsService.analyzeLines(lines, "Java");

        assertEquals(2, result.getTotalLines());
        assertEquals(2, result.getCodeLines());
        assertEquals(0, result.getCommentLines());
        assertEquals(0, result.getBlankLines());
    }

    @Test
    void shouldCountRubyHashComments() {
        List<String> lines = List.of(
                "# Ruby comment",
                "puts 'Hello'",
                ""
        );

        var result = metricsService.analyzeLines(lines, "Ruby");

        assertEquals(3, result.getTotalLines());
        assertEquals(1, result.getCodeLines());
        assertEquals(1, result.getCommentLines());
        assertEquals(1, result.getBlankLines());
    }

    @Test
    void shouldCountMultilineBlockComments() {
        List<String> lines = List.of(
                "/* Start comment",
                "   Middle comment",
                "   End comment */",
                "int value = 100;"
        );

        var result = metricsService.analyzeLines(lines, "Java");

        assertEquals(4, result.getTotalLines());
        assertEquals(1, result.getCodeLines());
        assertEquals(3, result.getCommentLines());
        assertEquals(0, result.getBlankLines());
    }
}
