import pytest

from app.analysis.ast_extraction_service import ASTExtractionService
from app.parser.parser_engine import ParserEngine


@pytest.fixture
def service():
    return ASTExtractionService()


@pytest.fixture
def parser():
    return ParserEngine()


def parse_java(parser, source):
    return parser.parse(source, "java")


def test_extracts_class_declaration(service, parser):
    tree = parse_java(parser, "public class Main {}")

    result = service.extract_java_declarations(tree)

    assert result["total_declarations"] == 1
    assert result["total_classes"] == 1
    assert result["declarations"][0]["name"] == "Main"
    assert result["declarations"][0]["type"] == "class"
    assert result["declarations"][0]["parent_name"] is None


def test_extracts_multiple_declaration_types(service, parser):
    source = """
    class Main {}
    interface Worker {}
    enum Status { ACTIVE, INACTIVE }
    record Person(String name) {}
    @interface Marker {}
    """

    result = service.extract_java_declarations(
        parse_java(parser, source)
    )

    assert result["total_declarations"] == 5
    assert result["total_classes"] == 1
    assert result["total_interfaces"] == 1
    assert result["total_enums"] == 1
    assert result["total_records"] == 1
    assert result["total_annotations"] == 1


def test_extracts_nested_class_parent(service, parser):
    source = """
    class Outer {
        class Inner {}
    }
    """

    result = service.extract_java_declarations(
        parse_java(parser, source)
    )

    declarations = result["declarations"]

    assert len(declarations) == 2
    assert declarations[0]["name"] == "Outer"
    assert declarations[0]["parent_name"] is None
    assert declarations[1]["name"] == "Inner"
    assert declarations[1]["parent_name"] == "Outer"


def test_declaration_line_numbers(service, parser):
    source = """
    class Main {
    }
    """

    result = service.extract_java_declarations(
        parse_java(parser, source)
    )

    declaration = result["declarations"][0]

    assert declaration["start_line"] == 2
    assert declaration["end_line"] == 3


def test_extracts_methods_and_constructor(service, parser):
    source = """
    class Main {
        Main() {}
        public void run() {}
        private int calculate() { return 1; }
    }
    """

    result = service.extract_java_methods(
        parse_java(parser, source)
    )

    assert result["total_methods"] == 2
    assert result["total_constructors"] == 1

    methods = result["methods"]

    constructor = next(
        item for item in methods
        if item["type"] == "constructor"
    )

    assert constructor["name"] == "Main"
    assert constructor["return_type"] is None
    assert constructor["has_body"] is True


def test_extracts_method_parameters(service, parser):
    source = """
    class Main {
        public void greet(String name, int age) {}
    }
    """

    result = service.extract_java_methods(
        parse_java(parser, source)
    )

    method = result["methods"][0]

    assert method["parameters"] == [
        "String name",
        "int age"
    ]


def test_extracts_method_modifiers(service, parser):
    source = """
    class Main {
        public static final void run() {}
    }
    """

    result = service.extract_java_methods(
        parse_java(parser, source)
    )

    method = result["methods"][0]

    assert "public" in method["modifiers"]
    assert "static" in method["modifiers"]
    assert "final" in method["modifiers"]
    assert method["is_static"] is True
    assert method["access_modifier"] == "public"


def test_extracts_private_method_visibility(service, parser):
    source = """
    class Main {
        private void run() {}
    }
    """

    result = service.extract_java_methods(
        parse_java(parser, source)
    )

    assert result["methods"][0]["access_modifier"] == "private"


def test_package_private_method_visibility(service, parser):
    source = """
    class Main {
        void run() {}
    }
    """

    result = service.extract_java_methods(
        parse_java(parser, source)
    )

    assert result["methods"][0]["access_modifier"] == "package-private"


def test_interface_method_defaults_to_public(service, parser):
    source = """
    interface Worker {
        void execute();
    }
    """

    result = service.extract_java_methods(
        parse_java(parser, source)
    )

    method = result["methods"][0]

    assert method["name"] == "execute"
    assert method["access_modifier"] == "public"
    assert method["is_abstract"] is True
    assert method["has_body"] is False


def test_extracts_abstract_class_method(service, parser):
    source = """
    abstract class Worker {
        public abstract void execute();
    }
    """

    result = service.extract_java_methods(
        parse_java(parser, source)
    )

    method = result["methods"][0]

    assert method["is_abstract"] is True
    assert method["has_body"] is False
    assert "abstract" in method["modifiers"]


def test_extracts_method_return_type(service, parser):
    source = """
    class Main {
        public String getName() {
            return "test";
        }
    }
    """

    result = service.extract_java_methods(
        parse_java(parser, source)
    )

    assert result["methods"][0]["return_type"] == "String"


def test_rejects_invalid_declaration_syntax_tree(service):
    with pytest.raises(TypeError):
        service.extract_java_declarations("not a tree")


def test_rejects_invalid_method_syntax_tree(service):
    with pytest.raises(TypeError):
        service.extract_java_methods(None)


def test_empty_class_has_no_methods(service, parser):
    tree = parse_java(parser, "class Empty {}")

    result = service.extract_java_methods(tree)

    assert result["total_methods"] == 0
    assert result["total_constructors"] == 0
    assert result["methods"] == []


# --------------------------------------------------
# JAVA FIELD EXTRACTION TESTS
# --------------------------------------------------

def test_extracts_java_fields(service, parser):
    source = """
    class Main {
        public int count;
        private String name;
    }
    """

    result = service.extract_java_fields(parse_java(parser, source))

    assert result["total_fields"] == 2

    fields = result["fields"]

    assert fields[0]["name"] == "count"
    assert fields[0]["data_type"] == "int"
    assert fields[0]["parent_name"] == "Main"
    assert fields[0]["access_modifier"] == "public"

    assert fields[1]["name"] == "name"
    assert fields[1]["data_type"] == "String"
    assert fields[1]["access_modifier"] == "private"


