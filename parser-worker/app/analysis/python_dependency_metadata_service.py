
import re
import tomllib

from importlib.metadata import packages_distributions
from pathlib import Path


class PythonDependencyMetadataService:

    COMMON_IMPORT_MAPPINGS = {
        "beautifulsoup4": {"bs4"},
        "pillow": {"PIL"},
        "scikit-learn": {"sklearn"},
        "pyyaml": {"yaml"},
        "opencv-python": {"cv2"},
        "opencv-python-headless": {"cv2"},
        "python-dateutil": {"dateutil"},
        "attrs": {"attr"},
        "protobuf": {"google"},
        "pyjwt": {"jwt"},
    }

    def extract_dependencies(self, repository_path: str) -> set:

        root_path = Path(repository_path).resolve()

        if not root_path.exists() or not root_path.is_dir():
            raise ValueError("A valid repository directory is required")

        dependencies = set()

        dependencies.update(
            self._read_requirements(root_path)
        )

        dependencies.update(
            self._read_pyproject(root_path)
        )

        return dependencies

    def _read_requirements(self, root_path: Path) -> set:

        dependencies = set()

        for file_path in root_path.rglob("requirements*.txt"):

            if self._is_ignored(file_path):
                continue

            try:
                lines = file_path.read_text(
                    encoding="utf-8"
                ).splitlines()

                for line in lines:

                    line = line.strip()

                    if not line or line.startswith("#"):
                        continue

                    if line.startswith(("-r ", "--requirement ")):
                        continue

                    if line.startswith(("-e ", "--editable ")):
                        line = line.split()[-1]

                    if line.startswith(("git+", "http://", "https://")):
                        continue

                    match = re.match(
                        r"^([A-Za-z0-9][A-Za-z0-9._-]*)",
                        line
                    )

                    if match:
                        dependencies.add(
                            self._normalize(match.group(1))
                        )

            except (OSError, UnicodeError):
                continue

        return dependencies

    def _read_pyproject(self, root_path: Path) -> set:

        dependencies = set()

        for file_path in root_path.rglob("pyproject.toml"):

            if self._is_ignored(file_path):
                continue

            try:
                with file_path.open("rb") as file:
                    data = tomllib.load(file)

                project_dependencies = (
                    data.get("project", {}).get("dependencies", [])
                )

                poetry_dependencies = (
                    data.get("tool", {})
                    .get("poetry", {})
                    .get("dependencies", {})
                )

                for dependency in project_dependencies:
                    self._add_dependency(dependencies, dependency)

                for name in poetry_dependencies:
                    if name.lower() != "python":
                        self._add_dependency(dependencies, name)

            except (OSError, UnicodeError, ValueError):
                continue

        return dependencies

    def _add_dependency(self, dependencies: set, value) -> None:

        if not isinstance(value, str):
            return

        match = re.match(
            r"^([A-Za-z0-9][A-Za-z0-9._-]*)",
            value.strip()
        )

        if match:
            dependencies.add(
                self._normalize(match.group(1))
            )

    @staticmethod
    def _normalize(name: str) -> str:
        return re.sub(r"[-_.]+", "-", name).lower()

    @staticmethod
    def _is_ignored(file_path: Path) -> bool:

        ignored = {
            ".git",
            "node_modules",
            "venv",
            ".venv",
            "__pycache__",
            "build",
            "dist"
        }

        return any(
            part in ignored
            for part in file_path.parts
        )

    def get_import_names(self, dependencies: set) -> set:

        import_names = set()

        installed_mapping = packages_distributions()

        for import_name, distributions in installed_mapping.items():

            normalized_distributions = {
                self._normalize(name)
                for name in distributions
            }

            if normalized_distributions.intersection(dependencies):
                import_names.add(import_name)

        for distribution, names in self.COMMON_IMPORT_MAPPINGS.items():

            if distribution in dependencies:
                import_names.update(names)

        return import_names
