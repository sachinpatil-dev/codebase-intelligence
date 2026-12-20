
import pytest

from app.analysis.java.exception_extractor import JavaExceptionExtractor
from app.parser.parser_engine import ParserEngine


@pytest.fixture
def parser():
    return ParserEngine()


@pytest.fixture
def service():
    return JavaExceptionExtractor()


def parse_java(parser, source):
    return parser.parse(source, "java")


def test_extracts_simple_try_block(service, parser):
    source = """
class Example {
    void run() {
        try {
            execute();
        } catch (Exception e) {
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_exceptions(tree, source)

    assert result["total_try_blocks"] == 1
    assert result["exception_blocks"][0]["type"] == "try"
    assert result["exception_blocks"][0]["body"] is not None


def test_extracts_try_catch_block(service, parser):
    source = """
class Example {
    void run() {
        try {
            execute();
        } catch (Exception e) {
            handle(e);
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_exceptions(tree, source)

    block = result["exception_blocks"][0]

    assert result["total_try_blocks"] == 1
    assert result["total_catch_blocks"] == 1
    assert len(block["catch_blocks"]) == 1
    assert block["catch_blocks"][0]["exception_types"] == ["Exception"]
    assert block["catch_blocks"][0]["variable_name"] == "e"


def test_extracts_finally_block(service, parser):
    source = """
class Example {
    void run() {
        try {
            execute();
        } finally {
            cleanup();
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_exceptions(tree, source)

    block = result["exception_blocks"][0]

    assert result["total_finally_blocks"] == 1
    assert block["has_finally"] is True
    assert block["finally_block"]["body"] is not None


def test_extracts_try_catch_finally(service, parser):
    source = """
class Example {
    void run() {
        try {
            execute();
        } catch (IOException e) {
            handle(e);
        } finally {
            cleanup();
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_exceptions(tree, source)

    block = result["exception_blocks"][0]

    assert result["total_try_blocks"] == 1
    assert result["total_catch_blocks"] == 1
    assert result["total_finally_blocks"] == 1
    assert block["has_finally"] is True
    assert block["catch_blocks"][0]["exception_types"] == ["IOException"]


def test_extracts_multiple_catch_blocks(service, parser):
    source = """
class Example {
    void run() {
        try {
            execute();
        } catch (IOException e) {
            handleIO(e);
        } catch (RuntimeException e) {
            handleRuntime(e);
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_exceptions(tree, source)

    block = result["exception_blocks"][0]

    assert result["total_catch_blocks"] == 2
    assert len(block["catch_blocks"]) == 2
    assert block["catch_blocks"][0]["exception_types"] == ["IOException"]
    assert block["catch_blocks"][1]["exception_types"] == ["RuntimeException"]


def test_extracts_multi_catch_types(service, parser):
    source = """
class Example {
    void run() {
        try {
            execute();
        } catch (IOException | SQLException e) {
            handle(e);
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_exceptions(tree, source)

    catch = result["exception_blocks"][0]["catch_blocks"][0]

    assert catch["exception_types"] == ["IOException", "SQLException"]
    assert catch["is_multi_catch"] is True
    assert catch["variable_name"] == "e"


def test_extracts_try_with_resources(service, parser):
    source = """
class Example {
    void run() {
        try (FileInputStream input = new FileInputStream("data.txt")) {
            input.read();
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_exceptions(tree, source)

    block = result["exception_blocks"][0]

    assert result["total_try_blocks"] == 1
    assert block["type"] == "try_with_resources"
    assert block["has_resources"] is True
    assert len(block["resources"]) == 1
    assert "FileInputStream input" in block["resources"][0]["code"]


def test_extracts_multiple_resources(service, parser):
    source = """
class Example {
    void run() {
        try (
            FileInputStream input = new FileInputStream("in.txt");
            FileOutputStream output = new FileOutputStream("out.txt")
        ) {
            input.transferTo(output);
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_exceptions(tree, source)

    block = result["exception_blocks"][0]

    assert block["has_resources"] is True
    assert len(block["resources"]) == 2
    assert result["total_resources"] == 2


def test_extracts_try_with_resources_and_catch_finally(service, parser):
    source = """
class Example {
    void run() {
        try (FileInputStream input = new FileInputStream("data.txt")) {
            input.read();
        } catch (IOException e) {
            handle(e);
        } finally {
            cleanup();
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_exceptions(tree, source)

    block = result["exception_blocks"][0]

    assert block["type"] == "try_with_resources"
    assert block["has_resources"] is True
    assert len(block["catch_blocks"]) == 1
    assert block["has_finally"] is True


def test_extracts_nested_try_blocks(service, parser):
    source = """
class Example {
    void run() {
        try {
            execute();
            try {
                nested();
            } catch (Exception e) {
                handle(e);
            }
        } catch (IOException e) {
            handleIO(e);
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_exceptions(tree, source)

    assert result["total_try_blocks"] == 2
    assert result["total_catch_blocks"] == 2
    assert len(result["exception_blocks"]) == 2


def test_extracts_exception_block_line_numbers(service, parser):
    source = """class Example {
    void run() {
        try {
            execute();
        } catch (Exception e) {
            handle(e);
        }
    }
}"""
    tree = parse_java(parser, source)
    result = service.extract_exceptions(tree, source)

    block = result["exception_blocks"][0]
    catch = block["catch_blocks"][0]

    assert block["start_line"] == 3
    assert block["end_line"] == 7
    assert catch["start_line"] == 5
    assert catch["end_line"] == 7


def test_returns_empty_result_without_try_blocks(service, parser):
    source = """
class Example {
    void run() {
        execute();
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_exceptions(tree, source)

    assert result["total_try_blocks"] == 0
    assert result["total_catch_blocks"] == 0
    assert result["total_finally_blocks"] == 0
    assert result["total_resources"] == 0
    assert result["exception_blocks"] == []


def test_try_with_empty_body(service, parser):
    source = """
class Example {
    void run() {
        try {
        } catch (Exception e) {
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_exceptions(tree, source)

    block = result["exception_blocks"][0]

    assert result["total_try_blocks"] == 1
    assert block["catch_blocks"] != []
    assert block["has_finally"] is False
    assert block["finally_block"] is None
