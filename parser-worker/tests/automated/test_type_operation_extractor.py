
import pytest

from app.analysis.java.type_operation_extractor import (
    JavaTypeOperationExtractor,
)
from app.parser.parser_engine import ParserEngine


@pytest.fixture
def parser():
    return ParserEngine()


@pytest.fixture
def service():
    return JavaTypeOperationExtractor()


def parse_java(parser, source):
    return parser.parse(source, "java")


def test_extracts_primitive_cast(service, parser):
    source = """
class Example {
    void run() {
        double value = 10.5;
        int result = (int) value;
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_type_operations(tree, source)

    assert result["total_cast_expressions"] == 1

    cast = result["casts"][0]

    assert cast["target_type"] == "int"
    assert cast["value"] == "value"


def test_extracts_reference_type_cast(service, parser):
    source = """
class Example {
    void run() {
        Object value = "hello";
        String result = (String) value;
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_type_operations(tree, source)

    cast = result["casts"][0]

    assert result["total_cast_expressions"] == 1
    assert cast["target_type"] == "String"
    assert cast["value"] == "value"


def test_extracts_multiple_casts(service, parser):
    source = """
class Example {
    void run() {
        double first = 10.5;
        long second = (long) first;
        int third = (int) second;
        short fourth = (short) third;
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_type_operations(tree, source)

    assert result["total_cast_expressions"] == 3

    assert [
        cast["target_type"] for cast in result["casts"]
    ] == ["long", "int", "short"]


def test_extracts_nested_casts(service, parser):
    source = """
class Example {
    void run() {
        double value = 10.5;
        int result = (int) (long) value;
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_type_operations(tree, source)

    assert result["total_cast_expressions"] == 2

    assert [
        cast["target_type"] for cast in result["casts"]
    ] == ["int", "long"]


def test_extracts_cast_with_complex_value(service, parser):
    source = """
class Example {
    void run() {
        Object value = getValue();
        String result = (String) getValue();
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_type_operations(tree, source)

    cast = result["casts"][0]

    assert cast["target_type"] == "String"
    assert cast["value"] == "getValue()"


def test_extracts_instanceof_expression(service, parser):
    source = """
class Example {
    void run(Object value) {
        if (value instanceof String) {
            System.out.println(value);
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_type_operations(tree, source)

    assert result["total_instanceof_expressions"] == 1

    expression = result["instanceof_expressions"][0]

    assert expression["expression"] == "value"
    assert expression["type"] == "String"
    assert expression["pattern_variable"] is None
    assert expression["is_pattern_matching"] is False


def test_extracts_instanceof_with_pattern_matching(service, parser):
    source = """
class Example {
    void run(Object value) {
        if (value instanceof String text) {
            System.out.println(text);
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_type_operations(tree, source)

    assert result["total_instanceof_expressions"] == 1
    assert result["total_pattern_matching_expressions"] == 1

    expression = result["instanceof_expressions"][0]

    assert expression["expression"] == "value"
    assert expression["type"] == "String"
    assert expression["pattern_variable"] == "text"
    assert expression["is_pattern_matching"] is True


def test_extracts_multiple_instanceof_expressions(service, parser):
    source = """
class Example {
    void run(Object first, Object second) {
        boolean a = first instanceof String;
        boolean b = second instanceof Integer;
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_type_operations(tree, source)

    assert result["total_instanceof_expressions"] == 2
    assert result["total_pattern_matching_expressions"] == 0

    assert [
        item["type"] for item in result["instanceof_expressions"]
    ] == ["String", "Integer"]


def test_extracts_multiple_pattern_matching_expressions(service, parser):
    source = """
class Example {
    void run(Object first, Object second) {
        boolean a = first instanceof String text;
        boolean b = second instanceof Integer number;
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_type_operations(tree, source)

    assert result["total_instanceof_expressions"] == 2
    assert result["total_pattern_matching_expressions"] == 2

    assert [
        item["pattern_variable"]
        for item in result["instanceof_expressions"]
    ] == ["text", "number"]


def test_extracts_mixed_instanceof_expressions(service, parser):
    source = """
class Example {
    void run(Object first, Object second) {
        boolean a = first instanceof String;
        boolean b = second instanceof Integer number;
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_type_operations(tree, source)

    assert result["total_instanceof_expressions"] == 2
    assert result["total_pattern_matching_expressions"] == 1

    expressions = result["instanceof_expressions"]

    assert expressions[0]["is_pattern_matching"] is False
    assert expressions[1]["is_pattern_matching"] is True


def test_extracts_instanceof_inside_boolean_expression(service, parser):
    source = """
class Example {
    void run(Object value) {
        if (value != null && value instanceof String) {
            System.out.println(value);
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_type_operations(tree, source)

    assert result["total_instanceof_expressions"] == 1
    assert result["instanceof_expressions"][0]["expression"] == "value"


def test_extracts_cast_line_numbers(service, parser):
    source = """class Example {
    void run() {
        double value = 10.5;
        int result = (int) value;
    }
}"""
    tree = parse_java(parser, source)
    result = service.extract_type_operations(tree, source)

    cast = result["casts"][0]

    assert cast["start_line"] == 4
    assert cast["end_line"] == 4


def test_extracts_instanceof_line_numbers(service, parser):
    source = """class Example {
    void run(Object value) {
        if (value instanceof String text) {
            System.out.println(text);
        }
    }
}"""
    tree = parse_java(parser, source)
    result = service.extract_type_operations(tree, source)

    expression = result["instanceof_expressions"][0]

    assert expression["start_line"] == 3
    assert expression["end_line"] == 3


def test_returns_empty_result_without_type_operations(service, parser):
    source = """
class Example {
    void run() {
        int value = 10;
        String text = "hello";
        System.out.println(text);
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_type_operations(tree, source)

    assert result["total_cast_expressions"] == 0
    assert result["total_instanceof_expressions"] == 0
    assert result["total_pattern_matching_expressions"] == 0
    assert result["casts"] == []
    assert result["instanceof_expressions"] == []