def test_extracts_static_and_final_fields(service, parser):
    source = """
    class Main {
        public static final int MAX = 100;
    }
    """

    result = service.extract_java_fields(parse_java(parser, source))
    field = result["fields"][0]

    assert field["name"] == "MAX"
    assert field["modifiers"] == ["public", "static", "final"]
    assert field["is_static"] is True
    assert field["is_final"] is True


def test_extracts_package_private_field(service, parser):
    source = """
    class Main {
        int value;
    }
    """

    result = service.extract_java_fields(parse_java(parser, source))
    field = result["fields"][0]

    assert field["name"] == "value"
    assert field["access_modifier"] == "package-private"


def test_extracts_fields_from_nested_classes(service, parser):
    source = """
    class Outer {
        int outerValue;

        class Inner {
            String innerValue;
        }
    }
    """

    result = service.extract_java_fields(parse_java(parser, source))

    fields = result["fields"]

    assert result["total_fields"] == 2
    assert fields[0]["parent_name"] == "Outer"
    assert fields[1]["parent_name"] == "Inner"


def test_field_line_numbers(service, parser):
    source = """
    class Main {
        private int count;
    }
    """

    result = service.extract_java_fields(parse_java(parser, source))
    field = result["fields"][0]

    assert field["start_line"] == 3
    assert field["end_line"] == 3


def test_rejects_invalid_field_syntax_tree(service):
    with pytest.raises(TypeError, match="valid syntax tree"):
        service.extract_java_fields("not a syntax tree")


# --------------------------------------------------
# JAVA IMPORT EXTRACTION TESTS
# --------------------------------------------------

def test_extracts_java_package_and_imports(service, parser):
    source = """
    package com.example.app;

    import java.util.List;
    import java.util.ArrayList;
    """

    result = service.extract_java_imports(parse_java(parser, source))

    assert result["package_name"] == "com.example.app"
    assert result["total_imports"] == 2
    assert result["imports"][0]["import_path"] == "java.util.List"
    assert result["imports"][1]["import_path"] == "java.util.ArrayList"


def test_extracts_static_import(service, parser):
    source = """
    import static java.lang.Math.PI;
    """

    result = service.extract_java_imports(parse_java(parser, source))

    assert result["total_imports"] == 1
    assert result["imports"][0]["import_path"] == "java.lang.Math.PI"
    assert result["imports"][0]["is_static"] is True


def test_extracts_wildcard_import(service, parser):
    source = """
    import java.util.*;
    """

    result = service.extract_java_imports(parse_java(parser, source))

    assert result["imports"][0]["import_path"] == "java.util.*"
    assert result["imports"][0]["is_wildcard"] is True


def test_extracts_static_wildcard_import(service, parser):
    source = """
    import static java.lang.Math.*;
    """

    result = service.extract_java_imports(parse_java(parser, source))

    imported = result["imports"][0]

    assert imported["import_path"] == "java.lang.Math.*"
    assert imported["is_static"] is True
    assert imported["is_wildcard"] is True


def test_extracts_imports_without_package(service, parser):
    source = """
    import java.util.List;

    class Main {}
    """

    result = service.extract_java_imports(parse_java(parser, source))

    assert result["package_name"] is None
    assert result["total_imports"] == 1


def test_returns_empty_imports_when_none_exist(service, parser):
    source = """
    class Main {}
    """

    result = service.extract_java_imports(parse_java(parser, source))

    assert result["package_name"] is None
    assert result["total_imports"] == 0
    assert result["imports"] == []


def test_rejects_invalid_import_syntax_tree(service):
    with pytest.raises(TypeError, match="valid syntax tree"):
        service.extract_java_imports("not a syntax tree")


# --------------------------------------------------
# JAVA ANNOTATION EXTRACTION TESTS
# --------------------------------------------------

def test_extracts_marker_annotation(service, parser):
    source = """
    @Deprecated
    class Main {}
    """

    result = service.extract_java_annotations(parse_java(parser, source))

    assert result["total_annotations"] == 1
    assert result["total_marker_annotations"] == 1
    assert result["total_normal_annotations"] == 0

    annotation = result["annotations"][0]

    assert annotation["name"] == "Deprecated"
    assert annotation["kind"] == "marker"
    assert annotation["location"] == "class"
    assert annotation["target_name"] == "Main"


def test_extracts_normal_annotation(service, parser):
    source = """
    @SuppressWarnings("unchecked")
    class Main {}
    """

    result = service.extract_java_annotations(parse_java(parser, source))
    annotation = result["annotations"][0]

    assert annotation["name"] == "SuppressWarnings"
    assert annotation["kind"] == "normal"
    assert annotation["arguments"] == ['"unchecked"']
    assert annotation["argument_count"] == 1


def test_extracts_named_annotation_arguments(service, parser):
    source = """
    @Config(name = "demo", enabled = true)
    class Main {}
    """

    result = service.extract_java_annotations(parse_java(parser, source))
    annotation = result["annotations"][0]

    assert annotation["named_arguments"] == {
        "name": '"demo"',
        "enabled": "true"
    }


def test_extracts_class_and_method_annotations(service, parser):
    source = """
    @Deprecated
    class Main {
        @Override
        public String toString() {
            return "Main";
        }
    }
    """

    result = service.extract_java_annotations(parse_java(parser, source))
    annotations = result["annotations"]

    assert len(annotations) == 2
    assert annotations[0]["location"] == "class"
    assert annotations[0]["target_name"] == "Main"
    assert annotations[1]["location"] == "method"
    assert annotations[1]["target_name"] == "toString"


