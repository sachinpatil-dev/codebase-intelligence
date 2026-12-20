import pytest

from pathlib import Path

from app.analysis.repository_parsing_service import RepositoryParsingService


@pytest.fixture
def service():
    return RepositoryParsingService()


def create_file(root, relative_path, content):
    file_path = root / relative_path
    file_path.parent.mkdir(parents=True, exist_ok=True)
    file_path.write_text(content, encoding="utf-8")
    return file_path


def test_parse_empty_repository(service, tmp_path):
    result = service.parse_repository(str(tmp_path))

    assert result["total_files_discovered"] == 0
    assert result["total_files_parsed"] == 0
    assert result["total_syntax_errors"] == 0
    assert result["total_files_skipped"] == 0
    assert result["files"] == []
    assert result["language_statistics"] == {}


def test_parse_repository_with_java_file(service, tmp_path):
    create_file(
        tmp_path,
        "Main.java",
        """
        package com.example;

        public class Main {
            public void run() {}
        }
        """
    )

    result = service.parse_repository(str(tmp_path))

    assert result["total_files_discovered"] == 1
    assert result["total_files_parsed"] == 1
    assert result["total_files_skipped"] == 0

    parsed_file = result["files"][0]

    assert parsed_file["file_path"] == "Main.java"
    assert parsed_file["grammar"] == "java"
    assert parsed_file["package_name"] == "com.example"
    assert "ast" in parsed_file
    assert "declarations" in parsed_file["ast"]
    assert "methods" in parsed_file["ast"]
    assert "fields" in parsed_file["ast"]
    assert "inheritance" in parsed_file["ast"]


def test_parse_java_file_without_package(service, tmp_path):
    create_file(
        tmp_path,
        "Main.java",
        """
        public class Main {
            public void run() {}
        }
        """
    )

    result = service.parse_repository(str(tmp_path))

    assert result["total_files_parsed"] == 1
    assert result["files"][0]["package_name"] is None


def test_parse_multiple_supported_languages(service, tmp_path):
    create_file(
        tmp_path,
        "Main.java",
        "class Main {}"
    )

    create_file(
        tmp_path,
        "script.py",
        "def hello():\n    return 'hello'\n"
    )

    create_file(
        tmp_path,
        "script.js",
        "function hello() { return 'hello'; }\n"
    )

    create_file(
        tmp_path,
        "main.cpp",
        "int main() { return 0; }\n"
    )

    result = service.parse_repository(str(tmp_path))

    assert result["total_files_discovered"] == 4
    assert result["total_files_parsed"] == 4

    languages = result["language_statistics"]

    assert languages["Java"]["files"] == 1
    assert languages["Python"]["files"] == 1
    assert languages["JavaScript"]["files"] == 1
    assert languages["C++"]["files"] == 1


def test_ignored_directories_are_not_parsed(service, tmp_path):
    create_file(tmp_path, "Main.java", "class Main {}")

    ignored_directories = [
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
    ]

    for directory in ignored_directories:
        create_file(
            tmp_path,
            f"{directory}/Ignored.java",
            "class Ignored {}"
        )

    result = service.parse_repository(str(tmp_path))

    assert result["total_files_discovered"] == 1
    assert result["total_files_parsed"] == 1
    assert result["files"][0]["file_path"] == "Main.java"


def test_unsupported_extensions_are_ignored(service, tmp_path):
    create_file(tmp_path, "Main.java", "class Main {}")
    create_file(tmp_path, "README.md", "# Documentation")
    create_file(tmp_path, "config.json", "{}")
    create_file(tmp_path, "styles.css", "body {}")

    result = service.parse_repository(str(tmp_path))

    assert result["total_files_discovered"] == 1
    assert result["total_files_parsed"] == 1


def test_oversized_file_is_skipped(service, tmp_path):
    create_file(
        tmp_path,
        "Main.java",
        "x" * (service.MAX_FILE_SIZE + 1)
    )

    result = service.parse_repository(str(tmp_path))

    assert result["total_files_discovered"] == 1
    assert result["total_files_parsed"] == 0
    assert result["total_files_skipped"] == 1


def test_file_size_is_included_in_result(service, tmp_path):
    source = "class Main {}"

    create_file(tmp_path, "Main.java", source)

    result = service.parse_repository(str(tmp_path))

    assert result["files"][0]["file_size_bytes"] == len(
        source.encode("utf-8")
    )


def test_syntax_errors_are_counted(service, tmp_path):
    create_file(
        tmp_path,
        "Broken.java",
        "class Broken {"
    )

    result = service.parse_repository(str(tmp_path))

    assert result["total_files_discovered"] == 1
    assert result["total_files_parsed"] == 1
    assert result["total_syntax_errors"] == 1
    assert result["language_statistics"]["Java"]["syntax_errors"] == 1


def test_valid_file_has_no_syntax_errors(service, tmp_path):
    create_file(
        tmp_path,
        "Main.java",
        "class Main {}"
    )

    result = service.parse_repository(str(tmp_path))

    assert result["total_syntax_errors"] == 0
    assert result["language_statistics"]["Java"]["syntax_errors"] == 0


def test_nested_file_path_uses_forward_slashes(service, tmp_path):
    create_file(
        tmp_path,
        "src/main/java/Main.java",
        "class Main {}"
    )

    result = service.parse_repository(str(tmp_path))

    assert result["files"][0]["file_path"] == "src/main/java/Main.java"


def test_missing_repository_raises_file_not_found(service, tmp_path):
    missing_path = tmp_path / "does-not-exist"

    with pytest.raises(FileNotFoundError):
        service.parse_repository(str(missing_path))


def test_file_path_instead_of_directory_raises_value_error(
    service,
    tmp_path
):
    file_path = create_file(
        tmp_path,
        "Main.java",
        "class Main {}"
    )

    with pytest.raises(ValueError):
        service.parse_repository(str(file_path))


def test_dependency_analysis_is_returned(service, tmp_path):
    create_file(
        tmp_path,
        "Main.java",
        """
        package com.example;

        import java.util.List;

        class Main {
            List<String> names;
        }
        """
    )

    result = service.parse_repository(str(tmp_path))

    assert "dependency_analysis" in result
    assert result["dependency_analysis"] is not None


def test_repository_path_is_resolved(service, tmp_path):
    result = service.parse_repository(str(tmp_path))

    assert result["repository_path"] == str(tmp_path.resolve())


def test_empty_java_package_declaration_returns_no_package(service, tmp_path):
    create_file(
        tmp_path,
        "Main.java",
        "class Main {}"
    )

    result = service.parse_repository(str(tmp_path))

    assert result["files"][0]["package_name"] is None
