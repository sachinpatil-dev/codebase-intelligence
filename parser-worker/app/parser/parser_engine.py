
from threading import local

from tree_sitter import Tree
from tree_sitter_language_pack import Pack


class ParserEngine:

    def __init__(self):
        self._thread_local = local()

    def _get_pack(self):
        if not hasattr(self._thread_local, "pack"):
            self._thread_local.pack = Pack.new()

        return self._thread_local.pack

    def parse(self, source_code: str, grammar: str) -> Tree:

        if not isinstance(source_code, str):
            raise TypeError("Source code must be a string")

        if not source_code.strip():
            raise ValueError("Source code cannot be empty")

        if not grammar or not isinstance(grammar, str):
            raise ValueError("A valid grammar name is required")

        pack = self._get_pack()

        parser = pack.parser(grammar.lower())

        source_bytes = source_code.encode("utf-8")

        syntax_tree = parser.parse(source_bytes)

        return syntax_tree

    def has_syntax_errors(self, syntax_tree: Tree) -> bool:

        return syntax_tree.root_node.has_error

    def get_root_node(self, syntax_tree: Tree):

        return syntax_tree.root_node
