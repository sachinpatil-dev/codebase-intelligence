# Codebase Intelligence — Frontend

The frontend application for the Codebase Intelligence Platform, built using React and TypeScript.

## Technology Stack

- React 19
- TypeScript
- Vite
- Tailwind CSS
- React Router
- TanStack Query
- React Flow
- Recharts
- Lucide React

## Features

- Project management dashboard
- Repository management
- Repository analysis interface
- Interactive dependency graph visualization
- Change impact analysis interface
- Codebase metrics and insights

## Getting Started

### Prerequisites

- Node.js
- npm

### Installation

From the frontend directory:

```bash
npm install
```

### Development Server

```bash
npm run dev
```

The application is available at:

`http://localhost:5173`

### Production Build

```bash
npm run build
```

### Linting

```bash
npm run lint
```

## Project Structure

```text
src/
├── assets/
├── components/
├── pages/
├── services/
├── types/
├── App.tsx
├── App.css
├── index.css
└── main.tsx
```

## Backend Integration

The frontend communicates with the Spring Boot backend through the Vite development proxy.

The backend API is expected at:

`http://localhost:8081`

## Project

Part of the Codebase Intelligence Platform, an independent software engineering project.