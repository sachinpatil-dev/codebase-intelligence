
import re
import sys

from pathlib import Path

from app.analysis.python_dependency_metadata_service import (
    PythonDependencyMetadataService
)


class DependencyResolutionService:

    JS_EXTENSIONS = [
        ".js", ".jsx", ".ts", ".tsx", ".mjs", ".cjs"
    ]

    PYTHON_STDLIB = sys.stdlib_module_names

    def __init__(self):
        self.python_metadata_service = PythonDependencyMetadataService()

    def resolve_dependencies(
        self,
        repository_path: str,
        files: list,
        imports: list
    ) -> dict:

        root_path = Path(repository_path).resolve()

        if not root_path.exists() or not root_path.is_dir():
            raise ValueError("A valid repository directory is required")

        file_paths = {
            item["file_path"]
            for item in files
        }

        java_classes = self._build_java_class_index(files)

        python_dependencies = (
            self.python_metadata_service.extract_dependencies(
                str(root_path)
            )
        )

        python_import_names = (
            self.python_metadata_service.get_import_names(
                python_dependencies
            )
        )

        resolved_imports = []

        internal_count = 0
        external_count = 0
        unresolved_count = 0

        for dependency in imports:

            item = dependency.copy()

            source_path = item["source_file"]
            import_path = item["import_path"]
            grammar = item["import_type"]

            targets = []

            if grammar == "java" and import_path.strip().endswith(".*"):

                targets = self._resolve_java_wildcard(
                    import_path,
                    java_classes
                )

            elif grammar == "python":

                targets = self._resolve_python_targets(
                    source_path,
                    import_path,
                    file_paths,
                    item.get("imported_names", [])
                )

            else:

                target = self._resolve_import(
                    root_path,
                    source_path,
                    import_path,
                    grammar,
                    file_paths,
                    java_classes
                )

                if target:
                    targets = [target]

            if targets:

                item["is_resolved"] = True
                item["dependency_type"] = "internal"
                internal_count += 1

                if len(targets) == 1:
                    item["target_file"] = targets[0]
                    item.pop("targets", None)

                else:
                    item["target_file"] = None
                    item["targets"] = targets

            elif self._is_external_import(
                import_path,
                grammar,
                python_dependencies,
                python_import_names
            ):

                item["is_resolved"] = True
                item["target_file"] = None
                item.pop("targets", None)
                item["dependency_type"] = "external"
                external_count += 1

            else:

                item["is_resolved"] = False
                item["target_file"] = None
                item.pop("targets", None)
                item["dependency_type"] = "unresolved"
                unresolved_count += 1

            resolved_imports.append(item)

        return {
            "total_imports": len(resolved_imports),
            "internal_dependencies": internal_count,
            "external_dependencies": external_count,
            "unresolved_dependencies": unresolved_count,
            "imports": resolved_imports
        }

    @staticmethod
    def _build_java_class_index(files: list) -> dict:

        index = {
            "classes": {},
            "packages": {}
        }

        for item in files:

            if item.get("grammar") != "java":
                continue

            package_name = item.get("package_name")
            file_name = Path(item["file_path"]).stem
            file_path = item["file_path"]

            class_name = (
                f"{package_name}.{file_name}"
                if package_name else file_name
            )

            index["classes"].setdefault(
                class_name, []
            ).append(file_path)

            index["packages"].setdefault(
                package_name or "", []
            ).append(file_path)

        return index

    def _resolve_import(
        self,
        root_path: Path,
        source_path: str,
        import_path: str,
        grammar: str,
        file_paths: set,
        java_classes: dict,
        imported_names: list | None = None
    ) -> str | None:

        if grammar in {"javascript", "typescript"}:
            return self._resolve_javascript(
                source_path,
                import_path,
                file_paths
            )

        if grammar == "python":
            targets = self._resolve_python_targets(
                source_path,
                import_path,
                file_paths,
                imported_names or []
            )
            return targets[0] if targets else None

        if grammar == "cpp":
            return self._resolve_cpp(
                root_path,
                source_path,
                import_path,
                file_paths
            )

        if grammar == "java":
            return self._resolve_java(
                import_path,
                java_classes
            )

        return None

    def _resolve_javascript(
        self,
        source_path: str,
        import_path: str,
        file_paths: set
    ) -> str | None:

        if not import_path.startswith("."):
            return None

        source_directory = Path(source_path).parent
        candidate = (source_directory / import_path).as_posix()

        candidates = [candidate]

        for extension in self.JS_EXTENSIONS:
            candidates.append(candidate + extension)

        for extension in self.JS_EXTENSIONS:
            candidates.append(
                (Path(candidate) / ("index" + extension)).as_posix()
            )

        return next(
            (path for path in candidates if path in file_paths),
            None
        )

    def _resolve_python_targets(
        self,
        source_path: str,
        import_path: str,
        file_paths: set,
        imported_names: list | None = None
    ) -> list:

        source_directory = Path(source_path).parent
        normalized_import = import_path.strip()

        if not normalized_import:
            return []

        level = len(normalized_import) - len(
            normalized_import.lstrip(".")
        )

        module_name = normalized_import[level:]

        if level > 0:

            base = source_directory

            for _ in range(level - 1):
                base = base.parent

            search_roots = [base]

        else:

            search_roots = [
                Path("."),
                source_directory
            ]

        module_parts = (
            module_name.split(".")
            if module_name else []
        )

        imported_names = imported_names or []

        for base in search_roots:

            module_candidates = []

            for index in range(len(module_parts), 0, -1):

                relative_module = "/".join(
                    module_parts[:index]
                )

                candidate = (
                    base / relative_module
                ).as_posix()

                module_candidates.extend([
                    candidate + ".py",
                    (Path(candidate) / "__init__.py").as_posix()
                ])

            module_target = next(
                (
                    path for path in module_candidates
                    if path in file_paths
                ),
                None
            )

            package_directory = (
                base / module_name.replace(".", "/")
                if module_name else base
            )

            imported_targets = []

            for name in imported_names:

                if name == "*":
                    continue

                candidate = package_directory / name

                candidates = [
                    candidate.with_suffix(".py").as_posix(),
                    (candidate / "__init__.py").as_posix()
                ]

                target = next(
                    (
                        path for path in candidates
                        if path in file_paths
                    ),
                    None
                )

                if target and target not in imported_targets:
                    imported_targets.append(target)

            if imported_targets:

                expected_names = [
                    name for name in imported_names
                    if name != "*"
                ]

                if (
                    len(imported_targets) < len(expected_names)
                    and module_target
                    and module_target.endswith("/__init__.py")
                    and module_target not in imported_targets
                ):
                    imported_targets.append(module_target)

                return imported_targets

            if module_target:
                return [module_target]

        return []

    def _resolve_python(
        self,
        source_path: str,
        import_path: str,
        file_paths: set,
        imported_names: list | None = None
    ) -> str | None:

        targets = self._resolve_python_targets(
            source_path,
            import_path,
            file_paths,
            imported_names or []
        )

        return targets[0] if targets else None

    def _resolve_cpp(
        self,
        root_path: Path,
        source_path: str,
        import_path: str,
        file_paths: set
    ) -> str | None:

        if import_path.startswith("<"):
            return None

        source_directory = Path(source_path).parent

        candidates = [
            (source_directory / import_path).as_posix(),
            import_path
        ]

        return next(
            (path for path in candidates if path in file_paths),
            None
        )

    @staticmethod
    def _resolve_java(
        import_path: str,
        java_classes: dict
    ) -> str | None:

        normalized_import = import_path.strip()

        if normalized_import.startswith("static "):
            normalized_import = normalized_import.removeprefix(
                "static "
            ).strip()

        if normalized_import.endswith(".*"):
            return None

        candidates = java_classes["classes"].get(
            normalized_import,
            []
        )

        if len(candidates) == 1:
            return candidates[0]

        return None

    @staticmethod
    def _resolve_java_wildcard(
        import_path: str,
        java_classes: dict
    ) -> list:

        normalized_import = import_path.strip()

        if not normalized_import.endswith(".*"):
            return []

        package_name = normalized_import[:-2]

        return java_classes["packages"].get(
            package_name,
            []
        )

    @staticmethod
    def _normalize_package_name(name: str) -> str:
        return re.sub(r"[-_.]+", "-", name).lower()

    @classmethod
    def _is_external_import(
        cls,
        import_path: str,
        grammar: str,
        python_dependencies: set | None = None,
        python_import_names: set | None = None
    ) -> bool:

        if grammar in {"javascript", "typescript"}:
            return not import_path.startswith(".")

        if grammar == "cpp":
            return import_path.startswith("<")

        if grammar == "java":
            return (
                import_path.startswith("java.")
                or import_path.startswith("javax.")
                or import_path.startswith("jakarta.")
            )

        if grammar == "python":

            module = import_path.split(".")[0].lstrip(".")

            if module in cls.PYTHON_STDLIB:
                return True

            normalized_module = cls._normalize_package_name(module)

            return (
                normalized_module in (python_dependencies or set())
                or module in (python_import_names or set())
            )

        return False
