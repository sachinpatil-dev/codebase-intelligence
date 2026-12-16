
import os
from pathlib import Path

from app.core.language_registry import LanguageRegistry
from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService
from app.analysis.dependency_extraction_service import DependencyExtractionService
from app.analysis.dependency_resolution_service import DependencyResolutionService
from app.analysis.java_package_service import JavaPackageService


class RepositoryParsingService:

    MAX_FILES = 10000
    MAX_FILE_SIZE = 2 * 1024 * 1024
    MAX_DEPTH = 50

    IGNORED_DIRECTORIES = {
        ".git",
        "node_modules",
        "target",
        "build",
        "dist",
        ".idea",
        ".vscode",
        "__pycache__",
        ".gradle",
        "venv",
        ".venv",
        "vendor",
        "coverage",
        ".next",
        ".nuxt",
        "out"
    }

    def __init__(self):
        self.code_parsing_service = CodeParsingService()
        self.ast_extraction_service = ASTExtractionService()
        self.dependency_extraction_service = DependencyExtractionService()
        self.dependency_resolution_service = DependencyResolutionService()
        self.java_package_service = JavaPackageService()

    def parse_repository(self, repository_path: str):

        root_path = Path(repository_path).resolve()

        if not root_path.exists():
            raise FileNotFoundError("Repository path does not exist")

        if not root_path.is_dir():
            raise ValueError("Repository path must be a directory")

        results = []
        all_imports = []

        total_files_discovered = 0
        total_files_parsed = 0
        total_syntax_errors = 0
        total_files_skipped = 0

        language_statistics = {}

        for current_root, directories, files in os.walk(
            root_path,
            followlinks=False
        ):

            current_path = Path(current_root)

            try:
                depth = len(current_path.relative_to(root_path).parts)
            except ValueError:
                directories[:] = []
                continue

            if depth >= self.MAX_DEPTH:
                directories[:] = []
                continue

            directories[:] = sorted(
                directory
                for directory in directories
                if directory not in self.IGNORED_DIRECTORIES
                and not (current_path / directory).is_symlink()
            )

            for file_name in sorted(files):

                if total_files_discovered >= self.MAX_FILES:
                    break

                file_path = current_path / file_name

                if file_path.is_symlink():
                    continue

                extension = file_path.suffix.lower()

                language_info = LanguageRegistry.get_language(extension)

                if language_info is None:
                    continue

                total_files_discovered += 1

                try:
                    file_size = file_path.stat().st_size

                    if file_size > self.MAX_FILE_SIZE:
                        total_files_skipped += 1
                        continue

                    source_code = file_path.read_text(
                        encoding="utf-8",
                        errors="replace"
                    )

                    result = self.code_parsing_service.parse_file(
                        file_name,
                        source_code
                    )

                    relative_path = file_path.relative_to(
                        root_path
                    ).as_posix()

                    syntax_tree = result["syntax_tree"]

                    # Java-specific AST extraction
                    if result["grammar"] == "java":

                        result["package_name"] = (
                            self.java_package_service.extract_package(
                                syntax_tree
                            )
                        )

                        result["ast"] = {
                            "declarations": (
                                self.ast_extraction_service.extract_java_declarations(
                                    syntax_tree
                                )
                            ),
                            "methods": (
                                self.ast_extraction_service.extract_java_methods(
                                    syntax_tree
                                )
                            ),
                            "fields": (
                                self.ast_extraction_service.extract_java_fields(
                                    syntax_tree
                                )
                            ),
                            "inheritance": (
                                self.ast_extraction_service.extract_java_inheritance(
                                    syntax_tree
                                )
                            )
                        }

                    # Existing dependency extraction
                    dependency_result = (
                        self.dependency_extraction_service.extract_imports(
                            syntax_tree,
                            result["grammar"],
                            relative_path
                        )
                    )

                    all_imports.extend(
                        dependency_result["imports"]
                    )

                    # Remove Tree-sitter object before returning results
                    result.pop("syntax_tree", None)

                    result["file_path"] = relative_path
                    result["file_size_bytes"] = file_size

                    results.append(result)

                    total_files_parsed += 1

                    if result["has_syntax_errors"]:
                        total_syntax_errors += 1

                    language = result["language"]

                    if language not in language_statistics:
                        language_statistics[language] = {
                            "files": 0,
                            "syntax_errors": 0
                        }

                    language_statistics[language]["files"] += 1

                    if result["has_syntax_errors"]:
                        language_statistics[language][
                            "syntax_errors"
                        ] += 1

                except (OSError, UnicodeError, ValueError):
                    total_files_skipped += 1

        # Resolve repository dependencies
        dependency_analysis = (
            self.dependency_resolution_service.resolve_dependencies(
                str(root_path),
                results,
                all_imports
            )
        )

        return {
            "repository_path": str(root_path),
            "total_files_discovered": total_files_discovered,
            "total_files_parsed": total_files_parsed,
            "total_syntax_errors": total_syntax_errors,
            "total_files_skipped": total_files_skipped,
            "language_statistics": language_statistics,
            "files": results,
            "dependency_analysis": dependency_analysis
        }