def test_extracts_field_annotation(service, parser):
    source = """
    class Main {
        @Deprecated
        private String name;
    }
    """

    result = service.extract_java_annotations(parse_java(parser, source))
    annotation = result["annotations"][0]

    assert annotation["location"] == "field"
    assert annotation["parent_name"] == "Main"
    assert annotation["target_name"] == "name"


def test_extracts_constructor_annotation(service, parser):
    source = """
    class Main {
        @Deprecated
        Main() {}
    }
    """

    result = service.extract_java_annotations(parse_java(parser, source))
    annotation = result["annotations"][0]

    assert annotation["location"] == "constructor"
    assert annotation["target_name"] == "Main"


def test_extracts_parameter_annotation(service, parser):
    source = """
    class Main {
        public void run(@Deprecated String value) {}
    }
    """

    result = service.extract_java_annotations(parse_java(parser, source))
    annotations = result["annotations"]

    assert len(annotations) == 1
    assert annotations[0]["location"] == "parameter"
    assert annotations[0]["target_name"] == "value"


def test_extracts_multiple_annotations(service, parser):
    source = """
    @Deprecated
    @SuppressWarnings("unchecked")
    class Main {}
    """

    result = service.extract_java_annotations(parse_java(parser, source))

    assert result["total_annotations"] == 2
    assert result["total_marker_annotations"] == 1
    assert result["total_normal_annotations"] == 1


def test_extracts_nested_annotation_values(service, parser):
    source = """
    @Outer(@Inner("value"))
    class Main {}
    """

    result = service.extract_java_annotations(parse_java(parser, source))
    annotation = result["annotations"][0]

    assert annotation["name"] == "Outer"
    assert len(annotation["nested_annotations"]) == 1
    assert annotation["nested_annotations"][0]["name"] == "Inner"


def test_extracts_array_annotation_arguments(service, parser):
    source = """
    @Tags({"java", "spring", "testing"})
    class Main {}
    """

    result = service.extract_java_annotations(parse_java(parser, source))
    annotation = result["annotations"][0]

    assert len(annotation["array_arguments"]) == 1

    array_argument = annotation["array_arguments"][0]

    assert array_argument["value_count"] == 3
    assert array_argument["values"] == [
        '"java"',
        '"spring"',
        '"testing"'
    ]


def test_annotation_line_numbers(service, parser):
    source = """
    @Deprecated
    class Main {}
    """

    result = service.extract_java_annotations(parse_java(parser, source))
    annotation = result["annotations"][0]

    assert annotation["start_line"] == 2
    assert annotation["end_line"] == 2


def test_returns_empty_annotations_when_none_exist(service, parser):
    source = """
    class Main {
        public void run() {}
    }
    """

    result = service.extract_java_annotations(parse_java(parser, source))

    assert result["total_annotations"] == 0
    assert result["annotations"] == []


def test_rejects_invalid_annotation_syntax_tree(service):
    with pytest.raises(TypeError, match="valid syntax tree"):
        service.extract_java_annotations("not a syntax tree")


# --------------------------------------------------
# JAVA GENERICS EXTRACTION TESTS
# --------------------------------------------------

def test_extracts_class_generics(service, parser):
    source = """
    class Repository<T> {}
    """

    result = service.extract_java_generics(parse_java(parser, source))

    assert result["total_generic_declarations"] == 1
    assert result["total_class_generics"] == 1
    assert result["total_method_generics"] == 0

    generic = result["generics"][0]

    assert generic["location"] == "class"
    assert generic["declaration_name"] == "Repository"
    assert generic["parent_name"] == "Repository"
    assert generic["parameters"][0]["name"] == "T"
    assert generic["parameters"][0]["bounds"] == []


def test_extracts_multiple_class_generic_parameters(service, parser):
    source = """
    class Pair<K, V> {}
    """

    result = service.extract_java_generics(parse_java(parser, source))
    parameters = result["generics"][0]["parameters"]

    assert [item["name"] for item in parameters] == ["K", "V"]


def test_extracts_bounded_generic_parameter(service, parser):
    source = """
    class Repository<T extends Number> {}
    """

    result = service.extract_java_generics(parse_java(parser, source))
    parameter = result["generics"][0]["parameters"][0]

    assert parameter["name"] == "T"
    assert parameter["bounds"] == ["Number"]


def test_extracts_multiple_generic_bounds(service, parser):
    source = """
    class Repository<T extends Number & Comparable<T>> {}
    """

    result = service.extract_java_generics(parse_java(parser, source))
    parameter = result["generics"][0]["parameters"][0]

    assert parameter["name"] == "T"
    assert len(parameter["bounds"]) == 2


def test_extracts_method_generics(service, parser):
    source = """
    class Main {
        public <T> T identity(T value) {
            return value;
        }
    }
    """

    result = service.extract_java_generics(parse_java(parser, source))
    generic = result["generics"][0]

    assert result["total_method_generics"] == 1
    assert generic["location"] == "method"
    assert generic["declaration_name"] == "identity"
    assert generic["parent_name"] == "Main"
    assert generic["parameters"][0]["name"] == "T"


def test_extracts_constructor_generics(service, parser):
    source = """
    class Main {
        <T> Main(T value) {}
    }
    """

    result = service.extract_java_generics(parse_java(parser, source))

    assert result["total_generic_declarations"] == 1
    assert result["generics"][0]["location"] == "method"
    assert result["generics"][0]["declaration_name"] == "Main"


def test_extracts_interface_generics(service, parser):
    source = """
    interface Repository<T> {}
    """

    result = service.extract_java_generics(parse_java(parser, source))
    generic = result["generics"][0]

    assert generic["location"] == "class"
    assert generic["declaration_name"] == "Repository"
    assert generic["parameters"][0]["name"] == "T"


