
import type {
  RegisterRepositoryRequest,
  Repository,
  RepositoryAnalysis,
  RepositoryPage,
} from '../types/repository'

const API_BASE_URL = '/api/v1/repositories'

export interface SourceFileContent {
  repositoryId: string
  filePath: string
  fileName: string
  language: string
  sizeInBytes: number
  content: string
}

export interface ImpactFile {
  filePath: string
  fileName: string
  language: string
  impactDepth: number
  impactType: 'DIRECT' | 'TRANSITIVE'
  testFile: boolean
}

export interface ChangeImpactResponse {
  repositoryId: string
  repositoryName: string
  changedFilePath: string
  changedFileName: string
  totalAffectedFiles: number
  totalDirectDependencies: number
  totalTransitiveDependencies: number
  maximumImpactDepth: number
  riskScore: number
  riskLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL'
  totalAffectedTestFiles: number
  affectedFiles: ImpactFile[]
  affectedTestFiles: ImpactFile[]
  recommendedActions: string[]
}

async function getErrorMessage(
  response: Response,
  fallback: string,
): Promise<string> {
  try {
    const data = await response.json()
    return data.message || data.detail || data.error || fallback
  } catch {
    return fallback
  }
}

export async function getRepositories(
  page = 0,
  size = 100,
): Promise<RepositoryPage> {
  const response = await fetch(
    `${API_BASE_URL}?page=${page}&size=${size}`,
  )

  if (!response.ok) {
    throw new Error(
      await getErrorMessage(
        response,
        `Failed to fetch repositories (${response.status})`,
      ),
    )
  }

  return response.json() as Promise<RepositoryPage>
}

export async function getRepositoryById(
  id: string,
): Promise<Repository> {
  const response = await fetch(`${API_BASE_URL}/${id}`)

  if (!response.ok) {
    throw new Error(
      await getErrorMessage(
        response,
        `Failed to fetch repository (${response.status})`,
      ),
    )
  }

  return response.json() as Promise<Repository>
}

export async function registerRepository(
  repository: RegisterRepositoryRequest,
): Promise<Repository> {
  const response = await fetch(API_BASE_URL, {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    body: JSON.stringify(repository),
  })

  if (!response.ok) {
    throw new Error(
      await getErrorMessage(
        response,
        `Failed to register repository (${response.status})`,
      ),
    )
  }

  return response.json() as Promise<Repository>
}

export async function cloneRepository(
  id: string,
): Promise<Repository> {
  const response = await fetch(`${API_BASE_URL}/${id}/clone`, {
    method: 'POST',
  })

  if (!response.ok) {
    throw new Error(
      await getErrorMessage(
        response,
        `Failed to clone repository (${response.status})`,
      ),
    )
  }

  return response.json() as Promise<Repository>
}

export async function analyzeRepository(
  id: string,
): Promise<RepositoryAnalysis> {
  const response = await fetch(`${API_BASE_URL}/${id}/analyze`, {
    method: 'POST',
  })

  if (!response.ok) {
    throw new Error(
      await getErrorMessage(
        response,
        `Failed to analyze repository (${response.status})`,
      ),
    )
  }

  return response.json() as Promise<RepositoryAnalysis>
}

export async function getSourceFileContent(
  repositoryId: string,
  filePath: string,
): Promise<SourceFileContent> {
  const params = new URLSearchParams({ path: filePath })

  const response = await fetch(
    `${API_BASE_URL}/${repositoryId}/files?${params.toString()}`,
  )

  if (!response.ok) {
    throw new Error(
      await getErrorMessage(
        response,
        `Failed to fetch source file (${response.status})`,
      ),
    )
  }

  return response.json() as Promise<SourceFileContent>
}

export async function analyzeChangeImpact(
  repositoryId: string,
  filePath: string,
): Promise<ChangeImpactResponse> {
  const params = new URLSearchParams({ filePath })

  const response = await fetch(
    `${API_BASE_URL}/${repositoryId}/changes/impact?${params.toString()}`,
  )

  if (!response.ok) {
    throw new Error(
      await getErrorMessage(
        response,
        `Failed to analyze change impact (${response.status})`,
      ),
    )
  }

  return response.json() as Promise<ChangeImpactResponse>
}

export async function deleteRepository(id: string): Promise<void> {
  const response = await fetch(`${API_BASE_URL}/${id}`, {
    method: 'DELETE',
  })

  if (!response.ok) {
    throw new Error(
      await getErrorMessage(
        response,
        `Failed to delete repository (${response.status})`,
      ),
    )
  }
}
