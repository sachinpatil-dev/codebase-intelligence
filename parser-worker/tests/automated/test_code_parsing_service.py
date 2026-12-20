import pytest

from app.analysis.code_parsing_service import CodeParsingService


@pytest.fixture
def parsing_service():
    return CodeParsingService()


def test_parse_java_file_returns_correct_metadata(parsing_service):
    result = parsing_service.parse_file(
        "Demo.java",
        "public class Demo {}"
    )

    assert result["file_name"] == "Demo.java"
    assert result["extension"] == ".java"
    assert result["language"] == "Java"
    assert result["grammar"] == "java"
    assert result["root_node_type"] == "program"
    assert result["has_syntax_errors"] is False
    assert result["syntax_tree"] is not None


@pytest.mark.parametrize(
    "file_name, source_code, expected_language, expected_grammar",
    [
        ("script.py", "print('Hello')", "Python", "python"),
        ("app.js", "function greet() {}", "JavaScript", "javascript"),
        ("main.cpp", "int main() { return 0; }", "C++", "cpp"),
        ("main.go", "package main", "Go", "go"),
    ],
)
def test_parse_supported_file_types(
    parsing_service, file_name, source_code,
    expected_language, expected_grammar
):
    result = parsing_service.parse_file(file_name, source_code)

    assert result["language"] == expected_language
    assert result["grammar"] == expected_grammar
    assert result["has_syntax_errors"] is False


def test_parse_file_returns_only_basename(parsing_service):
    result = parsing_service.parse_file(
        r"src\components\Demo.java",
        "class Demo {}"
    )

    assert result["file_name"] == "Demo.java"


@pytest.mark.parametrize("file_name", ["", None, 123])
def test_parse_file_rejects_invalid_file_name(parsing_service, file_name):
    with pytest.raises(ValueError, match="A valid file name is required"):
        parsing_service.parse_file(file_name, "class Demo {}")


def test_parse_file_rejects_unsupported_extension(parsing_service):
    with pytest.raises(ValueError, match="Unsupported programming language"):
        parsing_service.parse_file("notes.txt", "Some text")


def test_parse_file_rejects_empty_source(parsing_service):
    with pytest.raises(ValueError, match="Source code cannot be empty"):
        parsing_service.parse_file("Demo.java", "")


def test_parse_file_reports_syntax_errors(parsing_service):
    result = parsing_service.parse_file("Demo.java", "class {")

    assert result["has_syntax_errors"] is True
