import pytest

from app.core.language_registry import LanguageRegistry


@pytest.mark.parametrize(
    "extension, expected_name, expected_grammar",
    [
        (".java", "Java", "java"),
        (".py", "Python", "python"),
        (".cpp", "C++", "cpp"),
        (".cc", "C++", "cpp"),
        (".js", "JavaScript", "javascript"),
        (".ts", "TypeScript", "typescript"),
        (".go", "Go", "go"),
    ],
)
def test_get_language_returns_correct_metadata(
    extension, expected_name, expected_grammar
):
    result = LanguageRegistry.get_language(extension)

    assert result is not None
    assert result["name"] == expected_name
    assert result["grammar"] == expected_grammar


def test_extension_lookup_is_case_insensitive():
    assert LanguageRegistry.get_language(".JAVA")["name"] == "Java"


@pytest.mark.parametrize("extension", ["", ".txt", ".html", None])
def test_unsupported_extension_returns_none(extension):
    assert LanguageRegistry.get_language(extension) is None


@pytest.mark.parametrize(
    "extension",
    [".java", ".py", ".cpp", ".cc", ".js", ".ts", ".go"],
)
def test_supported_extensions_are_recognized(extension):
    assert LanguageRegistry.is_supported(extension) is True


def test_unsupported_extension_is_not_supported():
    assert LanguageRegistry.is_supported(".txt") is False


def test_get_supported_extensions_returns_all_registered_extensions():
    extensions = LanguageRegistry.get_supported_extensions()

    assert set(extensions) == {
        ".java", ".py", ".cpp", ".cc", ".js", ".ts", ".go"
    }
