from typing import Any

from tree_sitter import Node, Tree


class JavaSynchronizationExtractor:

    def extract_synchronization(
        self,
        tree: Tree,
        source_code: str
    ) -> dict[str, Any]:

        source_bytes = source_code.encode("utf-8")

        synchronized_blocks = []
        synchronized_methods = []
        assertions = []

        self._visit(
            tree.root_node,
            source_bytes,
            synchronized_blocks,
            synchronized_methods,
            assertions
        )

        return {
            "total_synchronized_blocks": len(synchronized_blocks),
            "total_synchronized_methods": len(synchronized_methods),
            "total_assertions": len(assertions),
            "synchronized_blocks": synchronized_blocks,
            "synchronized_methods": synchronized_methods,
            "assertions": assertions
        }

    def _visit(
        self,
        node: Node,
        source_bytes: bytes,
        synchronized_blocks: list[dict[str, Any]],
        synchronized_methods: list[dict[str, Any]],
        assertions: list[dict[str, Any]]
    ) -> None:

        if node.type == "synchronized_statement":
            synchronized_blocks.append(
                self._extract_synchronized_block(
                    node,
                    source_bytes
                )
            )

        elif node.type == "method_declaration":
            if self._is_synchronized_method(node, source_bytes):
                synchronized_methods.append(
                    self._extract_synchronized_method(
                        node,
                        source_bytes
                    )
                )

        elif node.type == "assert_statement":
            assertions.append(
                self._extract_assertion(
                    node,
                    source_bytes
                )
            )

        for child in node.named_children:
            self._visit(
                child,
                source_bytes,
                synchronized_blocks,
                synchronized_methods,
                assertions
            )

    def _extract_synchronized_block(
        self,
        node: Node,
        source_bytes: bytes
    ) -> dict[str, Any]:

        lock_node = next(
            (
                child for child in node.named_children
                if child.type == "parenthesized_expression"
            ),
            None
        )

        body_node = node.child_by_field_name("body")

        return {
            "lock_expression": self._get_text(
                lock_node,
                source_bytes
            ),
            "body": self._get_text(
                body_node,
                source_bytes
            ),
            "start_line": node.start_point.row + 1,
            "end_line": node.end_point.row + 1
        }

    def _is_synchronized_method(
        self,
        node: Node,
        source_bytes: bytes
    ) -> bool:

        modifiers = next(
            (
                child for child in node.named_children
                if child.type == "modifiers"
            ),
            None
        )

        if modifiers is None:
            return False

        return any(
            self._get_text(child, source_bytes) == "synchronized"
            for child in modifiers.named_children
        )

    def _extract_synchronized_method(
        self,
        node: Node,
        source_bytes: bytes
    ) -> dict[str, Any]:

        name_node = node.child_by_field_name("name")
        body_node = node.child_by_field_name("body")

        return {
            "method_name": self._get_text(
                name_node,
                source_bytes
            ),
            "body": self._get_text(
                body_node,
                source_bytes
            ),
            "start_line": node.start_point.row + 1,
            "end_line": node.end_point.row + 1
        }

    def _extract_assertion(
        self,
        node: Node,
        source_bytes: bytes
    ) -> dict[str, Any]:

        expressions = node.named_children

        condition = expressions[0] if expressions else None
        message = expressions[1] if len(expressions) > 1 else None

        return {
            "condition": self._get_text(
                condition,
                source_bytes
            ),
            "message": self._get_text(
                message,
                source_bytes
            ),
            "has_message": message is not None,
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
