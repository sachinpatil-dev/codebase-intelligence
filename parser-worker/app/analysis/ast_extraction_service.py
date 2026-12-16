
from typing import Any

from tree_sitter import Node, Tree


class ASTExtractionService:

    DECLARATION_TYPES = {
        "class_declaration": "class",
        "interface_declaration": "interface",
        "enum_declaration": "enum",
        "record_declaration": "record",
        "annotation_type_declaration": "annotation",
    }

    MODIFIER_TYPES = {
        "public",
        "private",
        "protected",
        "static",
        "final",
        "abstract",
        "synchronized",
        "native",
        "strictfp",
        "default",
        "transient",
        "volatile",
        "sealed",
        "non-sealed",
    }

    METHOD_TYPES = {
        "method_declaration",
        "constructor_declaration",
    }

    # --------------------------------------------------
    # JAVA DECLARATION EXTRACTION
    # --------------------------------------------------

    def extract_java_declarations(
        self,
        syntax_tree: Tree
    ) -> dict[str, Any]:

        if not isinstance(syntax_tree, Tree):
            raise TypeError("A valid syntax tree is required")

        declarations = []

        self._visit_node(
            syntax_tree.root_node,
            declarations,
            None
        )

        return {
            "total_declarations": len(declarations),
            "total_classes": sum(
                item["type"] == "class" for item in declarations
            ),
            "total_interfaces": sum(
                item["type"] == "interface" for item in declarations
            ),
            "total_enums": sum(
                item["type"] == "enum" for item in declarations
            ),
            "total_records": sum(
                item["type"] == "record" for item in declarations
            ),
            "total_annotations": sum(
                item["type"] == "annotation" for item in declarations
            ),
            "declarations": declarations
        }

    def _visit_node(
        self,
        node: Node,
        declarations: list,
        parent_name: str | None
    ) -> None:

        current_parent = parent_name

        declaration_type = self.DECLARATION_TYPES.get(node.type)

        if declaration_type:

            name_node = node.child_by_field_name("name")

            if name_node is not None:

                name = name_node.text.decode("utf-8")

                declarations.append({
                    "name": name,
                    "type": declaration_type,
                    "start_line": node.start_point.row + 1,
                    "end_line": node.end_point.row + 1,
                    "parent_name": parent_name
                })

                current_parent = name

        for child in node.children:
            self._visit_node(
                child,
                declarations,
                current_parent
            )

    # --------------------------------------------------
    # JAVA METHOD AND CONSTRUCTOR EXTRACTION
    # --------------------------------------------------

    def extract_java_methods(
        self,
        syntax_tree: Tree
    ) -> dict[str, Any]:

        if not isinstance(syntax_tree, Tree):
            raise TypeError("A valid syntax tree is required")

        methods = []

        self._visit_methods(
            syntax_tree.root_node,
            methods,
            None
        )

        return {
            "total_methods": sum(
                item["type"] == "method" for item in methods
            ),
            "total_constructors": sum(
                item["type"] == "constructor" for item in methods
            ),
            "methods": methods
        }














    def _visit_methods(
        self,
        node: Node,
        methods: list,
        parent_name: str | None
    ) -> None:

        current_parent = parent_name

        if node.type in self.DECLARATION_TYPES:
            name_node = node.child_by_field_name("name")

            if name_node is not None:
                current_parent = name_node.text.decode("utf-8")

        if node.type in self.METHOD_TYPES:
            name_node = node.child_by_field_name("name")

            if name_node is not None:
                parameters_node = node.child_by_field_name("parameters")
                body_node = node.child_by_field_name("body")
                type_node = node.child_by_field_name("type")

                modifiers = self._extract_modifiers(node)

                is_constructor = (
                    node.type == "constructor_declaration"
                )

                access_modifier = next(
                    (
                        modifier
                        for modifier in modifiers
                        if modifier in {
                            "public",
                            "private",
                            "protected"
                        }
                    ),
                    (
                        "public"
                        if self._is_interface_method(node)
                        else "package-private"
                    )
                )

                methods.append({
                    "name": name_node.text.decode("utf-8"),
                    "type": (
                        "constructor"
                        if is_constructor
                        else "method"
                    ),
                    "parent_name": current_parent,
                    "return_type": (
                        None
                        if is_constructor or type_node is None
                        else type_node.text.decode("utf-8")
                    ),
                    "parameters": self._extract_parameters(
                        parameters_node
                    ),
                    "modifiers": modifiers,
                    "access_modifier": access_modifier,
                    "is_static": "static" in modifiers,
                    "is_abstract": (
                        "abstract" in modifiers
                        or body_node is None
                    ),
                    "has_body": body_node is not None,
                    "start_line": node.start_point.row + 1,
                    "end_line": node.end_point.row + 1
                })

        anonymous_class_body = None

        if node.type == "object_creation_expression":
            anonymous_class_body = next(
                (
                    child
                    for child in node.named_children
                    if child.type == "class_body"
                ),
                None
            )

        for child in node.children:
            child_parent = current_parent

            if (
                anonymous_class_body is not None
                and child.id == anonymous_class_body.id
            ):
                anonymous_line = node.start_point.row + 1

                child_parent = (
                    f"{current_parent}$anonymous@{anonymous_line}"
                    if current_parent
                    else f"$anonymous@{anonymous_line}"
                )

            self._visit_methods(
                child,
                methods,
                child_parent
            )


    # --------------------------------------------------
    # JAVA FIELD EXTRACTION
    # --------------------------------------------------

    def extract_java_fields(
        self,
        syntax_tree: Tree
    ) -> dict[str, Any]:

        if not isinstance(syntax_tree, Tree):
            raise TypeError("A valid syntax tree is required")

        fields = []

        self._visit_fields(
            syntax_tree.root_node,
            fields,
            None
        )

        return {
            "total_fields": len(fields),
            "fields": fields
        }

    def _visit_fields(
        self,
        node: Node,
        fields: list,
        parent_name: str | None
    ) -> None:

        current_parent = parent_name

        if node.type in self.DECLARATION_TYPES:

            name_node = node.child_by_field_name("name")

            if name_node is not None:
                current_parent = name_node.text.decode("utf-8")

        if node.type == "field_declaration":

            modifiers = self._extract_modifiers(node)

            type_node = node.child_by_field_name("type")

            declaration_type = (
                type_node.text.decode("utf-8")
                if type_node is not None
                else None
            )

            declarator_node = node.child_by_field_name("declarator")

            if declarator_node is not None:

                if declarator_node.type == "variable_declarator":
                    declarators = [declarator_node]
                else:
                    declarators = [
                        child
                        for child in declarator_node.named_children
                        if child.type == "variable_declarator"
                    ]

                for variable in declarators:

                    name_node = variable.child_by_field_name("name")

                    if name_node is None:
                        continue

                    fields.append({
                        "name": name_node.text.decode("utf-8"),
                        "data_type": declaration_type,
                        "parent_name": current_parent,
                        "modifiers": modifiers,
                        "access_modifier": next(
                            (
                                modifier
                                for modifier in modifiers
                                if modifier in {
                                    "public",
                                    "private",
                                    "protected"
                                }
                            ),
                            "package-private"
                        ),
                        "is_static": "static" in modifiers,
                        "is_final": "final" in modifiers,
                        "start_line": variable.start_point.row + 1,
                        "end_line": variable.end_point.row + 1
                    })

        for child in node.children:
            self._visit_fields(
                child,
                fields,
                current_parent
            )

    # --------------------------------------------------
    # JAVA PACKAGE AND IMPORT EXTRACTION
    # --------------------------------------------------

    def extract_java_imports(
        self,
        syntax_tree: Tree
    ) -> dict[str, Any]:

        if not isinstance(syntax_tree, Tree):
            raise TypeError("A valid syntax tree is required")

        package_name = None
        imports = []

        root_node = syntax_tree.root_node

        for node in root_node.named_children:

            if node.type == "package_declaration":

                package_text = node.text.decode("utf-8").strip()

                package_name = (
                    package_text
                    .removeprefix("package")
                    .removesuffix(";")
                    .strip()
                )

            elif node.type == "import_declaration":

                import_text = node.text.decode("utf-8").strip()

                import_body = (
                    import_text
                    .removeprefix("import")
                    .removesuffix(";")
                    .strip()
                )

                is_static = import_body.startswith("static ")

                if is_static:
                    import_body = (
                        import_body.removeprefix("static").strip()
                    )

                imports.append({
                    "import_path": import_body,
                    "is_static": is_static,
                    "is_wildcard": import_body.endswith(".*")
                })

        return {
            "package_name": package_name,
            "total_imports": len(imports),
            "imports": imports
        }

    # --------------------------------------------------
    # COMMON AST UTILITIES
    # --------------------------------------------------

    def _extract_modifiers(self, node: Node) -> list[str]:

        modifiers = []

        for child in node.children:

            if child.type != "modifiers":
                continue

            for modifier in child.children:

                modifier_text = modifier.text.decode("utf-8").strip()

                if modifier_text in self.MODIFIER_TYPES:
                    modifiers.append(modifier_text)

                elif modifier.is_named:
                    if modifier.type in self.MODIFIER_TYPES:
                        modifiers.append(modifier.type)

            break

        return modifiers

    def _extract_parameters(
        self,
        parameters_node: Node | None
    ) -> list[str]:

        parameters = []

        if parameters_node is None:
            return parameters

        parameter_types = {
            "formal_parameter",
            "spread_parameter",
            "receiver_parameter",
        }

        for parameter in parameters_node.named_children:

            if parameter.type in parameter_types:
                parameters.append(
                    parameter.text.decode("utf-8")
                )

        return parameters

    # --------------------------------------------------
    # INTERFACE METHOD VISIBILITY
    # --------------------------------------------------

    def _is_interface_method(self, method_node: Node) -> bool:

        parent = method_node.parent

        while parent is not None:

            if parent.type == "interface_declaration":
                return True

            if parent.type in self.DECLARATION_TYPES:
                return False

            parent = parent.parent

        return False

    # --------------------------------------------------
    # JAVA INHERITANCE EXTRACTION
    # --------------------------------------------------

    def extract_java_inheritance(
        self,
        syntax_tree: Tree
    ) -> dict[str, Any]:

        if not isinstance(syntax_tree, Tree):
            raise TypeError("A valid syntax tree is required")

        inheritance = []

        self._visit_inheritance(
            syntax_tree.root_node,
            inheritance
        )

        return {
            "total_types": len(inheritance),
            "total_classes": sum(
                item["type"] == "class"
                for item in inheritance
            ),
            "total_interfaces": sum(
                item["type"] == "interface"
                for item in inheritance
            ),
            "inheritance": inheritance
        }

    def _visit_inheritance(
        self,
        node: Node,
        inheritance: list
    ) -> None:

        if node.type in {
            "class_declaration",
            "interface_declaration"
        }:

            name_node = node.child_by_field_name("name")

            if name_node is not None:

                type_name = name_node.text.decode("utf-8")

                superclass = None
                implemented_interfaces = []
                extended_interfaces = []

                for child in node.named_children:

                    if child.type == "superclass":

                        type_node = next(
                            (
                                item
                                for item in child.named_children
                                if item.type not in {
                                    "type_arguments"
                                }
                            ),
                            None
                        )

                        if type_node is not None:
                            superclass = type_node.text.decode("utf-8")

                    elif child.type == "super_interfaces":

                        type_list = next(
                            (
                                item
                                for item in child.named_children
                                if item.type == "type_list"
                            ),
                            None
                        )

                        if type_list is not None:
                            implemented_interfaces = [
                                item.text.decode("utf-8")
                                for item in type_list.named_children
                            ]

                    elif child.type == "extends_interfaces":

                        type_list = next(
                            (
                                item
                                for item in child.named_children
                                if item.type == "type_list"
                            ),
                            None
                        )

                        if type_list is not None:
                            extended_interfaces = [
                                item.text.decode("utf-8")
                                for item in type_list.named_children
                            ]

                is_interface = (
                    node.type == "interface_declaration"
                )

                inheritance.append({
                    "name": type_name,
                    "type": (
                        "interface"
                        if is_interface
                        else "class"
                    ),
                    "superclass": superclass,
                    "implemented_interfaces": (
                        implemented_interfaces
                    ),
                    "extended_interfaces": (
                        extended_interfaces
                    ),
                    "start_line": node.start_point.row + 1,
                    "end_line": node.end_point.row + 1
                })

        for child in node.named_children:
            self._visit_inheritance(
                child,
                inheritance
            )

    # --------------------------------------------------
    # JAVA ANNOTATION EXTRACTION
    # --------------------------------------------------

    def extract_java_annotations(
        self,
        syntax_tree: Tree
    ) -> dict[str, Any]:

        if not isinstance(syntax_tree, Tree):
            raise TypeError("A valid syntax tree is required")

        annotations = []

        self._visit_annotations(
            syntax_tree.root_node,
            annotations,
            None
        )

        return {
            "total_annotations": len(annotations),
            "total_marker_annotations": sum(
                item["kind"] == "marker" for item in annotations
            ),
            "total_normal_annotations": sum(
                item["kind"] == "normal" for item in annotations
            ),
            "annotations": annotations
        }


    def _visit_annotations(
        self,
        node: Node,
        annotations: list,
        parent_name: str | None
    ) -> None:

        current_parent = parent_name

        if node.type in self.DECLARATION_TYPES:
            name_node = node.child_by_field_name("name")

            if name_node is not None:
                current_parent = name_node.text.decode("utf-8")

        target_node = None

        if node.type in self.DECLARATION_TYPES:
            target_node = node.child_by_field_name("name")

        elif node.type in self.METHOD_TYPES:
            target_node = node.child_by_field_name("name")

        elif node.type in {"formal_parameter", "spread_parameter"}:
            target_node = node.child_by_field_name("name")

        elif node.type == "field_declaration":
            declarator = node.child_by_field_name("declarator")

            if declarator is not None:
                target_node = declarator.child_by_field_name("name")

        if node.type in self.DECLARATION_TYPES or node.type in {
            "field_declaration",
            "method_declaration",
            "constructor_declaration",
            "formal_parameter",
            "spread_parameter",
        }:

            location = (
    "class"
    if node.type in self.DECLARATION_TYPES
    else "field"
    if node.type == "field_declaration"
    else "constructor"
    if node.type == "constructor_declaration"
    else "method"
    if node.type == "method_declaration"
    else "parameter"
)
            for child in node.children:

                if child.type != "modifiers":
                    continue

                for modifier in child.named_children:

                    if modifier.type not in {
                        "marker_annotation",
                        "annotation",
                    }:
                        continue

                    name_node = modifier.child_by_field_name("name")

                    if name_node is None:
                        name_node = next(
                            (
                                item
                                for item in modifier.named_children
                                if item.type in {
                                    "identifier",
                                    "scoped_identifier",
                                }
                            ),
                            None
                        )

                    if name_node is None:
                        continue

                    arguments_node = next(
                        (
                            item
                            for item in modifier.named_children
                            if item.type == "annotation_argument_list"
                        ),
                        None
                    )

                    arguments = []
                    named_arguments = {}

                    if arguments_node is not None:
                        for argument in arguments_node.named_children:

                            argument_text = argument.text.decode("utf-8")
                            arguments.append(argument_text)

                            if argument.type == "element_value_pair":
                                key_node = argument.child_by_field_name("key")
                                value_node = argument.child_by_field_name("value")

                                if key_node is None or value_node is None:
                                    children = argument.named_children

                                    if len(children) >= 2:
                                        key_node = children[0]
                                        value_node = children[1]

                                if key_node is not None and value_node is not None:
                                    named_arguments[
                                        key_node.text.decode("utf-8")
                                    ] = value_node.text.decode("utf-8")

                    structured_values = self._extract_annotation_values(
                        modifier
                    )

                    annotations.append({
                        "name": name_node.text.decode("utf-8"),
                        "kind": (
                            "marker"
                            if modifier.type == "marker_annotation"
                            else "normal"
                        ),
                        "location": location,
                        "parent_name": current_parent,
                        "target_name": (
                            target_node.text.decode("utf-8")
                            if target_node is not None
                            else None
                        ),
                        "arguments": arguments,
                        "argument_count": len(arguments),
                        "named_arguments": named_arguments,
                        "nested_annotations": structured_values[
                            "nested_annotations"
                        ],
                        "array_arguments": structured_values[
                            "array_arguments"
                        ],
                        "start_line": modifier.start_point.row + 1,
                        "end_line": modifier.end_point.row + 1
                    })

                break

        for child in node.children:
            self._visit_annotations(
                child,
                annotations,
                current_parent
            )

    def _extract_annotation_values(
        self,
        node: Node
    ) -> dict[str, Any]:

        nested_annotations = []
        array_arguments = []

        def visit(current: Node, inside_nested: bool = False) -> None:

            if current.type == "annotation":

                name_node = current.child_by_field_name("name")

                if name_node is None:
                    name_node = next(
                        (
                            child
                            for child in current.named_children
                            if child.type in {
                                "identifier",
                                "scoped_identifier",
                            }
                        ),
                        None
                    )

                if name_node is not None and inside_nested:
                    nested_annotations.append({
                        "name": name_node.text.decode("utf-8"),
                        "arguments": [
                            child.text.decode("utf-8")
                            for child in current.named_children
                            if child.type == "annotation_argument_list"
                        ],
                        "start_line": current.start_point.row + 1,
                        "end_line": current.end_point.row + 1
                    })

                for child in current.named_children:
                    visit(child, True)

                return

            if current.type == "element_value_array_initializer":

                values = [
                    child.text.decode("utf-8")
                    for child in current.named_children
                ]

                array_arguments.append({
                    "values": values,
                    "value_count": len(values),
                    "start_line": current.start_point.row + 1,
                    "end_line": current.end_point.row + 1
                })

            for child in current.named_children:
                visit(child, inside_nested)

        visit(node)

        return {
            "nested_annotations": nested_annotations,
            "array_arguments": array_arguments
        }
    # --------------------------------------------------

    # JAVA GENERICS EXTRACTION
    # --------------------------------------------------

    def extract_java_generics(
        self,
        syntax_tree: Tree
    ) -> dict[str, Any]:

        if not isinstance(syntax_tree, Tree):
            raise TypeError("A valid syntax tree is required")

        generics = []

        self._visit_generics(
            syntax_tree.root_node,
            generics,
            None
        )

        return {
            "total_generic_declarations": len(generics),
            "total_class_generics": sum(
                item["location"] == "class"
                for item in generics
            ),
            "total_method_generics": sum(
                item["location"] == "method"
                for item in generics
            ),
            "generics": generics
        }

    def _visit_generics(
        self,
        node: Node,
        generics: list,
        parent_name: str | None
    ) -> None:

        current_parent = parent_name

        if node.type in self.DECLARATION_TYPES:

            name_node = node.child_by_field_name("name")

            if name_node is not None:
                current_parent = name_node.text.decode("utf-8")

        if node.type in {
            "class_declaration",
            "interface_declaration",
            "record_declaration",
            "method_declaration",
            "constructor_declaration",
        }:

            type_parameters_node = next(
                (
                    child
                    for child in node.named_children
                    if child.type == "type_parameters"
                ),
                None
            )

            if type_parameters_node is not None:

                location = (
                    "method"
                    if node.type in self.METHOD_TYPES
                    else "class"
                )

                declaration_name_node = node.child_by_field_name("name")

                declaration_name = (
                    declaration_name_node.text.decode("utf-8")
                    if declaration_name_node is not None
                    else None
                )

                parameters = []

                for parameter in type_parameters_node.named_children:

                    if parameter.type != "type_parameter":
                        continue

                    name_node = next(
                        (
                            child
                            for child in parameter.named_children
                            if child.type == "type_identifier"
                        ),
                        None
                    )

                    bound_node = next(
                        (
                            child
                            for child in parameter.named_children
                            if child.type == "type_bound"
                        ),
                        None
                    )

                    parameters.append({
                        "name": (
                            name_node.text.decode("utf-8")
                            if name_node is not None
                            else None
                        ),
                        "bounds": (
                            [
                                child.text.decode("utf-8")
                                for child in bound_node.named_children
                            ]
                            if bound_node is not None
                            else []
                        )
                    })

                generics.append({
                    "location": location,
                    "declaration_name": declaration_name,
                    "parent_name": current_parent,
                    "parameters": parameters,
                    "start_line": type_parameters_node.start_point.row + 1,
                    "end_line": type_parameters_node.end_point.row + 1
                })

        for child in node.named_children:
            self._visit_generics(
                child,
                generics,
                current_parent
            )

    # --------------------------------------------------
    # JAVA TYPE EXTRACTION
    # --------------------------------------------------

    def extract_java_types(
        self,
        syntax_tree: Tree
    ) -> dict[str, Any]:

        if not isinstance(syntax_tree, Tree):
            raise TypeError("A valid syntax tree is required")

        types = []

        self._visit_types(
            syntax_tree.root_node,
            types,
            None
        )

        return {
            "total_types": len(types),
            "types": types
        }

    def _visit_types(
        self,
        node: Node,
        types: list,
        parent_name: str | None
    ) -> None:

        current_parent = parent_name

        if node.type in self.DECLARATION_TYPES:

            name_node = node.child_by_field_name("name")

            if name_node is not None:
                current_parent = name_node.text.decode("utf-8")

        if node.type == "field_declaration":

            type_node = node.child_by_field_name("type")

            if type_node is not None:

                declarator_node = node.child_by_field_name("declarator")

                if declarator_node is not None:

                    declarators = (
                        [declarator_node]
                        if declarator_node.type == "variable_declarator"
                        else [
                            child
                            for child in declarator_node.named_children
                            if child.type == "variable_declarator"
                        ]
                    )

                    for variable in declarators:

                        name_node = variable.child_by_field_name("name")

                        types.append({
                            "location": "field",
                            "name": (
                                name_node.text.decode("utf-8")
                                if name_node is not None
                                else None
                            ),
                            "parent_name": current_parent,
                            "data_type": self._get_type_details(type_node),
                            "start_line": type_node.start_point.row + 1,
                            "end_line": type_node.end_point.row + 1
                        })

        elif node.type in self.METHOD_TYPES:

            name_node = node.child_by_field_name("name")
            return_type_node = node.child_by_field_name("type")

            if return_type_node is not None:

                types.append({
                    "location": "return",
                    "name": (
                        name_node.text.decode("utf-8")
                        if name_node is not None
                        else None
                    ),
                    "parent_name": current_parent,
                    "data_type": self._get_type_details(return_type_node),
                    "start_line": return_type_node.start_point.row + 1,
                    "end_line": return_type_node.end_point.row + 1
                })

        elif node.type in {
            "formal_parameter",
            "spread_parameter",
            "receiver_parameter",
        }:

            type_node = node.child_by_field_name("type")

            if type_node is not None:

                name_node = node.child_by_field_name("name")

                types.append({
                    "location": "parameter",
                    "name": (
                        name_node.text.decode("utf-8")
                        if name_node is not None
                        else None
                    ),
                    "parent_name": current_parent,
                    "data_type": self._get_type_details(type_node),
                    "start_line": type_node.start_point.row + 1,
                    "end_line": type_node.end_point.row + 1
                })

        for child in node.named_children:
            self._visit_types(
                child,
                types,
                current_parent
            )

    def _get_type_details(
        self,
        type_node: Node
    ) -> dict[str, Any]:

        type_name = type_node.text.decode("utf-8")

        generic_arguments = []

        if type_node.type == "generic_type":

            arguments_node = next(
                (
                    child
                    for child in type_node.named_children
                    if child.type == "type_arguments"
                ),
                None
            )

            if arguments_node is not None:

                generic_arguments = [
                    self._get_type_details(child)
                    for child in arguments_node.named_children
                ]

        if type_node.type == "array_type":

            element_type = (
                self._get_type_details(type_node.named_children[0])
                if type_node.named_children
                else None
            )

            return {
                "name": type_name,
                "kind": "array",
                "element_type": element_type
            }

        if type_node.type == "generic_type":

            base_type = (
                self._get_type_details(type_node.named_children[0])
                if type_node.named_children
                else None
            )

            return {
                "name": type_name,
                "kind": "generic",
                "base_type": base_type,
                "arguments": generic_arguments
            }

        if type_node.type == "void_type":
            kind = "void"

        elif type_node.type in {
            "integral_type",
            "floating_point_type",
            "boolean_type",
        }:
            kind = "primitive"

        else:
            kind = "reference"

        return {
            "name": type_name,
            "kind": kind
        }

    # --------------------------------------------------
    # JAVA METHOD CALL, OBJECT CREATION AND CONSTRUCTOR
    # INVOCATION EXTRACTION
    # --------------------------------------------------

    def extract_java_method_calls(
        self,
        syntax_tree: Tree
    ) -> dict[str, Any]:

        if not isinstance(syntax_tree, Tree):
            raise TypeError("A valid syntax tree is required")

        method_calls = []
        object_creations = []
        constructor_invocations = []

        self._visit_method_calls(
            syntax_tree.root_node,
            method_calls,
            object_creations,
            constructor_invocations,
            None
        )

        return {
            "total_method_calls": len(method_calls),
            "total_object_creations": len(object_creations),
            "total_constructor_invocations": len(constructor_invocations),
            "method_calls": method_calls,
            "object_creations": object_creations,
            "constructor_invocations": constructor_invocations
        }

    def _visit_method_calls(
        self,
        node: Node,
        method_calls: list,
        object_creations: list,
        constructor_invocations: list,
        parent_method: str | None
    ) -> None:

        current_method = parent_method

        if node.type in self.METHOD_TYPES:

            name_node = node.child_by_field_name("name")

            if name_node is not None:
                current_method = name_node.text.decode("utf-8")

        # METHOD INVOCATION

        if node.type == "method_invocation":

            name_node = node.child_by_field_name("name")
            object_node = node.child_by_field_name("object")
            arguments_node = node.child_by_field_name("arguments")

            method_calls.append({
                "method_name": (
                    name_node.text.decode("utf-8")
                    if name_node is not None
                    else None
                ),
                "receiver": (
                    object_node.text.decode("utf-8")
                    if object_node is not None
                    else None
                ),
                "caller_method": current_method,
                "arguments": (
                    [
                        child.text.decode("utf-8")
                        for child in arguments_node.named_children
                    ]
                    if arguments_node is not None
                    else []
                ),
                "start_line": node.start_point.row + 1,
                "end_line": node.end_point.row + 1
            })

        # OBJECT CREATION

        elif node.type == "object_creation_expression":

            type_node = node.child_by_field_name("type")
            arguments_node = node.child_by_field_name("arguments")

            object_creations.append({
                "class_name": (
                    type_node.text.decode("utf-8")
                    if type_node is not None
                    else None
                ),
                "caller_method": current_method,
                "arguments": (
                    [
                        child.text.decode("utf-8")
                        for child in arguments_node.named_children
                    ]
                    if arguments_node is not None
                    else []
                ),
                "start_line": node.start_point.row + 1,
                "end_line": node.end_point.row + 1
            })

        # EXPLICIT CONSTRUCTOR INVOCATION: this() / super()

        elif node.type == "explicit_constructor_invocation":

            invocation_type = None
            arguments_node = None

            for child in node.named_children:

                if child.type in {"this", "super"}:
                    invocation_type = child.type

                elif child.type == "argument_list":
                    arguments_node = child

            constructor_invocations.append({
                "invocation_type": invocation_type,
                "caller_constructor": current_method,
                "arguments": (
                    [
                        child.text.decode("utf-8")
                        for child in arguments_node.named_children
                    ]
                    if arguments_node is not None
                    else []
                ),
                "start_line": node.start_point.row + 1,
                "end_line": node.end_point.row + 1
            })

        # RECURSIVE TRAVERSAL

        for child in node.named_children:

            self._visit_method_calls(
                child,
                method_calls,
                object_creations,
                constructor_invocations,
                current_method
            )
    # --------------------------------------------------
    # JAVA LAMBDA EXPRESSION EXTRACTION
    # --------------------------------------------------

    def extract_java_lambdas(
        self,
        syntax_tree: Tree
    ) -> dict[str, Any]:

        if not isinstance(syntax_tree, Tree):
            raise TypeError("A valid syntax tree is required")

        lambdas = []

        self._visit_lambdas(
            syntax_tree.root_node,
            lambdas,
            None,
            None
        )

        return {
            "total_lambdas": len(lambdas),
            "lambdas": lambdas
        }

    def _visit_lambdas(
        self,
        node: Node,
        lambdas: list,
        parent_name: str | None,
        enclosing_method: str | None
    ) -> None:

        current_parent = parent_name
        current_method = enclosing_method

        # Track named class declarations.
        if node.type in self.DECLARATION_TYPES:
            name_node = node.child_by_field_name("name")

            if name_node is not None:
                current_parent = name_node.text.decode("utf-8")

        # Track the enclosing method or constructor.
        if node.type in self.METHOD_TYPES:
            name_node = node.child_by_field_name("name")

            if name_node is not None:
                current_method = name_node.text.decode("utf-8")

        # Extract lambda expressions.
        if node.type == "lambda_expression":

            named_children = node.named_children

            parameters_node = next(
                (
                    child
                    for child in named_children
                    if child.type in {
                        "formal_parameters",
                        "inferred_parameters",
                        "identifier"
                    }
                ),
                None
            )

            body_node = next(
                (
                    child
                    for child in reversed(named_children)
                    if child != parameters_node
                ),
                None
            )

            parameters = []

            if parameters_node is not None:

                if parameters_node.type == "formal_parameters":
                    parameters = self._extract_parameters(
                        parameters_node
                    )

                elif parameters_node.type == "inferred_parameters":
                    parameters = [
                        child.text.decode("utf-8")
                        for child in parameters_node.named_children
                    ]

                elif parameters_node.type == "identifier":
                    parameters = [
                        parameters_node.text.decode("utf-8")
                    ]

            body_type = (
                "block"
                if body_node is not None
                and body_node.type == "block"
                else "expression"
            )

            lambdas.append({
                "parent_name": current_parent,
                "enclosing_method": current_method,
                "parameters": parameters,
                "body_type": body_type,
                "body_text": (
                    body_node.text.decode("utf-8")
                    if body_node is not None
                    else None
                ),
                "start_line": node.start_point.row + 1,
                "end_line": node.end_point.row + 1,
                "body_start_line": (
                    body_node.start_point.row + 1
                    if body_node is not None
                    else None
                ),
                "body_end_line": (
                    body_node.end_point.row + 1
                    if body_node is not None
                    else None
                )
            })

        for child in node.children:
            self._visit_lambdas(
                child,
                lambdas,
                current_parent,
                current_method
            )

    # --------------------------------------------------
    # JAVA METHOD REFERENCE EXTRACTION
    # --------------------------------------------------

    def extract_java_method_references(
        self,
        syntax_tree: Tree
    ) -> dict[str, Any]:

        if not isinstance(syntax_tree, Tree):
            raise TypeError("A valid syntax tree is required")

        references = []

        self._visit_method_references(
            syntax_tree.root_node,
            references,
            None,
            None
        )

        return {
            "total_method_references": len(references),
            "method_references": references
        }


    def _visit_method_references(
        self,
        node: Node,
        references: list,
        parent_name: str | None,
        enclosing_method: str | None
    ) -> None:

        current_parent = parent_name
        current_method = enclosing_method

        if node.type in self.DECLARATION_TYPES:
            name_node = node.child_by_field_name("name")

            if name_node is not None:
                current_parent = name_node.text.decode("utf-8")

        if node.type in self.METHOD_TYPES:
            name_node = node.child_by_field_name("name")

            if name_node is not None:
                current_method = name_node.text.decode("utf-8")

        if node.type == "method_reference":

            named_children = node.named_children

            scope_node = (
                named_children[0]
                if named_children
                else None
            )

            scope = (
                scope_node.text.decode("utf-8")
                if scope_node is not None
                else None
            )

            reference_name = None

            for child in node.children:
                if child.type == "new":
                    reference_name = "new"
                    break

            if reference_name is None and len(named_children) >= 2:
                reference_name = (
                    named_children[-1].text.decode("utf-8")
                )

            reference_type = (
                "constructor"
                if reference_name == "new"
                else (
                    "static_or_instance"
                    if scope_node is not None
                    and scope_node.type == "identifier"
                    else "instance_or_expression"
                )
            )

            references.append({
                "scope": scope,
                "reference_name": reference_name,
                "reference_type": reference_type,
                "parent_name": current_parent,
                "enclosing_method": current_method,
                "start_line": node.start_point.row + 1,
                "end_line": node.end_point.row + 1
            })

        for child in node.children:
            self._visit_method_references(
                child,
                references,
                current_parent,
                current_method
            )

    def extract_java_switch_expressions(self, tree: Tree, source_code: str) -> dict[str, Any]:
        source_bytes = source_code.encode("utf-8")
        switch_expressions = []

        self._visit_switch_expressions(
            tree.root_node,
            source_bytes,
            switch_expressions
        )

        return {
            "total_switch_expressions": len(switch_expressions),
            "switch_expressions": switch_expressions
        }



    def _visit_switch_expressions(
        self,
        node: Node,
        source_bytes: bytes,
        switch_expressions: list
    ) -> None:

        if node.type == "switch_expression":
            selector = None
            rules = []

            for child in node.named_children:
                if child.type == "parenthesized_expression":
                    selector = child

                elif child.type == "switch_block":
                    for rule in child.named_children:
                        if rule.type != "switch_rule":
                            continue

                        label = None
                        result = None

                        for rule_child in rule.named_children:
                            if rule_child.type == "switch_label":
                                label = rule_child

                            elif rule_child.type in {
                                "expression_statement",
                                "block",
                                "throw_statement"
                            }:
                                result = rule_child

                        label_text = (
                            source_bytes[
                                label.start_byte:label.end_byte
                            ].decode("utf-8").strip()
                            if label else None
                        )

                        result_text = (
                            source_bytes[
                                result.start_byte:result.end_byte
                            ].decode("utf-8").strip().rstrip(";").strip()
                            if result else None
                        )

                        yield_expression = None

                        if result and result.type == "block":
                            for block_child in result.named_children:
                                if block_child.type == "yield_statement":
                                    yield_expression = (
                                        source_bytes[
                                            block_child.start_byte:block_child.end_byte
                                        ].decode("utf-8").strip().rstrip(";").strip()
                                    )
                                    break

                        is_default = (
                            label_text is not None
                            and "default" in label_text
                        )

                        rules.append({
                            "label": label_text,
                            "is_default": is_default,
                            "result": result_text,
                            "yield_expression": yield_expression,
                            "body_type": result.type if result else None,
                            "start_line": rule.start_point.row + 1,
                            "end_line": rule.end_point.row + 1
                        })

            selector_text = (
                source_bytes[
                    selector.start_byte:selector.end_byte
                ].decode("utf-8").strip()
                if selector else None
            )

            if selector_text:
                selector_text = selector_text[1:-1].strip()

            switch_expressions.append({
                "selector": selector_text,
                "rules": rules,
                "total_rules": len(rules),
                "start_line": node.start_point.row + 1,
                "end_line": node.end_point.row + 1
            })

        for child in node.named_children:
            self._visit_switch_expressions(
                child,
                source_bytes,
                switch_expressions
            )

    def extract_java_switch_statements(
        self,
        tree: Tree,
        source_code: str
    ) -> dict[str, Any]:

        source_bytes = source_code.encode("utf-8")
        switch_statements = []

        self._visit_switch_statements(
            tree.root_node,
            source_bytes,
            switch_statements
        )

        return {
            "total_switch_statements": len(switch_statements),
            "switch_statements": switch_statements
        }



    def _visit_switch_statements(
        self,
        node: Node,
        source_bytes: bytes,
        switch_statements: list
    ) -> None:

        if node.type == "switch_expression":

            switch_block = None
            selector = None

            for child in node.named_children:
                if child.type == "parenthesized_expression":
                    selector = child

                elif child.type == "switch_block":
                    switch_block = child

            if switch_block and any(
                child.type == "switch_block_statement_group"
                for child in switch_block.named_children
            ):

                raw_groups = []

                for group in switch_block.named_children:

                    if group.type != "switch_block_statement_group":
                        continue

                    label = None
                    statements = []

                    for group_child in group.named_children:

                        if group_child.type == "switch_label":
                            label = group_child

                        else:
                            statements.append({
                                "type": group_child.type,
                                "code": source_bytes[
                                    group_child.start_byte:
                                    group_child.end_byte
                                ].decode("utf-8").strip()
                            })

                    label_text = (
                        source_bytes[
                            label.start_byte:label.end_byte
                        ].decode("utf-8").strip()
                        if label else None
                    )

                    raw_groups.append({
                        "label": label_text,
                        "is_default": label_text == "default",
                        "statements": statements,
                        "total_statements": len(statements),
                        "has_break": any(
                            statement["type"] == "break_statement"
                            for statement in statements
                        ),
                        "start_line": group.start_point.row + 1,
                        "end_line": group.end_point.row + 1
                    })

                groups = []
                pending_labels = []
                pending_start_line = None

                for group in raw_groups:

                    if pending_start_line is None:
                        pending_start_line = group["start_line"]

                    pending_labels.append(group["label"])

                    if group["total_statements"] == 0:
                        continue

                    groups.append({
                        "labels": pending_labels.copy(),
                        "statements": group["statements"],
                        "total_statements": group["total_statements"],
                        "has_break": group["has_break"],
                        "falls_through": False,
                        "start_line": pending_start_line,
                        "end_line": group["end_line"]
                    })

                    pending_labels = []
                    pending_start_line = None

                if pending_labels:

                    groups.append({
                        "labels": pending_labels.copy(),
                        "statements": [],
                        "total_statements": 0,
                        "has_break": False,
                        "falls_through": False,
                        "start_line": pending_start_line,
                        "end_line": raw_groups[-1]["end_line"]
                    })

                terminal_types = {
                    "break_statement",
                    "return_statement",
                    "throw_statement",
                    "continue_statement"
                }

                for index in range(len(groups) - 1):

                    current_group = groups[index]

                    if not current_group["statements"]:
                        continue

                    last_statement = current_group["statements"][-1]

                    if last_statement["type"] not in terminal_types:
                        current_group["falls_through"] = True

                selector_text = (
                    source_bytes[
                        selector.start_byte:selector.end_byte
                    ].decode("utf-8").strip()
                    if selector else None
                )

                if selector_text:
                    selector_text = selector_text[1:-1].strip()

                switch_statements.append({
                    "selector": selector_text,
                    "groups": groups,
                    "total_groups": len(groups),
                    "start_line": node.start_point.row + 1,
                    "end_line": node.end_point.row + 1
                })

        for child in node.named_children:
            self._visit_switch_statements(
                child,
                source_bytes,
                switch_statements
            )