def test_extracts_record_generics(service, parser):
    source = """
    record Box<T>(T value) {}
    """

    result = service.extract_java_generics(parse_java(parser, source))
    generic = result["generics"][0]

    assert generic["location"] == "class"
    assert generic["declaration_name"] == "Box"
    assert generic["parameters"][0]["name"] == "T"


def test_generic_declaration_line_numbers(service, parser):
    source = """
    class Repository<T> {}
    """

    result = service.extract_java_generics(parse_java(parser, source))
    generic = result["generics"][0]

    assert generic["start_line"] == 2
    assert generic["end_line"] == 2


def test_returns_empty_generics_when_none_exist(service, parser):
    source = """
    class Main {
        public void run() {}
    }
    """

    result = service.extract_java_generics(parse_java(parser, source))

    assert result["total_generic_declarations"] == 0
    assert result["generics"] == []


def test_rejects_invalid_generics_syntax_tree(service):
    with pytest.raises(TypeError, match="valid syntax tree"):
        service.extract_java_generics("not a syntax tree")


# --------------------------------------------------
# JAVA TYPE EXTRACTION TESTS
# --------------------------------------------------

def test_extracts_primitive_field_type(service, parser):
    source = """
    class Main {
        int count;
    }
    """

    result = service.extract_java_types(parse_java(parser, source))
    item = result["types"][0]

    assert item["location"] == "field"
    assert item["name"] == "count"
    assert item["parent_name"] == "Main"
    assert item["data_type"] == {"name": "int", "kind": "primitive"}


def test_extracts_reference_field_type(service, parser):
    source = """
    class Main {
        String name;
    }
    """

    result = service.extract_java_types(parse_java(parser, source))
    item = result["types"][0]

    assert item["data_type"] == {
        "name": "String",
        "kind": "reference"
    }


def test_extracts_multiple_field_types(service, parser):
    source = """
    class Main {
        int count, total;
        String name;
    }
    """

    result = service.extract_java_types(parse_java(parser, source))

    assert result["total_types"] == 3
    assert [item["name"] for item in result["types"]] == [
        "count", "total", "name"
    ]


def test_extracts_method_return_type(service, parser):
    source = """
    class Main {
        public int calculate() {
            return 10;
        }
    }
    """

    result = service.extract_java_types(parse_java(parser, source))
    item = next(item for item in result["types"] if item["location"] == "return")

    assert item["name"] == "calculate"
    assert item["parent_name"] == "Main"
    assert item["data_type"] == {"name": "int", "kind": "primitive"}


def test_extracts_void_return_type(service, parser):
    source = """
    class Main {
        public void run() {}
    }
    """

    result = service.extract_java_types(parse_java(parser, source))
    item = result["types"][0]

    assert item["location"] == "return"
    assert item["data_type"] == {"name": "void", "kind": "void"}


def test_extracts_method_parameter_type(service, parser):
    source = """
    class Main {
        public void run(String name, int count) {}
    }
    """

    result = service.extract_java_types(parse_java(parser, source))
    parameters = [
        item for item in result["types"]
        if item["location"] == "parameter"
    ]

    assert len(parameters) == 2
    assert parameters[0]["name"] == "name"
    assert parameters[0]["data_type"]["name"] == "String"
    assert parameters[1]["name"] == "count"
    assert parameters[1]["data_type"]["kind"] == "primitive"


def test_extracts_generic_field_type(service, parser):
    source = """
    import java.util.List;

    class Main {
        List<String> names;
    }
    """

    result = service.extract_java_types(parse_java(parser, source))
    item = result["types"][0]["data_type"]

    assert item["kind"] == "generic"
    assert item["base_type"]["name"] == "List"
    assert item["arguments"][0]["name"] == "String"


def test_extracts_array_field_type(service, parser):
    source = """
    class Main {
        int[] values;
    }
    """

    result = service.extract_java_types(parse_java(parser, source))
    item = result["types"][0]["data_type"]

    assert item["kind"] == "array"
    assert item["element_type"]["name"] == "int"
    assert item["element_type"]["kind"] == "primitive"


def test_extracts_nested_generic_type(service, parser):
    source = """
    import java.util.List;
    import java.util.Map;

    class Main {
        Map<String, List<Integer>> values;
    }
    """

    result = service.extract_java_types(parse_java(parser, source))
    item = result["types"][0]["data_type"]

    assert item["kind"] == "generic"
    assert item["base_type"]["name"] == "Map"
    assert len(item["arguments"]) == 2
    assert item["arguments"][1]["kind"] == "generic"
    assert item["arguments"][1]["base_type"]["name"] == "List"


def test_extracts_spread_parameter_type(service, parser):
    source = """
    class Main {
        public void run(String... values) {}
    }
    """

    result = service.extract_java_types(parse_java(parser, source))
    parameters = [
        item for item in result["types"]
        if item["location"] == "parameter"
    ]

    assert len(parameters) == 1
    assert parameters[0]["name"] == "values"


def test_type_extraction_line_numbers(service, parser):
    source = """
    class Main {
        int count;
    }
    """

    result = service.extract_java_types(parse_java(parser, source))
    item = result["types"][0]

    assert item["start_line"] == 3
    assert item["end_line"] == 3


def test_returns_empty_types_for_empty_class(service, parser):
    source = """
    class Main {}
    """

    result = service.extract_java_types(parse_java(parser, source))

    assert result["total_types"] == 0
    assert result["types"] == []


def test_rejects_invalid_type_syntax_tree(service):
    with pytest.raises(TypeError, match="valid syntax tree"):
        service.extract_java_types("not a syntax tree")



def test_extracts_class_superclass(service, parser):
    tree = parse_java(parser, """
        class Animal {}
        class Dog extends Animal {}
    """)

    result = service.extract_java_inheritance(tree)

    dog = next(item for item in result["inheritance"] if item["name"] == "Dog")

    assert dog["superclass"] == "Animal"
    assert dog["type"] == "class"


