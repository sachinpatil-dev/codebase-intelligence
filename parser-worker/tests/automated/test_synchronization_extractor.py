
import pytest

from app.analysis.java.synchronization_extractor import (
    JavaSynchronizationExtractor,
)
from app.parser.parser_engine import ParserEngine


@pytest.fixture
def parser():
    return ParserEngine()


@pytest.fixture
def service():
    return JavaSynchronizationExtractor()


def parse_java(parser, source):
    return parser.parse(source, "java")


def test_extracts_synchronized_block(service, parser):
    source = """
class Example {
    private final Object lock = new Object();

    void run() {
        synchronized (lock) {
            System.out.println("locked");
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_synchronization(tree, source)

    assert result["total_synchronized_blocks"] == 1

    block = result["synchronized_blocks"][0]

    assert block["lock_expression"] == "(lock)"
    assert "System.out.println" in block["body"]


def test_extracts_synchronized_block_with_this_lock(service, parser):
    source = """
class Example {
    void run() {
        synchronized (this) {
            int value = 10;
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_synchronization(tree, source)

    block = result["synchronized_blocks"][0]

    assert block["lock_expression"] == "(this)"
    assert "int value = 10;" in block["body"]


def test_extracts_synchronized_block_with_class_lock(service, parser):
    source = """
class Example {
    void run() {
        synchronized (Example.class) {
            System.out.println("class lock");
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_synchronization(tree, source)

    block = result["synchronized_blocks"][0]

    assert block["lock_expression"] == "(Example.class)"


def test_extracts_multiple_synchronized_blocks(service, parser):
    source = """
class Example {
    private final Object first = new Object();
    private final Object second = new Object();

    void run() {
        synchronized (first) {
            int a = 1;
        }

        synchronized (second) {
            int b = 2;
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_synchronization(tree, source)

    assert result["total_synchronized_blocks"] == 2

    assert [
        block["lock_expression"]
        for block in result["synchronized_blocks"]
    ] == ["(first)", "(second)"]


def test_extracts_nested_synchronized_blocks(service, parser):
    source = """
class Example {
    void run() {
        synchronized (this) {
            synchronized (Example.class) {
                int value = 10;
            }
        }
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_synchronization(tree, source)

    assert result["total_synchronized_blocks"] == 2

    assert [
        block["lock_expression"]
        for block in result["synchronized_blocks"]
    ] == ["(this)", "(Example.class)"]


def test_extracts_synchronized_method(service, parser):
    source = """
class Example {
    synchronized void update() {
        System.out.println("updated");
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_synchronization(tree, source)

    assert result["total_synchronized_methods"] == 1

    method = result["synchronized_methods"][0]

    assert method["method_name"] == "update"
    assert "System.out.println" in method["body"]


def test_extracts_static_synchronized_method(service, parser):
    source = """
class Example {
    public static synchronized void update() {
        System.out.println("updated");
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_synchronization(tree, source)

    assert result["total_synchronized_methods"] == 1
    assert result["synchronized_methods"][0]["method_name"] == "update"


def test_ignores_non_synchronized_method(service, parser):
    source = """
class Example {
    public void update() {
        System.out.println("updated");
    }

    private static void reset() {
        System.out.println("reset");
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_synchronization(tree, source)

    assert result["total_synchronized_methods"] == 0
    assert result["synchronized_methods"] == []


def test_extracts_multiple_synchronized_methods(service, parser):
    source = """
class Example {
    synchronized void first() {
        int a = 1;
    }

    public synchronized int second() {
        return 2;
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_synchronization(tree, source)

    assert result["total_synchronized_methods"] == 2

    assert [
        method["method_name"]
        for method in result["synchronized_methods"]
    ] == ["first", "second"]


def test_extracts_assertion_without_message(service, parser):
    source = """
class Example {
    void run(int value) {
        assert value > 0;
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_synchronization(tree, source)

    assert result["total_assertions"] == 1

    assertion = result["assertions"][0]

    assert assertion["condition"] == "value > 0"
    assert assertion["message"] is None
    assert assertion["has_message"] is False


def test_extracts_assertion_with_message(service, parser):
    source = """
class Example {
    void run(int value) {
        assert value > 0 : "value must be positive";
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_synchronization(tree, source)

    assertion = result["assertions"][0]

    assert assertion["condition"] == "value > 0"
    assert assertion["message"] == '"value must be positive"'
    assert assertion["has_message"] is True


def test_extracts_assertion_with_method_call(service, parser):
    source = """
class Example {
    boolean isValid() {
        return true;
    }

    void run() {
        assert isValid();
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_synchronization(tree, source)

    assertion = result["assertions"][0]

    assert assertion["condition"] == "isValid()"
    assert assertion["has_message"] is False


def test_extracts_multiple_assertions(service, parser):
    source = """
class Example {
    void run(int value) {
        assert value > 0;
        assert value < 100 : "too large";
        assert value != 50;
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_synchronization(tree, source)

    assert result["total_assertions"] == 3

    assert [
        assertion["has_message"]
        for assertion in result["assertions"]
    ] == [False, True, False]


def test_extracts_assertion_line_numbers(service, parser):
    source = """class Example {
    void run() {
        int value = 10;
        assert value > 0 : "invalid";
    }
}"""
    tree = parse_java(parser, source)
    result = service.extract_synchronization(tree, source)

    assertion = result["assertions"][0]

    assert assertion["start_line"] == 4
    assert assertion["end_line"] == 4


def test_extracts_synchronized_block_line_numbers(service, parser):
    source = """class Example {
    void run() {
        synchronized (this) {
            int value = 10;
        }
    }
}"""
    tree = parse_java(parser, source)
    result = service.extract_synchronization(tree, source)

    block = result["synchronized_blocks"][0]

    assert block["start_line"] == 3
    assert block["end_line"] == 5


def test_extracts_synchronized_method_line_numbers(service, parser):
    source = """class Example {
    synchronized void update() {
        int value = 10;
    }
}"""
    tree = parse_java(parser, source)
    result = service.extract_synchronization(tree, source)

    method = result["synchronized_methods"][0]

    assert method["start_line"] == 2
    assert method["end_line"] == 4


def test_returns_empty_result_without_synchronization_or_assertions(
    service,
    parser,
):
    source = """
class Example {
    void run() {
        int value = 10;
        System.out.println(value);
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_synchronization(tree, source)

    assert result["total_synchronized_blocks"] == 0
    assert result["total_synchronized_methods"] == 0
    assert result["total_assertions"] == 0

    assert result["synchronized_blocks"] == []
    assert result["synchronized_methods"] == []
    assert result["assertions"] == []
