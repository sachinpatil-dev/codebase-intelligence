from pathlib import Path

import pytest

from app.analysis.dependency_resolution_service import (
    DependencyResolutionService
)


@pytest.fixture
def service():
    return DependencyResolutionService()


@pytest.fixture
def repository(tmp_path):
    return tmp_path


def make_import(source, path, grammar, imported_names=None):
    item = {
        "source_file": source,
        "import_path": path,
        "import_type": grammar
    }

    if imported_names is not None:
        item["imported_names"] = imported_names

    return item


def test_resolves_javascript_relative_import(service, repository):
    files = [
        {"file_path": "src/app.js", "grammar": "javascript"},
        {"file_path": "src/utils.js", "grammar": "javascript"}
    ]

    imports = [
        make_import("src/app.js", "./utils", "javascript")
    ]

    result = service.resolve_dependencies(
        str(repository), files, imports
    )

    assert result["internal_dependencies"] == 1
    assert result["imports"][0]["target_file"] == "src/utils.js"
    assert result["imports"][0]["dependency_type"] == "internal"


def test_resolves_javascript_index_import(service, repository):
    files = [
        {"file_path": "src/app.js", "grammar": "javascript"},
        {"file_path": "src/helpers/index.js", "grammar": "javascript"}
    ]

    imports = [
        make_import("src/app.js", "./helpers", "javascript")
    ]

    result = service.resolve_dependencies(
        str(repository), files, imports
    )

    assert result["imports"][0]["target_file"] == "src/helpers/index.js"


def test_classifies_javascript_package_as_external(service, repository):
    imports = [
        make_import("src/app.js", "react", "javascript")
    ]

    result = service.resolve_dependencies(
        str(repository), [], imports
    )

    assert result["external_dependencies"] == 1
    assert result["imports"][0]["dependency_type"] == "external"


def test_classifies_missing_javascript_relative_import_as_unresolved(
    service, repository
):
    imports = [
        make_import("src/app.js", "./missing", "javascript")
    ]

    result = service.resolve_dependencies(
        str(repository), [], imports
    )

    assert result["unresolved_dependencies"] == 1
    assert result["imports"][0]["is_resolved"] is False


def test_resolves_java_class_import(service, repository):
    files = [
        {
            "file_path": "src/com/example/User.java",
            "grammar": "java",
            "package_name": "com.example"
        }
    ]

    imports = [
        make_import(
            "src/com/example/App.java",
            "com.example.User",
            "java"
        )
    ]

    result = service.resolve_dependencies(
        str(repository), files, imports
    )

    assert result["internal_dependencies"] == 1
    assert result["imports"][0]["target_file"] == (
        "src/com/example/User.java"
    )


def test_resolves_java_wildcard_import(service, repository):
    files = [
        {
            "file_path": "src/com/example/User.java",
            "grammar": "java",
            "package_name": "com.example"
        },
        {
            "file_path": "src/com/example/Order.java",
            "grammar": "java",
            "package_name": "com.example"
        }
    ]

    imports = [
        make_import(
            "src/App.java",
            "com.example.*",
            "java"
        )
    ]

    result = service.resolve_dependencies(
        str(repository), files, imports
    )

    dependency = result["imports"][0]

    assert result["internal_dependencies"] == 1
    assert dependency["dependency_type"] == "internal"
    assert set(dependency["targets"]) == {
        "src/com/example/User.java",
        "src/com/example/Order.java"
    }


def test_classifies_java_standard_library_as_external(
    service, repository
):
    imports = [
        make_import("src/App.java", "java.util.List", "java")
    ]

    result = service.resolve_dependencies(
        str(repository), [], imports
    )

    assert result["external_dependencies"] == 1
    assert result["imports"][0]["dependency_type"] == "external"


