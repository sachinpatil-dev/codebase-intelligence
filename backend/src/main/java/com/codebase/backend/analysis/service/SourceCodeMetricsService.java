
package com.codebase.backend.analysis.service;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class SourceCodeMetricsService {

    private static final Set<String> HASH_COMMENT_LANGUAGES = Set.of(
            "Python", "Ruby", "Shell"
    );

    public LineMetrics analyzeLines(List<String> lines, String language) {

        long totalLines = lines.size();
        long codeLines = 0;
        long commentLines = 0;
        long blankLines = 0;

        boolean insideBlockComment = false;
        String blockEnd = "*/";

        for (String line : lines) {

            if (line.isBlank()) {
                blankLines++;
                continue;
            }

            boolean hasCode = false;
            boolean hasComment = false;
            char quote = '\0';
            boolean escaped = false;

            for (int i = 0; i < line.length(); i++) {

                char current = line.charAt(i);
                char next = i + 1 < line.length()
                        ? line.charAt(i + 1) : '\0';

                if (insideBlockComment) {
                    hasComment = true;

                    if (line.startsWith(blockEnd, i)) {
                        insideBlockComment = false;
                        i += blockEnd.length() - 1;
                    }

                    continue;
                }

                if (quote != '\0') {
                    hasCode = true;

                    if (escaped) {
                        escaped = false;
                    } else if (current == '\\') {
                        escaped = true;
                    } else if (current == quote) {
                        quote = '\0';
                    }

                    continue;
                }

                if (current == '"' || current == '\'' || current == '`') {
                    quote = current;
                    hasCode = true;
                    continue;
                }

                if (current == '/' && next == '*'
                        && supportsBlockComments(language)) {
                    insideBlockComment = true;
                    blockEnd = "*/";
                    hasComment = true;
                    i++;
                    continue;
                }

                if (isLineComment(line, i, current, next, language)) {
                    hasComment = true;
                    break;
                }

                hasCode = true;
            }

            if (hasCode) {
                codeLines++;
            } else if (hasComment) {
                commentLines++;
            } else {
                blankLines++;
            }
        }

        return new LineMetrics(
                totalLines,
                codeLines,
                commentLines,
                blankLines
        );
    }

    private boolean supportsBlockComments(String language) {
        return !HASH_COMMENT_LANGUAGES.contains(language);
    }

    private boolean isLineComment(
            String line,
            int index,
            char current,
            char next,
            String language) {

        if (HASH_COMMENT_LANGUAGES.contains(language)) {
            return current == '#';
        }

        if (current == '/' && next == '/') {
            return true;
        }

        if (language.equals("PHP") && current == '#') {
            return true;
        }

        return false;
    }

    public static class LineMetrics {

        private final long totalLines;
        private final long codeLines;
        private final long commentLines;
        private final long blankLines;

        public LineMetrics(
                long totalLines,
                long codeLines,
                long commentLines,
                long blankLines) {

            this.totalLines = totalLines;
            this.codeLines = codeLines;
            this.commentLines = commentLines;
            this.blankLines = blankLines;
        }

        public long getTotalLines() {
            return totalLines;
        }

        public long getCodeLines() {
            return codeLines;
        }

        public long getCommentLines() {
            return commentLines;
        }

        public long getBlankLines() {
            return blankLines;
        }
    }
}
