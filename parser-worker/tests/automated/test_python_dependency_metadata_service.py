import pytest

from app.analysis.python_dependency_metadata_service import (
    PythonDependencyMetadataService,
)


@pytest.fixture
def service():
    return PythonDependencyMetadataService()


def test_extracts_requirements_dependencies(service, tmp_path):
    (tmp_path / "requirements.txt").write_text(
        """
# Comment
fastapi==0.100.0
numpy>=1.20
pandas[extra]
requests~=2.0
"""
    )

    result = service.extract_dependencies(str(tmp_path))

    assert result == {"fastapi", "numpy", "pandas", "requests"}


def test_normalizes_dependency_names(service, tmp_path):
    (tmp_path / "requirements.txt").write_text(
        "scikit_learn>=1.0\n"
        "python_dateutil==2.8\n"
        "PyYAML>=6\n"
    )

    result = service.extract_dependencies(str(tmp_path))

    assert result == {"scikit-learn", "python-dateutil", "pyyaml"}


def test_ignores_requirement_include_and_url_lines(service, tmp_path):
    (tmp_path / "requirements.txt").write_text(
        "-r other.txt\n"
        "--requirement extra.txt\n"
        "-e git+https://example.com/repo.git\n"
        "https://example.com/package.whl\n"
        "git+https://example.com/project.git\n"
        "fastapi>=0.1\n"
    )

    result = service.extract_dependencies(str(tmp_path))

    assert result == {"fastapi"}


def test_reads_nested_requirements_files(service, tmp_path):
    nested = tmp_path / "backend"
    nested.mkdir()

    (nested / "requirements-dev.txt").write_text("pytest>=8\n")

    result = service.extract_dependencies(str(tmp_path))

    assert "pytest" in result


def test_ignores_requirements_inside_venv(service, tmp_path):
    ignored = tmp_path / "venv"
    ignored.mkdir()

    (ignored / "requirements.txt").write_text("should-not-appear\n")
    (tmp_path / "requirements.txt").write_text("fastapi\n")

    result = service.extract_dependencies(str(tmp_path))

    assert result == {"fastapi"}


def test_reads_pep621_pyproject_dependencies(service, tmp_path):
    (tmp_path / "pyproject.toml").write_text(
        """
[project]
dependencies = [
    "fastapi>=0.100",
    "numpy",
    "scikit-learn>=1.0",
]
"""
    )

    result = service.extract_dependencies(str(tmp_path))

    assert result == {"fastapi", "numpy", "scikit-learn"}


def test_reads_poetry_dependencies(service, tmp_path):
    (tmp_path / "pyproject.toml").write_text(
        """
[tool.poetry.dependencies]
python = "^3.12"
fastapi = "^0.100"
requests = "^2.0"
"""
    )

    result = service.extract_dependencies(str(tmp_path))

    assert result == {"fastapi", "requests"}


def test_combines_requirements_and_pyproject(service, tmp_path):
    (tmp_path / "requirements.txt").write_text("numpy\n")
    (tmp_path / "pyproject.toml").write_text(
        """
[project]
dependencies = ["fastapi"]
"""
    )

    result = service.extract_dependencies(str(tmp_path))

    assert result == {"numpy", "fastapi"}


def test_ignores_invalid_pyproject_file(service, tmp_path):
    (tmp_path / "pyproject.toml").write_text(
        "[project\ninvalid toml"
    )

    result = service.extract_dependencies(str(tmp_path))

    assert result == set()


def test_rejects_invalid_repository_path(service, tmp_path):
    invalid_path = tmp_path / "missing"

    with pytest.raises(
        ValueError,
        match="A valid repository directory is required",
    ):
        service.extract_dependencies(str(invalid_path))


def test_normalize_dependency_name(service):
    assert service._normalize("Scikit_Learn") == "scikit-learn"
    assert service._normalize("python.dateutil") == "python-dateutil"


def test_get_import_names_uses_common_mappings(service, monkeypatch):
    monkeypatch.setattr(
        "app.analysis.python_dependency_metadata_service.packages_distributions",
        lambda: {},
    )

    result = service.get_import_names(
        {"beautifulsoup4", "pyyaml", "pillow"}
    )

    assert result == {"bs4", "yaml", "PIL"}


def test_get_import_names_uses_installed_distribution_mapping(
    service,
    monkeypatch,
):
    monkeypatch.setattr(
        "app.analysis.python_dependency_metadata_service.packages_distributions",
        lambda: {
            "numpy": ["numpy"],
            "sklearn": ["scikit-learn"],
            "unrelated": ["other-package"],
        },
    )

    result = service.get_import_names({"numpy", "scikit-learn"})

    assert result == {"numpy", "sklearn"}
