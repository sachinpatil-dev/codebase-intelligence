# Parser Worker

The Parser Worker is the code analysis service of the Codebase Intelligence Platform. It uses Python, FastAPI, and Tree-sitter to parse source code and extract structural information.

## Features

- Multi-language source code parsing.
- Syntax error detection.
- Abstract syntax tree (AST) extraction.
- Import and dependency extraction.
- Internal, external, and unresolved dependency classification.
- Python dependency metadata detection.
- Java, Python, C++, JavaScript, TypeScript, and Go language support.

## Technology Stack

- Python
- FastAPI
- Uvicorn
- Tree-sitter
- Tree-sitter Language Pack

## Setup

From the project root, create and activate a virtual environment if one does not already exist:

```powershell
python -m venv parser-worker/venv
```

Install dependencies:

```powershell
.\parser-worker\venv\Scripts\python.exe -m pip install -r .\parser-worker\requirements.txt
```

## Run the Service

From the project root:

```powershell
$env:PYTHONPATH = ".\parser-worker"

.\parser-worker\venv\Scripts\python.exe -m uvicorn app.main:app --app-dir .\parser-worker --host 127.0.0.1 --port 8001
```

Service URL: `http://127.0.0.1:8001`

API documentation: `http://127.0.0.1:8001/docs`

## Manual Test Scripts

Manual test scripts are stored in `tests/manual/`.

Run an individual script from the project root:

```powershell
$env:PYTHONPATH = ".\parser-worker"

.\parser-worker\venv\Scripts\python.exe .\parser-worker\tests\manual\test_parser.py
```

The scripts are standalone manual checks, not a pytest test suite.

## Project Structure

```text
parser-worker/
├── app/
│   ├── analysis/
│   ├── core/
│   ├── parser/
│   └── main.py
├── tests/
│   └── manual/
├── requirements.txt
└── README.md
```