def test_extracts_class_implemented_interface(service, parser):
    tree = parse_java(parser, """
        interface Printable {}
        class Document implements Printable {}
    """)

    result = service.extract_java_inheritance(tree)

    document = next(
        item for item in result["inheritance"]
        if item["name"] == "Document"
    )

    assert document["implemented_interfaces"] == ["Printable"]


def test_extracts_multiple_implemented_interfaces(service, parser):
    tree = parse_java(parser, """
        interface Printable {}
        interface Serializable {}
        class Document implements Printable, Serializable {}
    """)

    result = service.extract_java_inheritance(tree)

    document = next(
        item for item in result["inheritance"]
        if item["name"] == "Document"
    )

    assert document["implemented_interfaces"] == [
        "Printable",
        "Serializable"
    ]


def test_extracts_interface_inheritance(service, parser):
    tree = parse_java(parser, """
        interface Animal {}
        interface Mammal extends Animal {}
    """)

    result = service.extract_java_inheritance(tree)

    mammal = next(
        item for item in result["inheritance"]
        if item["name"] == "Mammal"
    )

    assert mammal["type"] == "interface"
    assert mammal["extended_interfaces"] == ["Animal"]


def test_extracts_multiple_extended_interfaces(service, parser):
    tree = parse_java(parser, """
        interface Animal {}
        interface Pet {}
        interface DomesticAnimal extends Animal, Pet {}
    """)

    result = service.extract_java_inheritance(tree)

    domestic = next(
        item for item in result["inheritance"]
        if item["name"] == "DomesticAnimal"
    )

    assert domestic["extended_interfaces"] == ["Animal", "Pet"]


def test_class_without_inheritance_has_empty_relationships(service, parser):
    tree = parse_java(parser, "class Standalone {}")

    result = service.extract_java_inheritance(tree)

    standalone = result["inheritance"][0]

    assert standalone["superclass"] is None
    assert standalone["implemented_interfaces"] == []
    assert standalone["extended_interfaces"] == []


def test_extracts_combined_class_inheritance(service, parser):
    tree = parse_java(parser, """
        interface Printable {}
        interface Serializable {}
        class Document extends BaseDocument
            implements Printable, Serializable {}
    """)

    result = service.extract_java_inheritance(tree)

    document = next(
        item for item in result["inheritance"]
        if item["name"] == "Document"
    )

    assert document["superclass"] == "BaseDocument"
    assert document["implemented_interfaces"] == [
        "Printable",
        "Serializable"
    ]


def test_extracts_nested_class_inheritance(service, parser):
    tree = parse_java(parser, """
        class Outer {
            class Inner extends BaseInner {}
        }
    """)

    result = service.extract_java_inheritance(tree)

    inner = next(
        item for item in result["inheritance"]
        if item["name"] == "Inner"
    )

    assert inner["superclass"] == "BaseInner"


def test_returns_correct_inheritance_summary_counts(service, parser):
    tree = parse_java(parser, """
        class Animal {}
        class Dog extends Animal {}
        interface Printable {}
        interface Serializable {}
    """)

    result = service.extract_java_inheritance(tree)

    assert result["total_types"] == 4
    assert result["total_classes"] == 2
    assert result["total_interfaces"] == 2


def test_returns_empty_inheritance_for_empty_class(service, parser):
    tree = parse_java(parser, "class Empty {}")

    result = service.extract_java_inheritance(tree)

    assert result["total_types"] == 1
    assert result["inheritance"][0]["superclass"] is None


def test_inheritance_contains_line_numbers(service, parser):
    tree = parse_java(parser, """
class Animal {}
class Dog extends Animal {}
""")

    result = service.extract_java_inheritance(tree)

    dog = next(
        item for item in result["inheritance"]
        if item["name"] == "Dog"
    )

    assert dog["start_line"] == 3
    assert dog["end_line"] == 3


def test_rejects_invalid_inheritance_syntax_tree(service):
    with pytest.raises(TypeError, match="valid syntax tree"):
        service.extract_java_inheritance(None)



def test_extracts_unqualified_method_call(service, parser):
    tree = parse_java(parser, """
        class Example {
            void run() {
                calculate();
            }
        }
    """)

    result = service.extract_java_method_calls(tree)

    call = next(
        item for item in result["method_calls"]
        if item["method_name"] == "calculate"
    )

    assert call["receiver"] is None
    assert call["caller_method"] == "run"


def test_extracts_qualified_method_call(service, parser):
    tree = parse_java(parser, """
        class Example {
            void run() {
                service.process();
            }
        }
    """)

    result = service.extract_java_method_calls(tree)

    call = result["method_calls"][0]

    assert call["method_name"] == "process"
    assert call["receiver"] == "service"


def test_extracts_method_call_arguments(service, parser):
    tree = parse_java(parser, """
        class Example {
            void run() {
                calculate(10, "hello");
            }
        }
    """)

    result = service.extract_java_method_calls(tree)

    call = result["method_calls"][0]

    assert call["arguments"] == ["10", '"hello"']


def test_extracts_multiple_method_calls(service, parser):
    tree = parse_java(parser, """
        class Example {
            void run() {
                first();
                second();
                third();
            }
        }
    """)

    result = service.extract_java_method_calls(tree)

    assert result["total_method_calls"] == 3


def test_extracts_method_call_inside_caller_method(service, parser):
    tree = parse_java(parser, """
        class Example {
            void save() {
                repository.persist();
            }
        }
    """)

    result = service.extract_java_method_calls(tree)

    call = result["method_calls"][0]

    assert call["caller_method"] == "save"


