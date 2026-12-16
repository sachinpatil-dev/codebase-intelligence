from typing import Any

from tree_sitter import Node, Tree


class JavaExceptionExtractor:

    TRY_TYPES = {
        "try_statement": "try",
        "try_with_resources_statement": "try_with_resources",
    }

    def extract_exceptions(
        self,
        tree: Tree,
        source_code: str
    ) -> dict[str, Any]:

        source_bytes = source_code.encode("utf-8")
        exception_blocks = []

        self._visit_node(
            tree.root_node,
            source_bytes,
            exception_blocks
        )

        return {
            "total_try_blocks": len(exception_blocks),
            "total_catch_blocks": sum(
                len(block["catch_blocks"])
                for block in exception_blocks
            ),
            "total_finally_blocks": sum(
                1 for block in exception_blocks
                if block["has_finally"]
            ),
            "total_resources": sum(
                len(block["resources"])
                for block in exception_blocks
            ),
            "exception_blocks": exception_blocks
        }

    def _visit_node(
        self,
        node: Node,
        source_bytes: bytes,
        exception_blocks: list[dict[str, Any]]
    ) -> None:

        if node.type in self.TRY_TYPES:
            exception_blocks.append(
                self._extract_try_block(
                    node,
                    source_bytes
                )
            )

        for child in node.named_children:
            self._visit_node(
                child,
                source_bytes,
                exception_blocks
            )

    def _extract_try_block(
        self,
        node: Node,
        source_bytes: bytes
    ) -> dict[str, Any]:

        body_node = node.child_by_field_name("body")

        catch_blocks = []
        finally_block = None
        resources = []

        for child in node.named_children:

            if child.type == "catch_clause":
                catch_blocks.append(
                    self._extract_catch_block(
                        child,
                        source_bytes
                    )
                )

            elif child.type == "finally_clause":
                finally_body = child.named_children[0] if child.named_children else None

                finally_block = {
                    "body": self._get_node_text(
                        finally_body,
                        source_bytes
                    ),
                    "start_line": child.start_point.row + 1,
                    "end_line": child.end_point.row + 1
                }

            elif child.type == "resource_specification":
                resources = self._extract_resources(
                    child,
                    source_bytes
                )

        return {
            "type": self.TRY_TYPES[node.type],
            "has_resources": bool(resources),
            "resources": resources,
            "body": self._get_node_text(
                body_node,
                source_bytes
            ),
            "catch_blocks": catch_blocks,
            "has_finally": finally_block is not None,
            "finally_block": finally_block,
            "start_line": node.start_point.row + 1,
            "end_line": node.end_point.row + 1
        }

    def _extract_catch_block(
        self,
        node: Node,
        source_bytes: bytes
    ) -> dict[str, Any]:

        parameter_node = next(
            (
                child for child in node.named_children
                if child.type == "catch_formal_parameter"
            ),
            None
        )

        body_node = node.child_by_field_name("body")

        exception_types = []
        variable_name = None

        if parameter_node is not None:

            for child in parameter_node.named_children:

                if child.type == "catch_type":
                    exception_types = [
                        self._get_node_text(
                            exception_type,
                            source_bytes
                        )
                        for exception_type in child.named_children
                    ]

                elif child.type == "identifier":
                    variable_name = self._get_node_text(
                        child,
                        source_bytes
                    )

        return {
            "exception_types": exception_types,
            "variable_name": variable_name,
            "is_multi_catch": len(exception_types) > 1,
            "body": self._get_node_text(
                body_node,
                source_bytes
            ),
            "start_line": node.start_point.row + 1,
            "end_line": node.end_point.row + 1
        }

    def _extract_resources(
        self,
        node: Node,
        source_bytes: bytes
    ) -> list[dict[str, Any]]:

        resources = []

        for child in node.named_children:

            if child.type == "resource":
                resources.append({
                    "code": self._get_node_text(
                        child,
                        source_bytes
                    ),
                    "start_line": child.start_point.row + 1,
                    "end_line": child.end_point.row + 1
                })

        return resources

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
