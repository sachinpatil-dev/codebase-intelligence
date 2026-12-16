from typing import Any

from tree_sitter import Node, Tree


class JavaControlFlowExtractor:

    def extract_if_statements(
        self,
        tree: Tree,
        source_code: str
    ) -> dict[str, Any]:

        source_bytes = source_code.encode("utf-8")
        conditionals = []

        self._visit_node(
            tree.root_node,
            source_bytes,
            conditionals
        )

        return {
            "total_conditional_chains": len(conditionals),
            "total_if_branches": sum(
                len(item["branches"])
                for item in conditionals
            ),
            "conditionals": conditionals
        }

    def _visit_node(
        self,
        node: Node,
        source_bytes: bytes,
        conditionals: list[dict[str, Any]]
    ) -> None:

        if node.type == "if_statement":
            conditional, branch_bodies = self._extract_conditional_chain(
                node,
                source_bytes
            )

            conditionals.append(conditional)

            for body in branch_bodies:
                self._visit_node(
                    body,
                    source_bytes,
                    conditionals
                )

            return

        for child in node.named_children:
            self._visit_node(
                child,
                source_bytes,
                conditionals
            )

    def _extract_conditional_chain(
        self,
        node: Node,
        source_bytes: bytes
    ) -> tuple[dict[str, Any], list[Node]]:

        branches = []
        branch_bodies = []

        current_if = node
        branch_type = "if"

        while current_if is not None:

            named_children = current_if.named_children

            if len(named_children) < 2:
                break

            condition_node = named_children[0]
            body_node = named_children[1]

            condition = self._extract_condition(
                condition_node,
                source_bytes
            )

            branches.append(
                self._build_branch(
                    branch_type,
                    condition,
                    body_node,
                    source_bytes
                )
            )

            branch_bodies.append(body_node)

            alternative_node = (
                named_children[2]
                if len(named_children) > 2
                else None
            )

            if alternative_node is None:
                current_if = None

            elif alternative_node.type == "if_statement":
                current_if = alternative_node
                branch_type = "else_if"

            else:
                branches.append(
                    self._build_branch(
                        "else",
                        None,
                        alternative_node,
                        source_bytes
                    )
                )

                branch_bodies.append(alternative_node)
                current_if = None

        conditional = {
            "start_line": node.start_point.row + 1,
            "end_line": node.end_point.row + 1,
            "total_branches": len(branches),
            "has_else": any(
                branch["type"] == "else"
                for branch in branches
            ),
            "branches": branches
        }

        return conditional, branch_bodies

    def _extract_condition(
        self,
        condition_node: Node,
        source_bytes: bytes
    ) -> str:

        condition = self._get_node_text(
            condition_node,
            source_bytes
        ).strip()

        if (
            condition_node.type == "parenthesized_expression"
            and condition.startswith("(")
            and condition.endswith(")")
        ):
            condition = condition[1:-1].strip()

        return condition

    def _build_branch(
        self,
        branch_type: str,
        condition: str | None,
        body_node: Node,
        source_bytes: bytes
    ) -> dict[str, Any]:

        statements = self._extract_direct_statements(body_node)

        return {
            "type": branch_type,
            "condition": condition,
            "body": self._get_node_text(
                body_node,
                source_bytes
            ),
            "total_statements": len(statements),
            "statements": statements,
            "start_line": body_node.start_point.row + 1,
            "end_line": body_node.end_point.row + 1
        }

    def _extract_direct_statements(
        self,
        body_node: Node
    ) -> list[dict[str, Any]]:

        if body_node.type == "block":
            statement_nodes = body_node.named_children
        else:
            statement_nodes = [body_node]

        return [
            {
                "type": statement.type,
                "start_line": statement.start_point.row + 1,
                "end_line": statement.end_point.row + 1
            }
            for statement in statement_nodes
        ]

    def _get_node_text(
        self,
        node: Node,
        source_bytes: bytes
    ) -> str:

        return source_bytes[
            node.start_byte:node.end_byte
        ].decode("utf-8")
