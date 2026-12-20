
import pytest

from app.analysis.java.comment_extractor import JavaCommentExtractor
from app.parser.parser_engine import ParserEngine


@pytest.fixture
def parser():
    return ParserEngine()


@pytest.fixture
def service():
    return JavaCommentExtractor()


def parse_java(parser, source):
    return parser.parse(source, "java")


def test_extracts_single_line_comment(service, parser):
    source = """
class Example {
    // This is a comment
    void run() {}
}
"""
    tree = parse_java(parser, source)

    result = service.extract_comments(tree, source)

    assert result["total_comments"] == 1
    assert result["total_line_comments"] == 1
    assert result["comments"][0]["type"] == "line"
    assert result["comments"][0]["content"] == "// This is a comment"


def test_extracts_multiple_line_comments(service, parser):
    source = """
// First comment
class Example {
    // Second comment
    void run() {
        // Third comment
    }
}
"""
    tree = parse_java(parser, source)

    result = service.extract_comments(tree, source)

    assert result["total_line_comments"] == 3
    assert result["total_comments"] == 3


def test_extracts_block_comment(service, parser):
    source = """
class Example {
    /* Block comment */
    void run() {}
}
"""
    tree = parse_java(parser, source)

    result = service.extract_comments(tree, source)

    assert result["total_block_comments"] == 1
    assert result["comments"][0]["type"] == "block"
    assert result["comments"][0]["is_javadoc"] is False


def test_extracts_multiline_block_comment(service, parser):
    source = """
class Example {
    /*
     * Multiline comment
     * Second line
     */
    void run() {}
}
"""
    tree = parse_java(parser, source)

    result = service.extract_comments(tree, source)

    comment = result["comments"][0]

    assert result["total_block_comments"] == 1
    assert comment["line_count"] == 4
    assert comment["start_line"] == 3
    assert comment["end_line"] == 6


def test_identifies_javadoc_comment(service, parser):
    source = """
/**
 * Class documentation.
 */
class Example {}
"""
    tree = parse_java(parser, source)

    result = service.extract_comments(tree, source)

    assert result["total_javadocs"] == 1
    assert result["comments"][0]["is_javadoc"] is True


def test_extracts_multiple_javadocs(service, parser):
    source = """
/** Class documentation. */
class Example {
    /** Method documentation. */
    void run() {}
}
"""
    tree = parse_java(parser, source)

    result = service.extract_comments(tree, source)

    assert result["total_javadocs"] == 2
    assert result["total_block_comments"] == 2


def test_extracts_mixed_comment_types(service, parser):
    source = """
// Line comment
/**
 * Javadoc comment
 */
class Example {
    /* Block comment */
    void run() {}
}
"""
    tree = parse_java(parser, source)

    result = service.extract_comments(tree, source)

    assert result["total_comments"] == 3
    assert result["total_line_comments"] == 1
    assert result["total_block_comments"] == 2
    assert result["total_javadocs"] == 1


def test_extracts_comment_line_numbers(service, parser):
    source = """class Example {
    // Comment
    void run() {}
}"""
    tree = parse_java(parser, source)

    result = service.extract_comments(tree, source)

    comment = result["comments"][0]

    assert comment["start_line"] == 2
    assert comment["end_line"] == 2
    assert comment["line_count"] == 1


def test_returns_empty_result_without_comments(service, parser):
    source = """
class Example {
    void run() {}
}
"""
    tree = parse_java(parser, source)

    result = service.extract_comments(tree, source)

    assert result["total_comments"] == 0
    assert result["total_line_comments"] == 0
    assert result["total_block_comments"] == 0
    assert result["total_javadocs"] == 0
    assert result["comments"] == []


def test_preserves_comment_content(service, parser):
    source = """
class Example {
    // TODO: implement this method
    void run() {}
}
"""
    tree = parse_java(parser, source)

    result = service.extract_comments(tree, source)

    assert result["comments"][0]["content"] == (
        "// TODO: implement this method"
    )
