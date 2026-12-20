import pytest

from app.analysis.dependency_extraction_service import (
    DependencyExtractionService,
)
from app.parser.parser_engine import ParserEngine


@pytest.fixture
def service():
    return DependencyExtractionService()


@pytest.fixture
def parser():
    return ParserEngine()


@pytest.mark.parametrize(
    "grammar, source_code, expected_import",
    [
        (
            "java",
            "import java.util.List;\nclass Demo {}",
            "java.util.List",
        ),
        (
            "python",
            "import os",
            "os",
        ),
        (
            "cpp",
            "#include <iostream>\nint main() { return 0; }",
            "<iostream>",
        ),
        (
            "javascript",
            "import fs from 'fs';",
            "fs",
        ),
        (
            "typescript",
            "import { readFile } from 'fs';",
            "fs",
        ),
        (
            "go",
            'package main\nimport "fmt"',
            "fmt",
        ),
    ],
)
def test_extracts_imports_for_supported_languages(
    service, parser, grammar, source_code, expected_import
):
    tree = parser.parse(source_code, grammar)

    result = service.extract_imports(
        tree,
        grammar,
        "sample_file"
    )

    assert result["source_file"] == "sample_file"
    assert result["total_imports"] >= 1
    assert expected_import in [
        item["import_path"] for item in result["imports"]
    ]


def test_java_import_metadata(service, parser):
    tree = parser.parse(
        "import java.util.List;\nclass Demo {}",
        "java"
    )

    result = service.extract_imports(tree, "java", "Demo.java")
    item = result["imports"][0]

    assert item["source_file"] == "Demo.java"
    assert item["import_path"] == "java.util.List"
    assert item["import_type"] == "java"
    assert item["start_line"] == 1
    assert item["is_resolved"] is False
    assert item["target_file"] is None


def test_python_from_import_extracts_module_and_names(service, parser):
    tree = parser.parse(
        "from collections import Counter, defaultdict",
        "python"
    )

    result = service.extract_imports(tree, "python", "main.py")
    item = result["imports"][0]

    assert item["import_path"] == "collections"
    assert set(item["imported_names"]) == {"Counter", "defaultdict"}


def test_python_multiple_imports(service, parser):
    tree = parser.parse(
        "import os\nimport sys",
        "python"
    )

    result = service.extract_imports(tree, "python", "main.py")

    paths = [item["import_path"] for item in result["imports"]]

    assert result["total_imports"] == 2
    assert paths == ["os", "sys"]


def test_cpp_include_path_is_cleaned(service, parser):
    tree = parser.parse(
        "#include \"my_header.h\"\nint main() { return 0; }",
        "cpp"
    )

    result = service.extract_imports(tree, "cpp", "main.cpp")

    assert result["imports"][0]["import_path"] == "my_header.h"


def test_javascript_import_path_is_cleaned(service, parser):
    tree = parser.parse(
        "import helper from './helper.js';",
        "javascript"
    )

    result = service.extract_imports(tree, "javascript", "main.js")

    assert result["imports"][0]["import_path"] == "./helper.js"


def test_rejects_invalid_syntax_tree(service):
    with pytest.raises(TypeError, match="A valid syntax tree is required"):
        service.extract_imports(None, "java", "Demo.java")


def test_rejects_unsupported_grammar(service, parser):
    tree = parser.parse("class Demo {}", "java")

    with pytest.raises(ValueError, match="Unsupported grammar"):
        service.extract_imports(tree, "ruby", "Demo.rb")


def test_returns_empty_import_list_when_no_imports_exist(service, parser):
    tree = parser.parse("class Demo {}", "java")

    result = service.extract_imports(tree, "java", "Demo.java")

    assert result["total_imports"] == 0
    assert result["imports"] == []

