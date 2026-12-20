
import pytest

from app.analysis.java.statement_extractor import JavaStatementExtractor
from app.parser.parser_engine import ParserEngine


@pytest.fixture
def parser():
    return ParserEngine()


@pytest.fixture
def service():
    return JavaStatementExtractor()


def parse_java(parser, source):
    return parser.parse(source, "java")


def test_extracts_break_statement(service, parser):
    source = """
class Example {
    void run() {
        while (true) {
            break;
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_statements(tree, source)

    assert result["total_statements"] == 1
    assert result["statement_distribution"]["break"] == 1

    statement = result["statements"][0]

    assert statement["type"] == "break"
    assert statement["code"] == "break;"
    assert statement["expression"] is None
    assert statement["target_label"] is None
    assert statement["enclosing_label"] is None
    assert statement["is_labeled"] is False


def test_extracts_continue_statement(service, parser):
    source = """
class Example {
    void run() {
        for (int i = 0; i < 5; i++) {
            continue;
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_statements(tree, source)

    assert result["total_statements"] == 1
    assert result["statement_distribution"]["continue"] == 1

    statement = result["statements"][0]

    assert statement["type"] == "continue"
    assert statement["code"] == "continue;"
    assert statement["expression"] is None
    assert statement["target_label"] is None
    assert statement["is_labeled"] is False


def test_extracts_return_statement_without_expression(service, parser):
    source = """
class Example {
    void run() {
        return;
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_statements(tree, source)

    statement = result["statements"][0]

    assert result["total_statements"] == 1
    assert statement["type"] == "return"
    assert statement["code"] == "return;"
    assert statement["expression"] is None


def test_extracts_return_statement_with_expression(service, parser):
    source = """
class Example {
    int calculate() {
        return 100;
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_statements(tree, source)

    statement = result["statements"][0]

    assert result["total_statements"] == 1
    assert statement["type"] == "return"
    assert statement["code"] == "return 100;"
    assert statement["expression"] == "100"


def test_extracts_return_statement_with_method_call(service, parser):
    source = """
class Example {
    int calculate() {
        return computeValue();
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_statements(tree, source)

    statement = result["statements"][0]

    assert statement["type"] == "return"
    assert statement["expression"] == "computeValue()"


def test_extracts_throw_statement(service, parser):
    source = """
class Example {
    void run() {
        throw new IllegalArgumentException("Invalid");
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_statements(tree, source)

    statement = result["statements"][0]

    assert result["total_statements"] == 1
    assert statement["type"] == "throw"
    assert statement["code"] == (
        'throw new IllegalArgumentException("Invalid");'
    )
    assert statement["expression"] == (
        'new IllegalArgumentException("Invalid")'
    )


def test_extracts_all_statement_types(service, parser):
    source = """
class Example {
    int calculate() {
        while (true) {
            if (ready) {
                break;
            }
            if (skip) {
                continue;
            }
            if (done) {
                return 10;
            }
            throw new RuntimeException();
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_statements(tree, source)

    assert result["total_statements"] == 4
    assert result["statement_distribution"] == {
        "break": 1,
        "continue": 1,
        "return": 1,
        "throw": 1,
    }


def test_extracts_multiple_statements_of_same_type(service, parser):
    source = """
class Example {
    void run() {
        while (first) {
            break;
        }
        while (second) {
            break;
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_statements(tree, source)

    assert result["total_statements"] == 2
    assert result["statement_distribution"]["break"] == 2


def test_extracts_labeled_break_statement(service, parser):
    source = """
class Example {
    void run() {
        outer:
        while (true) {
            break outer;
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_statements(tree, source)

    statement = result["statements"][0]

    assert statement["type"] == "break"
    assert statement["target_label"] == "outer"
    assert statement["enclosing_label"] == "outer"
    assert statement["is_labeled"] is True


def test_extracts_labeled_continue_statement(service, parser):
    source = """
class Example {
    void run() {
        outer:
        for (int i = 0; i < 5; i++) {
            continue outer;
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_statements(tree, source)

    statement = result["statements"][0]

    assert statement["type"] == "continue"
    assert statement["target_label"] == "outer"
    assert statement["enclosing_label"] == "outer"
    assert statement["is_labeled"] is True


def test_extracts_nested_labeled_statements(service, parser):
    source = """
class Example {
    void run() {
        outer:
        for (int i = 0; i < 5; i++) {
            inner:
            for (int j = 0; j < 5; j++) {
                break inner;
            }
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_statements(tree, source)

    assert result["total_statements"] == 1

    statement = result["statements"][0]

    assert statement["target_label"] == "inner"
    assert statement["enclosing_label"] == "inner"
    assert statement["is_labeled"] is True


def test_extracts_statement_targeting_outer_label(service, parser):
    source = """
class Example {
    void run() {
        outer:
        for (int i = 0; i < 5; i++) {
            inner:
            for (int j = 0; j < 5; j++) {
                break outer;
            }
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_statements(tree, source)

    statement = result["statements"][0]

    assert statement["target_label"] == "outer"
    assert statement["enclosing_label"] == "inner"
    assert statement["is_labeled"] is True


def test_extracts_statement_line_numbers(service, parser):
    source = """class Example {
    void run() {
        while (true) {
            break;
        }
    }
}"""
    tree = parse_java(parser, source)
    result = service.extract_statements(tree, source)

    statement = result["statements"][0]

    assert statement["start_line"] == 4
    assert statement["end_line"] == 4


def test_extracts_multiline_statement_line_numbers(service, parser):
    source = """class Example {
    int calculate() {
        return
            10 + 20;
    }
}"""
    tree = parse_java(parser, source)
    result = service.extract_statements(tree, source)

    statement = result["statements"][0]

    assert statement["type"] == "return"
    assert statement["start_line"] == 3
    assert statement["end_line"] == 4


def test_returns_empty_result_without_statements(service, parser):
    source = """
class Example {
    void run() {
        int value = 10;
        System.out.println(value);
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_statements(tree, source)

    assert result["total_statements"] == 0
    assert result["statement_distribution"] == {
        "break": 0,
        "continue": 0,
        "return": 0,
        "throw": 0,
    }
    assert result["statements"] == []