def test_extracts_object_creation(service, parser):
    tree = parse_java(parser, """
        class Example {
            void run() {
                User user = new User();
            }
        }
    """)

    result = service.extract_java_method_calls(tree)

    assert result["total_object_creations"] == 1
    assert result["object_creations"][0]["class_name"] == "User"
    assert result["object_creations"][0]["caller_method"] == "run"


def test_extracts_object_creation_arguments(service, parser):
    tree = parse_java(parser, """
        class Example {
            void run() {
                User user = new User("Alex", 25);
            }
        }
    """)

    result = service.extract_java_method_calls(tree)

    creation = result["object_creations"][0]

    assert creation["class_name"] == "User"
    assert creation["arguments"] == ['"Alex"', "25"]


def test_extracts_multiple_object_creations(service, parser):
    tree = parse_java(parser, """
        class Example {
            void run() {
                User user = new User();
                Order order = new Order();
            }
        }
    """)

    result = service.extract_java_method_calls(tree)

    assert result["total_object_creations"] == 2


def test_extracts_this_constructor_invocation(service, parser):
    tree = parse_java(parser, """
        class Example {
            Example() {
                this(10);
            }

            Example(int value) {}
        }
    """)

    result = service.extract_java_method_calls(tree)

    invocation = next(
        item for item in result["constructor_invocations"]
        if item["invocation_type"] == "this"
    )

    assert invocation["arguments"] == ["10"]


def test_extracts_super_constructor_invocation(service, parser):
    tree = parse_java(parser, """
        class Parent {
            Parent(String name) {}
        }

        class Child extends Parent {
            Child() {
                super("Alex");
            }
        }
    """)

    result = service.extract_java_method_calls(tree)

    invocation = next(
        item for item in result["constructor_invocations"]
        if item["invocation_type"] == "super"
    )

    assert invocation["arguments"] == ['"Alex"']


def test_method_call_contains_line_numbers(service, parser):
    tree = parse_java(parser, """
class Example {
    void run() {
        process();
    }
}
""")

    result = service.extract_java_method_calls(tree)

    call = result["method_calls"][0]

    assert call["start_line"] == 4
    assert call["end_line"] == 4
def test_rejects_invalid_method_call_syntax_tree(service):
    with pytest.raises(TypeError, match="valid syntax tree"):
        service.extract_java_method_calls(None)


def test_extracts_single_parameter_lambda(service, parser):
    tree = parse_java(parser, """
        class Example {
            void run() {
                Function<Integer, Integer> fn = x -> x * 2;
            }
        }
    """)

    result = service.extract_java_lambdas(tree)

    assert result["total_lambdas"] == 1
    assert result["lambdas"][0]["parameters"] == ["x"]


def test_extracts_multiple_parameter_lambda(service, parser):
    tree = parse_java(parser, """
        class Example {
            void run() {
                BiFunction<Integer, Integer, Integer> fn =
                    (a, b) -> a + b;
            }
        }
    """)

    result = service.extract_java_lambdas(tree)

    assert result["lambdas"][0]["parameters"] == ["a", "b"]


def test_extracts_typed_lambda_parameters(service, parser):
    tree = parse_java(parser, """
        class Example {
            void run() {
                Function<String, Integer> fn =
                    (String value) -> value.length();
            }
        }
    """)

    result = service.extract_java_lambdas(tree)

    assert result["lambdas"][0]["parameters"] == ["String value"]


def test_extracts_expression_lambda_body(service, parser):
    tree = parse_java(parser, """
        class Example {
            void run() {
                Function<Integer, Integer> fn = x -> x * 2;
            }
        }
    """)

    result = service.extract_java_lambdas(tree)

    assert result["lambdas"][0]["body_type"] == "expression"
    assert result["lambdas"][0]["body_text"] == "x * 2"


def test_extracts_block_lambda_body(service, parser):
    tree = parse_java(parser, """
        class Example {
            void run() {
                Consumer<String> fn = value -> {
                    System.out.println(value);
                };
            }
        }
    """)

    result = service.extract_java_lambdas(tree)

    assert result["lambdas"][0]["body_type"] == "block"
    assert "System.out.println(value);" in result["lambdas"][0]["body_text"]


def test_extracts_lambda_parent_class(service, parser):
    tree = parse_java(parser, """
        class Example {
            void run() {
                Function<Integer, Integer> fn = x -> x + 1;
            }
        }
    """)

    result = service.extract_java_lambdas(tree)

    assert result["lambdas"][0]["parent_name"] == "Example"


def test_extracts_lambda_enclosing_method(service, parser):
    tree = parse_java(parser, """
        class Example {
            void calculate() {
                Function<Integer, Integer> fn = x -> x + 1;
            }
        }
    """)

    result = service.extract_java_lambdas(tree)

    assert result["lambdas"][0]["enclosing_method"] == "calculate"


def test_extracts_multiple_lambdas(service, parser):
    tree = parse_java(parser, """
        class Example {
            void run() {
                Function<Integer, Integer> first = x -> x + 1;
                Function<Integer, Integer> second = x -> x * 2;
            }
        }
    """)

    result = service.extract_java_lambdas(tree)

    assert result["total_lambdas"] == 2


def test_lambda_contains_line_numbers(service, parser):
    tree = parse_java(parser, """
class Example {
    void run() {
        Function<Integer, Integer> fn = x -> x * 2;
    }
}
""")

    result = service.extract_java_lambdas(tree)

    item = result["lambdas"][0]

    assert item["start_line"] == 4
    assert item["end_line"] == 4
    assert item["body_start_line"] == 4
    assert item["body_end_line"] == 4


def test_rejects_invalid_lambda_syntax_tree(service):
    with pytest.raises(TypeError, match="valid syntax tree"):
        service.extract_java_lambdas(None)


