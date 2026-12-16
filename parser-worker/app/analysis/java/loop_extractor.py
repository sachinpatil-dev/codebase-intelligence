from typing import Any

from tree_sitter import Node, Tree


class JavaLoopExtractor:

    LOOP_TYPES = {
        "for_statement": "for",
        "enhanced_for_statement": "enhanced_for",
        "while_statement": "while",
        "do_statement": "do_while",
    }

    def extract_loops(
        self,
        tree: Tree,
        source_code: str
    ) -> dict[str, Any]:

        source_bytes = source_code.encode("utf-8")
        loops = []

        self._visit_node(
            tree.root_node,
            source_bytes,
            loops,
            parent_loop_start_line=None,
            nesting_level=0
        )

        counts = {
            loop_type: sum(
                1 for loop in loops
                if loop["type"] == loop_type
            )
            for loop_type in self.LOOP_TYPES.values()
        }

        return {
            "total_loops": len(loops),
            "loop_type_distribution": counts,
            "total_nested_loops": sum(
                1 for loop in loops if loop["is_nested"]
            ),
            "maximum_nesting_level": max(
                (loop["nesting_level"] for loop in loops),
                default=0
            ),
            "loops": loops
        }

    def _visit_node(
        self,
        node: Node,
        source_bytes: bytes,
        loops: list[dict[str, Any]],
        parent_loop_start_line: int | None,
        nesting_level: int
    ) -> None:

        current_parent = parent_loop_start_line
        current_level = nesting_level

        if node.type in self.LOOP_TYPES:

            loop = self._extract_loop(
                node,
                source_bytes
            )

            loop["is_nested"] = parent_loop_start_line is not None
            loop["parent_loop_start_line"] = parent_loop_start_line
            loop["nesting_level"] = nesting_level + 1

            loops.append(loop)

            current_parent = loop["start_line"]
            current_level = nesting_level + 1

        for child in node.named_children:
            self._visit_node(
                child,
                source_bytes,
                loops,
                current_parent,
                current_level
            )

    def _extract_loop(
        self,
        node: Node,
        source_bytes: bytes
    ) -> dict[str, Any]:

        loop_type = self.LOOP_TYPES[node.type]

        body_node = node.child_by_field_name("body")
        condition_node = node.child_by_field_name("condition")

        init_node = node.child_by_field_name("init")
        update_node = node.child_by_field_name("update")

        condition = self._get_node_text(
            condition_node,
            source_bytes
        )

        if (
            condition_node is not None
            and condition_node.type == "parenthesized_expression"
            and condition.startswith("(")
            and condition.endswith(")")
        ):
            condition = condition[1:-1].strip()

        loop = {
            "type": loop_type,
            "start_line": node.start_point.row + 1,
            "end_line": node.end_point.row + 1,
            "condition": condition,
            "initializer": self._get_node_text(
                init_node,
                source_bytes
            ),
            "update": self._get_node_text(
                update_node,
                source_bytes
            ),
            "body": self._get_node_text(
                body_node,
                source_bytes
            ),
            "total_direct_statements": self._count_direct_statements(
                body_node
            )
        }

        if loop_type == "enhanced_for":

            loop["variable_type"] = self._get_node_text(
                node.child_by_field_name("type"),
                source_bytes
            )

            loop["variable_name"] = self._get_node_text(
                node.child_by_field_name("name"),
                source_bytes
            )

            loop["iterable"] = self._get_node_text(
                node.child_by_field_name("value"),
                source_bytes
            )

        return loop

    def _count_direct_statements(
        self,
        body_node: Node | None
    ) -> int:

        if body_node is None:
            return 0

        if body_node.type == "block":
            return len(body_node.named_children)

        return 1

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
