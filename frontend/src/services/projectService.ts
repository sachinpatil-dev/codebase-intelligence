
import type { Project, ProjectPage } from '../types/project'

const API_BASE_URL = '/api/v1/projects'

export interface CreateProjectRequest {
  name: string
  description: string
  primaryLanguage: string
  repositoryUrl: string | null
}

export interface UpdateProjectRequest {
  name: string
  description: string
  primaryLanguage: string
  repositoryUrl: string | null
}

export async function getProjects(
  page = 0,
  size = 10,
): Promise<ProjectPage> {
  const response = await fetch(
    `${API_BASE_URL}?page=${page}&size=${size}`,
  )

  if (!response.ok) {
    throw new Error(`Failed to fetch projects (${response.status})`)
  }

  return response.json() as Promise<ProjectPage>
}

export async function getProjectById(id: string): Promise<Project> {
  const response = await fetch(`${API_BASE_URL}/${id}`)

  if (!response.ok) {
    throw new Error(`Failed to fetch project (${response.status})`)
  }

  return response.json() as Promise<Project>
}

export async function createProject(
  project: CreateProjectRequest,
): Promise<Project> {
  const response = await fetch(API_BASE_URL, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(project),
  })

  if (!response.ok) {
    let message = `Failed to create project (${response.status})`

    try {
      const data = await response.json()
      message = data.message || data.detail || data.error || message
    } catch {
      // Keep the default error message.
    }

    throw new Error(message)
  }

  return response.json() as Promise<Project>
}

export async function updateProject(
  id: string,
  project: UpdateProjectRequest,
): Promise<Project> {
  const response = await fetch(`${API_BASE_URL}/${id}`, {
    method: 'PUT',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(project),
  })

  if (!response.ok) {
    let message = `Failed to update project (${response.status})`

    try {
      const data = await response.json()
      message = data.message || data.detail || data.error || message
    } catch {
      // Keep the default error message.
    }

    throw new Error(message)
  }

  return response.json() as Promise<Project>
}

export async function deleteProject(id: string): Promise<void> {
  const response = await fetch(`${API_BASE_URL}/${id}`, {
    method: 'DELETE',
  })

  if (!response.ok) {
    let message = `Failed to delete project (${response.status})`

    try {
      const data = await response.json()
      message = data.message || data.detail || data.error || message
    } catch {
      // Keep the default error message.
    }

    throw new Error(message)
  }
}
