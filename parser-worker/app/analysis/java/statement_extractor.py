from typing import Any

from tree_sitter import Node, Tree


class JavaStatementExtractor:

    STATEMENT_TYPES = {
        "break_statement": "break",
        "continue_statement": "continue",
        "return_statement": "return",
        "throw_statement": "throw",
    }

    def extract_statements(
        self,
        tree: Tree,
        source_code: str
    ) -> dict[str, Any]:

        source_bytes = source_code.encode("utf-8")
        statements = []

        self._visit_node(
            tree.root_node,
            source_bytes,
            statements,
            enclosing_label=None
        )

        distribution = {
            statement_type: sum(
                1 for statement in statements
                if statement["type"] == statement_type
            )
            for statement_type in self.STATEMENT_TYPES.values()
        }

        return {
            "total_statements": len(statements),
            "statement_distribution": distribution,
            "statements": statements
        }

    def _visit_node(
        self,
        node: Node,
        source_bytes: bytes,
        statements: list[dict[str, Any]],
        enclosing_label: str | None
    ) -> None:

        current_label = enclosing_label

        if node.type == "labeled_statement":
            label_node = next(
                (
                    child for child in node.named_children
                    if child.type == "identifier"
                ),
                None
            )

            if label_node is not None:
                current_label = self._get_node_text(
                    label_node,
                    source_bytes
                )

        if node.type in self.STATEMENT_TYPES:

            statements.append(
                self._extract_statement(
                    node,
                    source_bytes,
                    current_label
                )
            )

        for child in node.named_children:
            self._visit_node(
                child,
                source_bytes,
                statements,
                current_label
            )

    def _extract_statement(
        self,
        node: Node,
        source_bytes: bytes,
        enclosing_label: str | None
    ) -> dict[str, Any]:

        statement_type = self.STATEMENT_TYPES[node.type]

        label_node = next(
            (
                child for child in node.named_children
                if child.type == "identifier"
            ),
            None
        )

        target_label = (
            self._get_node_text(label_node, source_bytes)
            if label_node is not None
            else None
        )

        expression_node = (
            node.named_children[0]
            if statement_type in {"return", "throw"}
            and node.named_children
            else None
        )

        return {
            "type": statement_type,
            "code": self._get_node_text(node, source_bytes),
            "expression": self._get_node_text(
                expression_node,
                source_bytes
            ),
            "target_label": target_label,
            "enclosing_label": enclosing_label,
            "is_labeled": target_label is not None,
            "start_line": node.start_point.row + 1,
            "end_line": node.end_point.row + 1
        }

    def _get_node_text(
        self,
        node: Node | None,
        source_bytes: bytes
    ) -> str | None:

        if node is None:
            return None

        return source_bytes[
            node.start_byte:node.end_byte
        ].decode("utf-8")
