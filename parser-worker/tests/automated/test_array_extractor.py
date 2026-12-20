
import pytest

from app.analysis.java.array_extractor import JavaArrayExtractor
from app.parser.parser_engine import ParserEngine


@pytest.fixture
def parser():
    return ParserEngine()


@pytest.fixture
def service():
    return JavaArrayExtractor()


def parse_java(parser, source):
    return parser.parse(source, "java")


def test_extracts_array_declaration(service, parser):
    source = """
class Example {
    void run() {
        int[] numbers;
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_arrays(tree, source)

    assert result["total_array_declarations"] == 1
    declaration = result["declarations"][0]
    assert declaration["name"] == "numbers"
    assert declaration["element_type"] == "int"
    assert declaration["dimensions"] == 1
    assert declaration["initializer_type"] is None


def test_extracts_multidimensional_array_declaration(service, parser):
    source = """
class Example {
    void run() {
        int[][] matrix;
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_arrays(tree, source)

    declaration = result["declarations"][0]

    assert result["total_array_declarations"] == 1
    assert declaration["name"] == "matrix"
    assert declaration["element_type"] == "int"
    assert declaration["dimensions"] == 2


def test_extracts_multiple_array_declarations(service, parser):
    source = """
class Example {
    void run() {
        int[] first;
        String[] second;
        double[][] third;
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_arrays(tree, source)

    assert result["total_array_declarations"] == 3
    assert [item["name"] for item in result["declarations"]] == [
        "first", "second", "third"
    ]
    assert [item["element_type"] for item in result["declarations"]] == [
        "int", "String", "double"
    ]
    assert [item["dimensions"] for item in result["declarations"]] == [
        1, 1, 2
    ]


def test_extracts_array_declaration_with_initializer(service, parser):
    source = """
class Example {
    void run() {
        int[] numbers = {1, 2, 3};
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_arrays(tree, source)

    declaration = result["declarations"][0]

    assert declaration["name"] == "numbers"
    assert declaration["initializer_type"] == "array_initializer"


def test_extracts_array_creation(service, parser):
    source = """
class Example {
    void run() {
        int[] numbers = new int[10];
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_arrays(tree, source)

    assert result["total_array_creations"] == 1
    creation = result["creations"][0]

    assert creation["element_type"] == "int"
    assert creation["dimension_count"] == 1
    assert creation["dimensions"] == ["[10]"]


def test_extracts_multidimensional_array_creation(service, parser):
    source = """
class Example {
    void run() {
        int[][] matrix = new int[3][4];
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_arrays(tree, source)

    creation = result["creations"][0]

    assert creation["element_type"] == "int"
    assert creation["dimension_count"] == 2
    assert creation["dimensions"] == ["[3]", "[4]"]


def test_extracts_array_creation_with_partial_dimensions(service, parser):
    source = """
class Example {
    void run() {
        int[][] matrix = new int[3][];
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_arrays(tree, source)

    creation = result["creations"][0]

    assert creation["element_type"] == "int"
    assert creation["dimension_count"] == 1
    assert creation["dimensions"] == ["[3]"]


def test_extracts_array_access(service, parser):
    source = """
class Example {
    void run() {
        int value = numbers[2];
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_arrays(tree, source)

    assert result["total_array_accesses"] == 1
    access = result["accesses"][0]

    assert access["array"] == "numbers"
    assert access["index"] == "2"


def test_extracts_multidimensional_array_access(service, parser):
    source = """
class Example {
    void run() {
        int value = matrix[1][2];
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_arrays(tree, source)

    assert result["total_array_accesses"] == 2

    assert [item["array"] for item in result["accesses"]] == [
        "matrix[1]", "matrix"
    ]
    assert [item["index"] for item in result["accesses"]] == [
        "2", "1"
    ]


def test_extracts_array_initializer(service, parser):
    source = """
class Example {
    void run() {
        int[] numbers = {10, 20, 30};
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_arrays(tree, source)

    assert result["total_array_initializers"] == 1
    initializer = result["initializers"][0]

    assert initializer["element_count"] == 3
    assert initializer["elements"] == ["10", "20", "30"]
    assert initializer["is_nested"] is False
    assert initializer["nested_initializer_count"] == 0


def test_extracts_empty_array_initializer(service, parser):
    source = """
class Example {
    void run() {
        int[] numbers = {};
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_arrays(tree, source)

    assert result["total_array_initializers"] == 1
    initializer = result["initializers"][0]

    assert initializer["element_count"] == 0
    assert initializer["elements"] == []
    assert initializer["is_nested"] is False


def test_extracts_nested_array_initializers(service, parser):
    source = """
class Example {
    void run() {
        int[][] matrix = {
            {1, 2},
            {3, 4}
        };
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_arrays(tree, source)

    assert result["total_array_initializers"] == 3

    outer = result["initializers"][0]

    assert outer["element_count"] == 2
    assert outer["is_nested"] is True
    assert outer["nested_initializer_count"] == 2

    nested = result["initializers"][1:]

    assert all(item["is_nested"] is False for item in nested)
    assert [item["element_count"] for item in nested] == [2, 2]


def test_counts_top_level_initializers(service, parser):
    source = """
class Example {
    void run() {
        int[] numbers = {1, 2};
        int[][] matrix = {{3, 4}, {5, 6}};
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_arrays(tree, source)

    assert result["total_array_initializers"] == 4
    assert result["total_top_level_initializers"] == 2


def test_extracts_array_line_numbers(service, parser):
    source = """class Example {
    void run() {
        int[] numbers = new int[5];
    }
}"""
    tree = parse_java(parser, source)
    result = service.extract_arrays(tree, source)

    declaration = result["declarations"][0]
    creation = result["creations"][0]

    assert declaration["start_line"] == 3
    assert declaration["end_line"] == 3
    assert creation["start_line"] == 3
    assert creation["end_line"] == 3


def test_extracts_array_initializer_line_numbers(service, parser):
    source = """class Example {
    void run() {
        int[] numbers = {
            1, 2, 3
        };
    }
}"""
    tree = parse_java(parser, source)
    result = service.extract_arrays(tree, source)

    initializer = result["initializers"][0]

    assert initializer["start_line"] == 3
    assert initializer["end_line"] == 5


def test_returns_empty_result_without_arrays(service, parser):
    source = """
class Example {
    void run() {
        int number = 10;
        System.out.println(number);
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_arrays(tree, source)

    assert result["total_array_declarations"] == 0
    assert result["total_array_creations"] == 0
    assert result["total_array_accesses"] == 0
    assert result["total_array_initializers"] == 0
    assert result["total_top_level_initializers"] == 0
    assert result["declarations"] == []
    assert result["creations"] == []
    assert result["accesses"] == []
    assert result["initializers"] == []
