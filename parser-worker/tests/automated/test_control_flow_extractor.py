
import pytest

from app.analysis.java.control_flow_extractor import JavaControlFlowExtractor
from app.parser.parser_engine import ParserEngine


@pytest.fixture
def parser():
    return ParserEngine()


@pytest.fixture
def service():
    return JavaControlFlowExtractor()


def parse_java(parser, source):
    return parser.parse(source, "java")


def test_extracts_simple_if_statement(service, parser):
    source = """
class Example {
    void run() {
        if (count > 0) {
            work();
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_if_statements(tree, source)

    assert result["total_conditional_chains"] == 1
    assert result["total_if_branches"] == 1

    conditional = result["conditionals"][0]
    branch = conditional["branches"][0]

    assert branch["type"] == "if"
    assert branch["condition"] == "count > 0"
    assert conditional["has_else"] is False


def test_extracts_if_else_statement(service, parser):
    source = """
class Example {
    void run() {
        if (ready) {
            start();
        } else {
            stop();
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_if_statements(tree, source)

    conditional = result["conditionals"][0]

    assert conditional["total_branches"] == 2
    assert conditional["has_else"] is True
    assert [b["type"] for b in conditional["branches"]] == [
        "if", "else"
    ]
    assert conditional["branches"][1]["condition"] is None


def test_extracts_else_if_chain(service, parser):
    source = """
class Example {
    void run() {
        if (score >= 90) {
            gradeA();
        } else if (score >= 75) {
            gradeB();
        } else if (score >= 50) {
            gradeC();
        } else {
            fail();
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_if_statements(tree, source)

    conditional = result["conditionals"][0]

    assert conditional["total_branches"] == 4
    assert conditional["has_else"] is True
    assert [b["type"] for b in conditional["branches"]] == [
        "if", "else_if", "else_if", "else"
    ]
    assert conditional["branches"][0]["condition"] == "score >= 90"
    assert conditional["branches"][1]["condition"] == "score >= 75"
    assert conditional["branches"][2]["condition"] == "score >= 50"


def test_extracts_if_without_else(service, parser):
    source = """
class Example {
    void run() {
        if (active)
            activate();
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_if_statements(tree, source)

    conditional = result["conditionals"][0]

    assert conditional["total_branches"] == 1
    assert conditional["has_else"] is False
    assert conditional["branches"][0]["condition"] == "active"


def test_extracts_nested_if_as_separate_conditional(service, parser):
    source = """
class Example {
    void run() {
        if (ready) {
            if (authorized) {
                execute();
            }
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_if_statements(tree, source)

    assert result["total_conditional_chains"] == 2
    assert result["total_if_branches"] == 2

    conditions = [
        item["branches"][0]["condition"]
        for item in result["conditionals"]
    ]

    assert conditions == ["ready", "authorized"]


def test_extracts_multiple_independent_if_statements(service, parser):
    source = """
class Example {
    void run() {
        if (first) {
            one();
        }

        if (second) {
            two();
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_if_statements(tree, source)

    assert result["total_conditional_chains"] == 2
    assert result["total_if_branches"] == 2


def test_counts_direct_statements_in_if_body(service, parser):
    source = """
class Example {
    void run() {
        if (ready) {
            int value = 10;
            value++;
            execute();
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_if_statements(tree, source)

    branch = result["conditionals"][0]["branches"][0]

    assert branch["total_statements"] == 3
    assert len(branch["statements"]) == 3


def test_extracts_single_statement_branch(service, parser):
    source = """
class Example {
    void run() {
        if (ready)
            execute();
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_if_statements(tree, source)

    branch = result["conditionals"][0]["branches"][0]

    assert branch["total_statements"] == 1
    assert len(branch["statements"]) == 1


def test_extracts_branch_statement_types(service, parser):
    source = """
class Example {
    void run() {
        if (ready) {
            int value = 10;
            execute();
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_if_statements(tree, source)

    statements = result["conditionals"][0]["branches"][0]["statements"]

    assert len(statements) == 2
    assert all("type" in statement for statement in statements)
    assert all("start_line" in statement for statement in statements)
    assert all("end_line" in statement for statement in statements)


def test_extracts_conditional_line_numbers(service, parser):
    source = """class Example {
    void run() {
        if (ready) {
            execute();
        }
    }
}"""
    tree = parse_java(parser, source)
    result = service.extract_if_statements(tree, source)

    conditional = result["conditionals"][0]
    branch = conditional["branches"][0]

    assert conditional["start_line"] == 3
    assert conditional["end_line"] == 5
    assert branch["start_line"] == 3
    assert branch["end_line"] == 5


def test_extracts_empty_if_body(service, parser):
    source = """
class Example {
    void run() {
        if (ready) {}
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_if_statements(tree, source)

    branch = result["conditionals"][0]["branches"][0]

    assert branch["total_statements"] == 0
    assert branch["statements"] == []


def test_returns_empty_result_without_conditionals(service, parser):
    source = """
class Example {
    void run() {
        execute();
        stop();
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_if_statements(tree, source)

    assert result["total_conditional_chains"] == 0
    assert result["total_if_branches"] == 0
    assert result["conditionals"] == []
