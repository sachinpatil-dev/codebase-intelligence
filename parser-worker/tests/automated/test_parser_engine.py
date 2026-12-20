import pytest

from app.parser.parser_engine import ParserEngine


@pytest.fixture
def parser_engine():
    return ParserEngine()


@pytest.mark.parametrize(
    "source_code, grammar",
    [
        ("class Demo {}", "java"),
        ("def greet():\n    print('Hello')", "python"),
        ("function greet() { return 'Hello'; }", "javascript"),
        ("#include <iostream>\nint main() { return 0; }", "cpp"),
    ],
)
def test_parse_valid_source_code(parser_engine, source_code, grammar):
    tree = parser_engine.parse(source_code, grammar)

    assert tree is not None
    assert tree.root_node is not None
    assert tree.root_node.type


def test_parse_rejects_non_string_source(parser_engine):
    with pytest.raises(TypeError, match="Source code must be a string"):
        parser_engine.parse(123, "java")


@pytest.mark.parametrize("source_code", ["", "   ", "\n\t"])
def test_parse_rejects_empty_source(parser_engine, source_code):
    with pytest.raises(ValueError, match="Source code cannot be empty"):
        parser_engine.parse(source_code, "java")


def test_parse_rejects_missing_grammar(parser_engine):
    with pytest.raises(ValueError, match="A valid grammar name is required"):
        parser_engine.parse("class Demo {}", "")


def test_detects_valid_syntax(parser_engine):
    tree = parser_engine.parse("class Demo {}", "java")

    assert parser_engine.has_syntax_errors(tree) is False


def test_detects_invalid_syntax(parser_engine):
    tree = parser_engine.parse("class {", "java")

    assert parser_engine.has_syntax_errors(tree) is True


def test_get_root_node_returns_tree_root(parser_engine):
    tree = parser_engine.parse("class Demo {}", "java")

    root_node = parser_engine.get_root_node(tree)

    assert root_node == tree.root_node
