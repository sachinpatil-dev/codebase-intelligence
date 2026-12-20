
import shutil
import uuid
from pathlib import Path

import pytest
from fastapi.testclient import TestClient

from app import main


@pytest.fixture
def client():
    return TestClient(main.app)


@pytest.fixture
def workspace_repository():
    workspace = (
        Path(main.__file__).resolve().parents[2]
        / "workspace"
        / "repositories"
    )

    workspace.mkdir(parents=True, exist_ok=True)

    repository = workspace / f"api-test-{uuid.uuid4().hex}"
    repository.mkdir()

    try:
        yield repository
    finally:
        shutil.rmtree(repository, ignore_errors=True)


def test_health_check(client):
    response = client.get("/health")

    assert response.status_code == 200
    assert response.json() == {
        "status": "UP",
        "service": "parser-worker",
    }


def test_get_supported_languages(client):
    response = client.get("/api/v1/languages")

    assert response.status_code == 200

    extensions = response.json()["supported_extensions"]

    assert ".java" in extensions
    assert ".py" in extensions
    assert ".cpp" in extensions
    assert ".js" in extensions


def test_parse_java_file(client, monkeypatch):
    syntax_tree = object()

    monkeypatch.setattr(
        main.code_parsing_service,
        "parse_file",
        lambda file_name, source_code: {
            "file_name": file_name,
            "grammar": "java",
            "syntax_tree": syntax_tree,
        },
    )

    monkeypatch.setattr(
        main.ast_extraction_service,
        "extract_java_declarations",
        lambda tree: {"classes": ["Example"]},
    )

    monkeypatch.setattr(
        main.ast_extraction_service,
        "extract_java_methods",
        lambda tree: {"methods": ["run"]},
    )

    monkeypatch.setattr(
        main.ast_extraction_service,
        "extract_java_fields",
        lambda tree: {"fields": ["value"]},
    )

    monkeypatch.setattr(
        main.ast_extraction_service,
        "extract_java_inheritance",
        lambda tree: {"inheritance": []},
    )

    response = client.post(
        "/api/v1/parse/file",
        json={
            "file_name": "Example.java",
            "source_code": "class Example {}",
        },
    )

    assert response.status_code == 200

    data = response.json()

    assert data["file_name"] == "Example.java"
    assert data["grammar"] == "java"

    assert data["ast"] == {
        "declarations": {"classes": ["Example"]},
        "methods": {"methods": ["run"]},
        "fields": {"fields": ["value"]},
        "inheritance": {"inheritance": []},
    }

    assert "syntax_tree" not in data


def test_parse_non_java_file_does_not_extract_java_ast(
    client,
    monkeypatch,
):
    monkeypatch.setattr(
        main.code_parsing_service,
        "parse_file",
        lambda file_name, source_code: {
            "file_name": file_name,
            "grammar": "python",
            "syntax_tree": object(),
        },
    )

    response = client.post(
        "/api/v1/parse/file",
        json={
            "file_name": "example.py",
            "source_code": "print('hello')",
        },
    )

    assert response.status_code == 200

    data = response.json()

    assert data["grammar"] == "python"
    assert "ast" not in data
    assert "syntax_tree" not in data


def test_parse_file_returns_bad_request_on_value_error(
    client,
    monkeypatch,
):
    def raise_value_error(file_name, source_code):
        raise ValueError("Unsupported file extension")

    monkeypatch.setattr(
        main.code_parsing_service,
        "parse_file",
        raise_value_error,
    )

    response = client.post(
        "/api/v1/parse/file",
        json={
            "file_name": "example.xyz",
            "source_code": "some content",
        },
    )

    assert response.status_code == 400
    assert response.json()["detail"] == "Unsupported file extension"


def test_parse_file_rejects_empty_file_name(client):
    response = client.post(
        "/api/v1/parse/file",
        json={
            "file_name": "",
            "source_code": "class Example {}",
        },
    )

    assert response.status_code == 422


def test_parse_file_rejects_empty_source_code(client):
    response = client.post(
        "/api/v1/parse/file",
        json={
            "file_name": "Example.java",
            "source_code": "",
        },
    )

    assert response.status_code == 422


def test_parse_file_rejects_missing_fields(client):
    response = client.post(
        "/api/v1/parse/file",
        json={},
    )

    assert response.status_code == 422


def test_parse_repository_success(
    client,
    monkeypatch,
    workspace_repository,
):
    expected_result = {
        "total_files": 2,
        "parsed_files": 2,
        "failed_files": 0,
    }

    def fake_parse_repository(repository_path):
        assert Path(repository_path) == workspace_repository.resolve()
        return expected_result

    monkeypatch.setattr(
        main.repository_parsing_service,
        "parse_repository",
        fake_parse_repository,
    )

    response = client.post(
        "/api/v1/parse/repository",
        json={
            "repository_path": str(workspace_repository),
        },
    )

    assert response.status_code == 200
    assert response.json() == expected_result


def test_parse_repository_rejects_path_outside_workspace(client):
    response = client.post(
        "/api/v1/parse/repository",
        json={
            "repository_path": str(Path.home()),
        },
    )

    assert response.status_code == 403

    assert response.json()["detail"] == (
        "Repository path is outside the permitted workspace"
    )


def test_parse_repository_returns_not_found(
    client,
    monkeypatch,
    workspace_repository,
):
    def raise_not_found(repository_path):
        raise FileNotFoundError

    monkeypatch.setattr(
        main.repository_parsing_service,
        "parse_repository",
        raise_not_found,
    )

    response = client.post(
        "/api/v1/parse/repository",
        json={
            "repository_path": str(workspace_repository),
        },
    )

    assert response.status_code == 404
    assert response.json()["detail"] == "Repository not found"


def test_parse_repository_returns_bad_request(
    client,
    monkeypatch,
    workspace_repository,
):
    def raise_value_error(repository_path):
        raise ValueError("Invalid repository structure")

    monkeypatch.setattr(
        main.repository_parsing_service,
        "parse_repository",
        raise_value_error,
    )

    response = client.post(
        "/api/v1/parse/repository",
        json={
            "repository_path": str(workspace_repository),
        },
    )

    assert response.status_code == 400
    assert response.json()["detail"] == "Invalid repository structure"


def test_parse_repository_rejects_empty_path(client):
    response = client.post(
        "/api/v1/parse/repository",
        json={
            "repository_path": "",
        },
    )

    assert response.status_code == 422


def test_parse_repository_rejects_missing_path(client):
    response = client.post(
        "/api/v1/parse/repository",
        json={},
    )

    assert response.status_code == 422
