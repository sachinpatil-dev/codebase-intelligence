from typing import Any

from tree_sitter import Node, Tree


class JavaArrayExtractor:

    def extract_arrays(
        self,
        tree: Tree,
        source_code: str
    ) -> dict[str, Any]:

        source_bytes = source_code.encode("utf-8")

        declarations = []
        creations = []
        accesses = []
        initializers = []

        self._visit(
            tree.root_node,
            source_bytes,
            declarations,
            creations,
            accesses,
            initializers
        )

        return {
            "total_array_declarations": len(declarations),
            "total_array_creations": len(creations),
            "total_array_accesses": len(accesses),
            "total_array_initializers": len(initializers),
            "total_top_level_initializers": sum(
                1 for item in initializers
                if item["parent_start_line"] is None
            ),
            "declarations": declarations,
            "creations": creations,
            "accesses": accesses,
            "initializers": initializers
        }

    def _visit(
        self,
        node: Node,
        source_bytes: bytes,
        declarations: list[dict[str, Any]],
        creations: list[dict[str, Any]],
        accesses: list[dict[str, Any]],
        initializers: list[dict[str, Any]]
    ) -> None:

        if node.type == "local_variable_declaration":
            self._extract_declarations(
                node,
                source_bytes,
                declarations
            )

        elif node.type == "array_creation_expression":
            creations.append(
                self._extract_creation(node, source_bytes)
            )

        elif node.type == "array_access":
            accesses.append(
                self._extract_access(node, source_bytes)
            )

        elif node.type == "array_initializer":
            parent = (
                node.parent
                if node.parent is not None
                and node.parent.type == "array_initializer"
                else None
            )

            initializers.append(
                self._extract_initializer(
                    node,
                    source_bytes,
                    parent
                )
            )

        for child in node.named_children:
            self._visit(
                child,
                source_bytes,
                declarations,
                creations,
                accesses,
                initializers
            )

    def _extract_declarations(
        self,
        node: Node,
        source_bytes: bytes,
        declarations: list[dict[str, Any]]
    ) -> None:

        type_node = node.child_by_field_name("type")

        if type_node is None or type_node.type != "array_type":
            return

        for child in node.named_children:

            if child.type != "variable_declarator":
                continue

            name_node = child.child_by_field_name("name")
            value_node = child.child_by_field_name("value")

            element_type = type_node.child_by_field_name("element")
            dimensions_node = type_node.child_by_field_name("dimensions")

            dimension_count = (
                sum(
                    1 for item in dimensions_node.children
                    if item.type == "["
                )
                if dimensions_node is not None
                else 0
            )

            declarations.append({
                "name": self._get_text(name_node, source_bytes),
                "element_type": self._get_text(
                    element_type,
                    source_bytes
                ),
                "dimensions": dimension_count,
                "initializer_type": (
                    value_node.type
                    if value_node is not None
                    else None
                ),
                "start_line": child.start_point.row + 1,
                "end_line": child.end_point.row + 1
            })

    def _extract_creation(
        self,
        node: Node,
        source_bytes: bytes
    ) -> dict[str, Any]:

        type_node = node.child_by_field_name("type")

        dimensions = [
            self._get_text(child, source_bytes)
            for child in node.named_children
            if child.type == "dimensions_expr"
        ]

        return {
            "element_type": self._get_text(
                type_node,
                source_bytes
            ),
            "dimension_count": len(dimensions),
            "dimensions": dimensions,
            "start_line": node.start_point.row + 1,
            "end_line": node.end_point.row + 1
        }

    def _extract_access(
        self,
        node: Node,
        source_bytes: bytes
    ) -> dict[str, Any]:

        array_node = node.child_by_field_name("array")
        index_node = node.child_by_field_name("index")

        return {
            "array": self._get_text(array_node, source_bytes),
            "index": self._get_text(index_node, source_bytes),
            "start_line": node.start_point.row + 1,
            "end_line": node.end_point.row + 1
        }

    def _extract_initializer(
        self,
        node: Node,
        source_bytes: bytes,
        parent: Node | None
    ) -> dict[str, Any]:

        elements = [
            self._get_text(child, source_bytes)
            for child in node.named_children
        ]

        nested_initializers = [
            child for child in node.named_children
            if child.type == "array_initializer"
        ]

        return {
            "element_count": len(elements),
            "elements": elements,
            "is_nested": bool(nested_initializers),
            "nested_initializer_count": len(nested_initializers),
            "parent_start_line": (
                parent.start_point.row + 1
                if parent is not None
                else None
            ),
            "start_line": node.start_point.row + 1,
            "end_line": node.end_point.row + 1
        }

    def _get_text(
        self,
        node: Node | None,
        source_bytes: bytes
    ) -> str | None:

        if node is None:
            return None

        return source_bytes[
            node.start_byte:node.end_byte
        ].decode("utf-8")
