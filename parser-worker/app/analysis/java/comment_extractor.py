from typing import Any
from tree_sitter import Tree


class JavaCommentExtractor:

    def extract_comments(self, tree: Tree, source_code: str) -> dict[str, Any]:
        source_bytes = source_code.encode("utf-8")
        comments = []

        self._visit(tree.root_node, source_bytes, comments)

        line_comments = sum(
            1 for comment in comments
            if comment["type"] == "line"
        )

        block_comments = sum(
            1 for comment in comments
            if comment["type"] == "block"
        )

        javadocs = sum(
            1 for comment in comments
            if comment["is_javadoc"]
        )

        return {
            "total_comments": len(comments),
            "total_line_comments": line_comments,
            "total_block_comments": block_comments,
            "total_javadocs": javadocs,
            "comments": comments
        }

    def _visit(self, node, source_bytes, comments):
        if node.type in {"line_comment", "block_comment"}:
            comments.append(
                self._extract_comment(node, source_bytes)
            )

        for child in node.named_children:
            self._visit(child, source_bytes, comments)

    def _extract_comment(self, node, source_bytes):
        content = source_bytes[
            node.start_byte:node.end_byte
        ].decode("utf-8")

        is_javadoc = (
            node.type == "block_comment"
            and content.startswith("/**")
        )

        return {
            "type": "line" if node.type == "line_comment" else "block",
            "content": content,
            "is_javadoc": is_javadoc,
            "start_line": node.start_point.row + 1,
            "end_line": node.end_point.row + 1,
            "line_count": node.end_point.row - node.start_point.row + 1
        }