def test_extracts_static_or_instance_method_reference(service, parser):
    tree = parse_java(parser, """
class Example {
    void run() {
        Function<String, Integer> fn = String::length;
    }
}
""")

    result = service.extract_java_method_references(tree)

    assert result["total_method_references"] == 1
    reference = result["method_references"][0]

    assert reference["scope"] == "String"
    assert reference["reference_name"] == "length"
    assert reference["reference_type"] == "static_or_instance"


def test_extracts_object_method_reference(service, parser):
    tree = parse_java(parser, """
class Example {
    void run() {
        Consumer<String> fn = System.out::println;
    }
}
""")

    result = service.extract_java_method_references(tree)

    reference = result["method_references"][0]

    assert reference["scope"] == "System.out"
    assert reference["reference_name"] == "println"
    assert reference["reference_type"] == "instance_or_expression"


def test_extracts_constructor_reference(service, parser):
    tree = parse_java(parser, """
class Example {
    void run() {
        Supplier<List<String>> fn = ArrayList::new;
    }
}
""")

    result = service.extract_java_method_references(tree)

    reference = result["method_references"][0]

    assert reference["scope"] == "ArrayList"
    assert reference["reference_name"] == "new"
    assert reference["reference_type"] == "constructor"


def test_extracts_multiple_method_references(service, parser):
    tree = parse_java(parser, """
class Example {
    void run() {
        Function<String, Integer> first = String::length;
        Consumer<String> second = System.out::println;
        Supplier<List<String>> third = ArrayList::new;
    }
}
""")

    result = service.extract_java_method_references(tree)

    assert result["total_method_references"] == 3


def test_extracts_method_reference_parent_class(service, parser):
    tree = parse_java(parser, """
class Example {
    void run() {
        Function<String, Integer> fn = String::length;
    }
}
""")

    result = service.extract_java_method_references(tree)

    assert result["method_references"][0]["parent_name"] == "Example"


def test_extracts_method_reference_enclosing_method(service, parser):
    tree = parse_java(parser, """
class Example {
    void calculate() {
        Function<String, Integer> fn = String::length;
    }
}
""")

    result = service.extract_java_method_references(tree)

    assert (
        result["method_references"][0]["enclosing_method"]
        == "calculate"
    )


def test_extracts_method_reference_inside_nested_class(service, parser):
    tree = parse_java(parser, """
class Outer {
    class Inner {
        void run() {
            Function<String, Integer> fn = String::length;
        }
    }
}
""")

    result = service.extract_java_method_references(tree)

    assert result["method_references"][0]["parent_name"] == "Inner"
    assert result["method_references"][0]["enclosing_method"] == "run"



def test_method_reference_contains_line_numbers(service, parser):
    tree = parse_java(parser, """
class Example {
    void run() {
        Function<String, Integer> fn = String::length;
    }
}
""")

    result = service.extract_java_method_references(tree)

    reference = result["method_references"][0]

    assert reference["start_line"] == 4
    assert reference["end_line"] == 4


def test_returns_empty_method_references_when_none_exist(service, parser):
    tree = parse_java(parser, """
class Example {
    void run() {
        System.out.println("Hello");
    }
}
""")

    result = service.extract_java_method_references(tree)

    assert result["total_method_references"] == 0
    assert result["method_references"] == []


def test_rejects_invalid_method_reference_syntax_tree(service):
    with pytest.raises(TypeError, match="valid syntax tree"):
        service.extract_java_method_references(None)


def test_extracts_switch_expression_selector(service, parser):
    source = """
class Example {
    int classify(int value) {
        return switch (value) {
            case 1 -> 10;
            default -> 0;
        };
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_java_switch_expressions(tree, source)

    assert result["total_switch_expressions"] == 1
    assert result["switch_expressions"][0]["selector"] == "value"


def test_extracts_switch_expression_rules(service, parser):
    source = """
