
from pathlib import Path

from app.core.language_registry import LanguageRegistry
from app.parser.parser_engine import ParserEngine


class CodeParsingService:

    def __init__(self):
        self.parser_engine = ParserEngine()

    def parse_file(self, file_name: str, source_code: str):

        if not file_name or not isinstance(file_name, str):
            raise ValueError("A valid file name is required")

        extension = Path(file_name).suffix.lower()

        language_info = LanguageRegistry.get_language(extension)

        if language_info is None:
            raise ValueError(
                f"Unsupported programming language: {extension}"
            )

        grammar = language_info["grammar"]

        syntax_tree = self.parser_engine.parse(
            source_code,
            grammar
        )

        return {
            "file_name": Path(file_name).name,
            "extension": extension,
            "language": language_info["name"],
            "grammar": grammar,
            "root_node_type": syntax_tree.root_node.type,
            "has_syntax_errors": self.parser_engine.has_syntax_errors(
                syntax_tree
            ),
            "syntax_tree": syntax_tree
        }
