
from pathlib import Path

from app.analysis.repository_parsing_service import RepositoryParsingService


def main():

    service = RepositoryParsingService()

    repository_id = "c7f2c9aa-675f-4f66-924b-5534e319e942"

    repository_path = (
        Path(__file__).resolve().parents[3]
        / "workspace"
        / "repositories"
        / repository_id
    )

    if not repository_path.exists():
        raise FileNotFoundError(
            f"Test repository not found: {repository_path}"
        )

    result = service.parse_repository(str(repository_path))

    print("========== REPOSITORY PARSER TEST ==========")

    print("Repository:", result["repository_path"])
    print("Files Discovered:", result["total_files_discovered"])
    print("Files Parsed:", result["total_files_parsed"])
    print("Syntax Errors:", result["total_syntax_errors"])
    print("Files Skipped:", result["total_files_skipped"])

    print("\nLanguage Statistics:")

    for language, statistics in result["language_statistics"].items():
        print(language, ":", statistics)

    print("\nParsed Files:")

    for file in result["files"]:
        print(
            file["file_path"],
            "|",
            file["language"],
            "| Syntax Errors:",
            file["has_syntax_errors"]
        )

    print("============================================")


if __name__ == "__main__":
    main()
