
from pathlib import Path

from fastapi import FastAPI, HTTPException
from pydantic import BaseModel, Field

from app.core.language_registry import LanguageRegistry
from app.analysis.code_parsing_service import CodeParsingService
from app.analysis.ast_extraction_service import ASTExtractionService
from app.analysis.repository_parsing_service import RepositoryParsingService


app = FastAPI(
    title="Codebase Intelligence Parser Worker",
    description="Tree-sitter based source code analysis service",
    version="1.0.0"
)

code_parsing_service = CodeParsingService()
ast_extraction_service = ASTExtractionService()
repository_parsing_service = RepositoryParsingService()


class FileParseRequest(BaseModel):
    file_name: str = Field(min_length=1, max_length=255)
    source_code: str = Field(min_length=1, max_length=2_000_000)


class RepositoryParseRequest(BaseModel):
    repository_path: str = Field(min_length=1, max_length=1000)


@app.get("/health")
def health_check():

    return {
        "status": "UP",
        "service": "parser-worker"
    }


@app.get("/api/v1/languages")
def get_supported_languages():

    return {
        "supported_extensions": (
            LanguageRegistry.get_supported_extensions()
        )
    }


@app.post("/api/v1/parse/file")
def parse_file(request: FileParseRequest):

    try:
        result = code_parsing_service.parse_file(
            request.file_name,
            request.source_code
        )

        syntax_tree = result["syntax_tree"]

        if result["grammar"] == "java":

            result["ast"] = {
                "declarations": (
                    ast_extraction_service.extract_java_declarations(
                        syntax_tree
                    )
                ),
                "methods": (
                    ast_extraction_service.extract_java_methods(
                        syntax_tree
                    )
                ),
                "fields": (
                    ast_extraction_service.extract_java_fields(
                        syntax_tree
                    )
                ),
                "inheritance": (
                    ast_extraction_service.extract_java_inheritance(
                        syntax_tree
                    )
                )
            }

        result.pop("syntax_tree", None)

        return result

    except ValueError as error:
        raise HTTPException(
            status_code=400,
            detail=str(error)
        )


@app.post("/api/v1/parse/repository")
def parse_repository(request: RepositoryParseRequest):

    repository_path = Path(request.repository_path).resolve()

    workspace_path = (
        Path(__file__).resolve().parents[2] / "workspace" / "repositories"
    ).resolve()

    if not repository_path.is_relative_to(workspace_path):
        raise HTTPException(
            status_code=403,
            detail="Repository path is outside the permitted workspace"
        )

    try:
        result = repository_parsing_service.parse_repository(
            str(repository_path)
        )

        return result

    except FileNotFoundError:
        raise HTTPException(
            status_code=404,
            detail="Repository not found"
        )

    except ValueError as error:
        raise HTTPException(
            status_code=400,
            detail=str(error)
        )
