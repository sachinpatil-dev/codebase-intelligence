

import pytest

from app.analysis.java.loop_extractor import JavaLoopExtractor
from app.parser.parser_engine import ParserEngine


@pytest.fixture
def parser():
    return ParserEngine()


@pytest.fixture
def service():
    return JavaLoopExtractor()


def parse_java(parser, source):
    return parser.parse(source, "java")


def test_extracts_for_loop(service, parser):
    source = """
class Example {
    void run() {
        for (int i = 0; i < 10; i++) {
            System.out.println(i);
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_loops(tree, source)

    assert result["total_loops"] == 1
    assert result["loop_type_distribution"]["for"] == 1
    assert result["loops"][0]["type"] == "for"
    assert result["loops"][0]["condition"] == "i < 10"


def test_extracts_enhanced_for_loop(service, parser):
    source = """
class Example {
    void run() {
        for (String item : items) {
            System.out.println(item);
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_loops(tree, source)

    loop = result["loops"][0]

    assert result["total_loops"] == 1
    assert loop["type"] == "enhanced_for"
    assert loop["variable_type"] == "String"
    assert loop["variable_name"] == "item"
    assert loop["iterable"] == "items"


def test_extracts_while_loop(service, parser):
    source = """
class Example {
    void run() {
        while (count < 10) {
            count++;
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_loops(tree, source)

    assert result["total_loops"] == 1
    assert result["loop_type_distribution"]["while"] == 1
    assert result["loops"][0]["type"] == "while"
    assert result["loops"][0]["condition"] == "count < 10"


def test_extracts_do_while_loop(service, parser):
    source = """
class Example {
    void run() {
        do {
            count++;
        } while (count < 10);
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_loops(tree, source)

    assert result["total_loops"] == 1
    assert result["loop_type_distribution"]["do_while"] == 1
    assert result["loops"][0]["type"] == "do_while"
    assert result["loops"][0]["condition"] == "count < 10"


def test_extracts_multiple_loop_types(service, parser):
    source = """
class Example {
    void run() {
        for (int i = 0; i < 5; i++) {}
        while (count < 5) {}
        do {} while (count < 10);
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_loops(tree, source)

    assert result["total_loops"] == 3
    assert result["loop_type_distribution"]["for"] == 1
    assert result["loop_type_distribution"]["while"] == 1
    assert result["loop_type_distribution"]["do_while"] == 1
    assert result["loop_type_distribution"]["enhanced_for"] == 0


def test_extracts_nested_loops(service, parser):
    source = """
class Example {
    void run() {
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                System.out.println(i + j);
            }
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_loops(tree, source)

    assert result["total_loops"] == 2
    assert result["total_nested_loops"] == 1
    assert result["maximum_nesting_level"] == 2

    outer, inner = result["loops"]

    assert outer["is_nested"] is False
    assert outer["nesting_level"] == 1
    assert outer["parent_loop_start_line"] is None

    assert inner["is_nested"] is True
    assert inner["nesting_level"] == 2
    assert inner["parent_loop_start_line"] == outer["start_line"]


def test_extracts_three_levels_of_nesting(service, parser):
    source = """
class Example {
    void run() {
        for (int i = 0; i < 3; i++) {
            while (ready) {
                for (int j = 0; j < 2; j++) {
                    work();
                }
            }
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_loops(tree, source)

    assert result["total_loops"] == 3
    assert result["total_nested_loops"] == 2
    assert result["maximum_nesting_level"] == 3

    assert [
        loop["nesting_level"] for loop in result["loops"]
    ] == [1, 2, 3]


def test_counts_direct_loop_body_statements(service, parser):
    source = """
class Example {
    void run() {
        for (int i = 0; i < 5; i++) {
            int value = i;
            value++;
            System.out.println(value);
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_loops(tree, source)

    assert result["loops"][0]["total_direct_statements"] == 3


def test_counts_single_statement_loop_body(service, parser):
    source = """
class Example {
    void run() {
        while (ready)
            work();
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_loops(tree, source)

    assert result["loops"][0]["total_direct_statements"] == 1


def test_counts_empty_loop_body(service, parser):
    source = """
class Example {
    void run() {
        for (int i = 0; i < 5; i++) {}
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_loops(tree, source)

    assert result["total_loops"] == 1
    assert result["loops"][0]["total_direct_statements"] == 0


def test_extracts_loop_line_numbers(service, parser):
    source = """class Example {
    void run() {
        while (ready) {
            work();
        }
    }
}"""
    tree = parse_java(parser, source)
    result = service.extract_loops(tree, source)

    loop = result["loops"][0]

    assert loop["start_line"] == 3
    assert loop["end_line"] == 5


def test_returns_empty_result_without_loops(service, parser):
    source = """
class Example {
    void run() {
        System.out.println("No loops");
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_loops(tree, source)

    assert result["total_loops"] == 0
    assert result["total_nested_loops"] == 0
    assert result["maximum_nesting_level"] == 0
    assert result["loop_type_distribution"] == {
        "for": 0,
        "enhanced_for": 0,
        "while": 0,
        "do_while": 0,
    }
    assert result["loops"] == []