def test_resolves_python_internal_module(service, repository):
    files = [
        {"file_path": "app.py", "grammar": "python"},
        {"file_path": "utils.py", "grammar": "python"}
    ]

    imports = [
        make_import("app.py", "utils", "python")
    ]

    result = service.resolve_dependencies(
        str(repository), files, imports
    )

    assert result["internal_dependencies"] == 1
    assert result["imports"][0]["target_file"] == "utils.py"


def test_resolves_python_relative_import(service, repository):
    files = [
        {"file_path": "app/main.py", "grammar": "python"},
        {"file_path": "app/utils.py", "grammar": "python"}
    ]

    imports = [
        make_import("app/main.py", ".utils", "python")
    ]

    result = service.resolve_dependencies(
        str(repository), files, imports
    )

    assert result["internal_dependencies"] == 1
    assert result["imports"][0]["target_file"] == "app/utils.py"


def test_resolves_python_imported_names(service, repository):
    files = [
        {"file_path": "app.py", "grammar": "python"},
        {"file_path": "utils/helper.py", "grammar": "python"}
    ]

    imports = [
        make_import(
            "app.py",
            "utils",
            "python",
            ["helper"]
        )
    ]

    result = service.resolve_dependencies(
        str(repository), files, imports
    )

    assert result["internal_dependencies"] == 1
    assert result["imports"][0]["target_file"] == (
        "utils/helper.py"
    )


def test_classifies_python_standard_library_as_external(
    service, repository
):
    imports = [
        make_import("app.py", "os", "python")
    ]

    result = service.resolve_dependencies(
        str(repository), [], imports
    )

    assert result["external_dependencies"] == 1
    assert result["imports"][0]["dependency_type"] == "external"


def test_classifies_missing_python_module_as_unresolved(
    service, repository
):
    imports = [
        make_import("app.py", "missing_module", "python")
    ]

    result = service.resolve_dependencies(
        str(repository), [], imports
    )

    assert result["unresolved_dependencies"] == 1
    assert result["imports"][0]["is_resolved"] is False


def test_resolves_cpp_local_include(service, repository):
    files = [
        {"file_path": "src/main.cpp", "grammar": "cpp"},
        {"file_path": "src/utils.h", "grammar": "cpp"}
    ]

    imports = [
        make_import("src/main.cpp", "utils.h", "cpp")
    ]

    result = service.resolve_dependencies(
        str(repository), files, imports
    )

    assert result["internal_dependencies"] == 1
    assert result["imports"][0]["target_file"] == "src/utils.h"


def test_classifies_cpp_system_include_as_external(
    service, repository
):
    imports = [
        make_import("src/main.cpp", "<iostream>", "cpp")
    ]

    result = service.resolve_dependencies(
        str(repository), [], imports
    )

    assert result["external_dependencies"] == 1
    assert result["imports"][0]["dependency_type"] == "external"


def test_invalid_repository_path_is_rejected(service, tmp_path):
    invalid_path = tmp_path / "does-not-exist"

    with pytest.raises(
        ValueError,
        match="A valid repository directory is required"
    ):
        service.resolve_dependencies(
            str(invalid_path), [], []
        )


def test_returns_correct_dependency_counts(service, repository):
    files = [
        {"file_path": "app.js", "grammar": "javascript"},
        {"file_path": "utils.js", "grammar": "javascript"}
    ]

    imports = [
        make_import("app.js", "./utils", "javascript"),
        make_import("app.js", "react", "javascript"),
        make_import("app.js", "./missing", "javascript")
    ]

    result = service.resolve_dependencies(
        str(repository), files, imports
    )

    assert result["total_imports"] == 3
    assert result["internal_dependencies"] == 1
    assert result["external_dependencies"] == 1
    assert result["unresolved_dependencies"] == 1
    assert len(result["imports"]) == 3


def test_does_not_modify_original_import_records(service, repository):
    original_import = make_import(
        "app.js", "react", "javascript"
    )

    service.resolve_dependencies(
        str(repository), [], [original_import]
    )

    assert "dependency_type" not in original_import
    assert "is_resolved" not in original_import
