from typing import Any

from tree_sitter import Node, Tree


class JavaTypeOperationExtractor:

    def extract_type_operations(
        self,
        tree: Tree,
        source_code: str
    ) -> dict[str, Any]:

        source_bytes = source_code.encode("utf-8")

        casts = []
        instanceof_expressions = []

        self._visit(
            tree.root_node,
            source_bytes,
            casts,
            instanceof_expressions
        )

        return {
            "total_cast_expressions": len(casts),
            "total_instanceof_expressions": len(instanceof_expressions),
            "total_pattern_matching_expressions": sum(
                1 for item in instanceof_expressions
                if item["is_pattern_matching"]
            ),
            "casts": casts,
            "instanceof_expressions": instanceof_expressions
        }

    def _visit(
        self,
        node: Node,
        source_bytes: bytes,
        casts: list[dict[str, Any]],
        instanceof_expressions: list[dict[str, Any]]
    ) -> None:

        if node.type == "cast_expression":
            casts.append(
                self._extract_cast(node, source_bytes)
            )

        elif node.type == "instanceof_expression":
            instanceof_expressions.append(
                self._extract_instanceof(node, source_bytes)
            )

        for child in node.named_children:
            self._visit(
                child,
                source_bytes,
                casts,
                instanceof_expressions
            )

    def _extract_cast(
        self,
        node: Node,
        source_bytes: bytes
    ) -> dict[str, Any]:

        type_node = node.child_by_field_name("type")
        value_node = node.child_by_field_name("value")

        return {
            "target_type": self._get_text(type_node, source_bytes),
            "value": self._get_text(value_node, source_bytes),
            "start_line": node.start_point.row + 1,
            "end_line": node.end_point.row + 1
        }

    def _extract_instanceof(
        self,
        node: Node,
        source_bytes: bytes
    ) -> dict[str, Any]:

        left_node = node.child_by_field_name("left")
        right_node = node.child_by_field_name("right")
        name_node = node.child_by_field_name("name")

        return {
            "expression": self._get_text(left_node, source_bytes),
            "type": self._get_text(right_node, source_bytes),
            "pattern_variable": self._get_text(name_node, source_bytes),
            "is_pattern_matching": name_node is not None,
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