class Example {
    int classify(int value) {
        return switch (value) {
            case 1 -> 10;
            case 2 -> 20;
            default -> 0;
        };
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_java_switch_expressions(tree, source)

    switch = result["switch_expressions"][0]

    assert switch["total_rules"] == 3
    assert len(switch["rules"]) == 3


def test_extracts_switch_expression_case_labels(service, parser):
    source = """
class Example {
    int classify(int value) {
        return switch (value) {
            case 1 -> 10;
            case 2 -> 20;
            default -> 0;
        };
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_java_switch_expressions(tree, source)

    labels = [
        rule["label"]
        for rule in result["switch_expressions"][0]["rules"]
    ]

    assert labels == ["case 1", "case 2", "default"]


def test_identifies_default_switch_rule(service, parser):
    source = """
class Example {
    int classify(int value) {
        return switch (value) {
            case 1 -> 10;
            default -> 0;
        };
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_java_switch_expressions(tree, source)

    rules = result["switch_expressions"][0]["rules"]

    assert rules[0]["is_default"] is False
    assert rules[1]["is_default"] is True


def test_extracts_switch_expression_result(service, parser):
    source = """
class Example {
    String classify(int value) {
        return switch (value) {
            case 1 -> "one";
            default -> "other";
        };
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_java_switch_expressions(tree, source)

    rules = result["switch_expressions"][0]["rules"]

    assert '"one"' in rules[0]["result"]
    assert '"other"' in rules[1]["result"]


def test_extracts_block_switch_rule(service, parser):
    source = """
class Example {
    String classify(int value) {
        return switch (value) {
            case 1 -> {
                yield "one";
            }
            default -> "other";
        };
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_java_switch_expressions(tree, source)

    rule = result["switch_expressions"][0]["rules"][0]

    assert rule["body_type"] == "block"
    assert "yield" in rule["result"]


def test_extracts_yield_expression(service, parser):
    source = """
class Example {
    String classify(int value) {
        return switch (value) {
            case 1 -> {
                yield "one";
            }
            default -> "other";
        };
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_java_switch_expressions(tree, source)

    rule = result["switch_expressions"][0]["rules"][0]

    assert rule["yield_expression"] == 'yield "one"'


def test_extracts_multiple_switch_expressions(service, parser):
    source = """
class Example {
    int first(int value) {
        return switch (value) {
            case 1 -> 10;
            default -> 0;
        };
    }

    int second(int value) {
        return switch (value) {
            case 2 -> 20;
            default -> 0;
        };
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_java_switch_expressions(tree, source)

    assert result["total_switch_expressions"] == 2


def test_switch_expression_contains_line_numbers(service, parser):
    source = """class Example {
    int classify(int value) {
        return switch (value) {
            case 1 -> 10;
            default -> 0;
        };
    }
}"""
    tree = parse_java(parser, source)
    result = service.extract_java_switch_expressions(tree, source)

    switch = result["switch_expressions"][0]

    assert switch["start_line"] == 3
    assert switch["end_line"] == 6


def test_returns_empty_switch_expressions_when_none_exist(service, parser):
    source = """
class Example {
    int calculate(int value) {
        return value * 2;
    }
}
"""
    tree = parse_java(parser, source)
    result = service.extract_java_switch_expressions(tree, source)

    assert result["total_switch_expressions"] == 0
    assert result["switch_expressions"] == []

 
def test_extracts_switch_statement_selector(service, parser):
    tree = parse_java(parser, """
class Example {
    void run(int value) {
        switch (value) {
            case 1:
                break;
        }
    }
}
""")

    result = service.extract_java_switch_statements(
        tree, """
class Example {
    void run(int value) {
        switch (value) {
            case 1:
                break;
        }
    }
}
"""
    )

    assert result["total_switch_statements"] == 1
    assert result["switch_statements"][0]["selector"] == "value"


def test_extracts_switch_statement_groups(service, parser):
    source = """
class Example {
    void run(int value) {
        switch (value) {
            case 1:
                break;
            case 2:
                break;
            default:
                break;
        }
    }
}
"""
    tree = parse_java(parser, source)

    result = service.extract_java_switch_statements(tree, source)

    switch = result["switch_statements"][0]

    assert switch["total_groups"] == 3
    assert len(switch["groups"]) == 3


def test_extracts_switch_case_labels(service, parser):
    source = """
class Example {
    void run(int value) {
        switch (value) {
            case 1:
                break;
            case 2:
                break;
            default:
                break;
        }
    }
}
"""
    tree = parse_java(parser, source)

    result = service.extract_java_switch_statements(tree, source)

    groups = result["switch_statements"][0]["groups"]

    assert groups[0]["labels"] == ["case 1"]
    assert groups[1]["labels"] == ["case 2"]
    assert groups[2]["labels"] == ["default"]


def test_identifies_default_switch_group(service, parser):
    source = """
class Example {
    void run(int value) {
        switch (value) {
            case 1:
                break;
            default:
                break;
        }
    }
}
"""
    tree = parse_java(parser, source)

    result = service.extract_java_switch_statements(tree, source)

    groups = result["switch_statements"][0]["groups"]

    assert groups[0]["labels"] == ["case 1"]
    assert groups[1]["labels"] == ["default"]


def test_detects_break_statement(service, parser):
    source = """
class Example {
    void run(int value) {
        switch (value) {
            case 1:
                System.out.println(value);
                break;
        }
    }
}
"""
    tree = parse_java(parser, source)

    result = service.extract_java_switch_statements(tree, source)

    group = result["switch_statements"][0]["groups"][0]

    assert group["has_break"] is True
    assert any(
        statement["type"] == "break_statement"
        for statement in group["statements"]
    )


def test_detects_switch_fall_through(service, parser):
    source = """
class Example {
    void run(int value) {
        switch (value) {
            case 1:
                System.out.println("one");
            case 2:
                break;
        }
    }
}
"""
    tree = parse_java(parser, source)

    result = service.extract_java_switch_statements(tree, source)

    groups = result["switch_statements"][0]["groups"]

    assert groups[0]["falls_through"] is True
    assert groups[1]["falls_through"] is False


def test_groups_consecutive_switch_labels(service, parser):
    source = """
class Example {
    void run(int value) {
        switch (value) {
            case 1:
            case 2:
                break;
            default:
                break;
        }
    }
}
"""
    tree = parse_java(parser, source)

    result = service.extract_java_switch_statements(tree, source)

    groups = result["switch_statements"][0]["groups"]

    assert groups[0]["labels"] == ["case 1", "case 2"]
    assert groups[0]["has_break"] is True
    assert groups[1]["labels"] == ["default"]


def test_extracts_switch_statement_line_numbers(service, parser):
    source = """class Example {
    void run(int value) {
        switch (value) {
            case 1:
                break;
        }
    }
}"""
    tree = parse_java(parser, source)

    result = service.extract_java_switch_statements(tree, source)

    switch = result["switch_statements"][0]

    assert switch["start_line"] == 3
    assert switch["end_line"] == 6


def test_extracts_multiple_switch_statements(service, parser):
    source = """
class Example {
    void run(int first, int second) {
        switch (first) {
            case 1:
                break;
        }

        switch (second) {
            case 2:
                break;
        }
    }
}
"""
    tree = parse_java(parser, source)

    result = service.extract_java_switch_statements(tree, source)

    assert result["total_switch_statements"] == 2
    assert result["switch_statements"][0]["selector"] == "first"
    assert result["switch_statements"][1]["selector"] == "second"


def test_returns_empty_switch_statements_when_none_exist(service, parser):
    source = """
class Example {
    void run() {
        System.out.println("Hello");
    }
}
"""
    tree = parse_java(parser, source)

    result = service.extract_java_switch_statements(tree, source)

    assert result["total_switch_statements"] == 0
    assert result["switch_statements"] == []
