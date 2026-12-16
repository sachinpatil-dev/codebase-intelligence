# Codebase Intelligence Platform

A multi-language code intelligence platform that analyzes software repositories, maps dependencies, identifies relationships between source files, and evaluates the potential impact of code changes.

The platform combines custom static analysis, syntax-tree extraction, dependency intelligence, and change impact analysis to help developers understand complex codebases. Its architecture is designed to support future AI-powered capabilities.

## Overview

Understanding an unfamiliar software repository can be difficult. Dependencies are spread across files, architectural relationships are not always obvious, and changes to one component can affect multiple parts of a system.

Codebase Intelligence aims to solve this problem by providing a centralized view of repository structure, dependency relationships, and change impact.

## Core Features

- **Repository Management:** Register, clone, and manage GitHub repositories.
- **Multi-language Parsing:** Parse Java, Python, C++, JavaScript, TypeScript, and Go source files.
- **Syntax Analysis:** Detect syntax errors while continuing repository analysis.
- **AST Extraction:** Extract Java declarations, methods, constructors, fields, and inheritance relationships.
- **Source Structure Intelligence:** Explore extracted Java code structures through the frontend.
- **Dependency Extraction:** Identify imports and references between source files.
- **Dependency Resolution:** Classify dependencies as internal, external, or unresolved.
- **Dependency Graph:** Visualize relationships between source files.
- **Change Impact Analysis:** Identify directly and transitively affected files when a source file changes.
- **Code Metrics:** Analyze source files, lines of code, comments, and language distribution.

## Technology Stack

| Component | Technologies |
|---|---|
| Backend | Java 21, Spring Boot |
| Parser Worker | Python, FastAPI, Tree-sitter |
| Frontend | React, TypeScript, Vite |
| Styling | Tailwind CSS |
| Dependency Visualization | React Flow |
| Build Tools | Maven, npm |
| Version Control | Git, JGit |

## Architecture

The platform uses a modular architecture with three primary components:

```text
React Frontend (React + TypeScript + Vite)
                  |
                  v
          Spring Boot API
             /       \
            v         v
    Repository     Parser Worker
    Management    (Python + FastAPI)
       (JGit)       (Tree-sitter)
                       |
                       v
                Code Analysis
             - AST Extraction
             - Dependency Extraction
             - Dependency Resolution
```

## Supported Languages

| Language | Extension |
|---|---|
| Java | `.java` |
| Python | `.py` |
| C++ | `.cpp`, `.cc` |
| JavaScript | `.js` |
| TypeScript | `.ts` |
| Go | `.go` |

## Project Structure

```text
codebase-intelligence/
|-- backend/
|   |-- src/
|   |-- pom.xml
|   `-- mvnw
|
|-- frontend/
|   |-- src/
|   |-- public/
|   `-- package.json
|
|-- parser-worker/
|   |-- app/
|   |-- tests/
|   |-- requirements.txt
|   `-- README.md
|
|-- .gitignore
`-- README.md
```

## Getting Started

### Prerequisites

- Java 21
- Maven
- Python 3
- Node.js and npm
- Git
- PostgreSQL

### 1. Clone the repository

```bash
git clone https://github.com/sachinpatil-dev/codebase-intelligence.git
cd codebase-intelligence
```

### 2. Configure PostgreSQL

Create a PostgreSQL database named `codebase_intelligence`.

The backend uses environment variables for database and application credentials. Configure these variables in your terminal before starting the backend:

- `DB_URL`
- `DB_USERNAME`
- `DB_PASSWORD`
- `APP_USERNAME`
- `APP_PASSWORD`

Do not commit passwords or other credentials to Git.

### 3. Start the Backend

Open a terminal at the project root:

```powershell
cd backend
mvn.cmd spring-boot:run
```

The backend runs at `http://localhost:8081`.

### 4. Start the Parser Worker

Open another terminal at the project root:

```powershell
python -m venv parser-worker/venv

.\parser-worker\venv\Scripts\python.exe -m pip install -r .\parser-worker\requirements.txt

$env:PYTHONPATH = ".\parser-worker"

.\parser-worker\venv\Scripts\python.exe -m uvicorn app.main:app --app-dir .\parser-worker --host 127.0.0.1 --port 8001
```

The parser worker runs at `http://127.0.0.1:8001`.

### 5. Start the Frontend

Open another terminal at the project root:

```bash
cd frontend
npm install
npm run dev
```

The frontend development server runs at:

`http://localhost:5173`

## API Documentation

The backend exposes REST APIs for:

- Project management
- Repository registration and cloning
- Repository analysis
- Dependency graph retrieval
- Change impact analysis

The parser worker provides interactive API documentation at:

`http://127.0.0.1:8001/docs`

## Development Status

The project is under active development.

Implemented capabilities include repository management, multi-language parsing, Java AST extraction, dependency extraction and resolution, dependency graph generation, source structure exploration, code metrics, and change impact analysis.

Further development focuses on improving analysis accuracy, expanding code intelligence capabilities, enhancing the frontend experience, and integrating advanced AI-powered features.

## Future Enhancements

- AI-powered code explanations
- Semantic code search
- Architecture and design pattern detection
- Advanced code quality insights
- Intelligent change risk assessment
- Automated pull request impact analysis

## Author

Developed as an independent software engineering project.

---

**Codebase Intelligence Platform** - Making complex codebases easier to understand.
