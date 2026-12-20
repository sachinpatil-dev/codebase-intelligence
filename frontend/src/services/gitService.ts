import type {
  GitComparisonResponse,
  GitFetchResponse,
  GitImpactResponse,
  GitFileDiffResponse,
} from '../types/git'
const API_BASE_URL = '/api/v1/repositories'

async function handleResponse<T>(response: Response): Promise<T> {
  if (!response.ok) {
    let message = `Request failed with status ${response.status}`

    try {
      const body = await response.json()
      message = body.message || body.detail || body.error || message
    } catch {
      // Keep the default HTTP error message.
    }

    throw new Error(message)
  }

  return response.json() as Promise<T>
}

export async function fetchGitHistory(
  repositoryId: string,
  depth = 50,
): Promise<GitFetchResponse> {
  const response = await fetch(
    `${API_BASE_URL}/${encodeURIComponent(repositoryId)}/git/fetch?depth=${depth}`,
    { method: 'POST' },
  )

  return handleResponse<GitFetchResponse>(response)
}

export async function compareGitCommits(
  repositoryId: string,
  base: string,
  head: string,
): Promise<GitComparisonResponse> {
  const params = new URLSearchParams({ base, head })

  const response = await fetch(
    `${API_BASE_URL}/${encodeURIComponent(repositoryId)}/git/compare?${params.toString()}`,
  )

  return handleResponse<GitComparisonResponse>(response)
}

export async function analyzeGitImpact(
  repositoryId: string,
  base: string,
  head: string,
): Promise<GitImpactResponse> {
  const params = new URLSearchParams({ base, head })

  const response = await fetch(
    `${API_BASE_URL}/${encodeURIComponent(repositoryId)}/git/impact?${params.toString()}`,
  )

  return handleResponse<GitImpactResponse>(response)
}
 

export async function fetchGitFileDiff(
  repositoryId: string,
  base: string,
  head: string,
  filePath: string,
): Promise<GitFileDiffResponse> {
  const params = new URLSearchParams({
    base,
    head,
    filePath,
  })

  const response = await fetch(
    `${API_BASE_URL}/${encodeURIComponent(repositoryId)}/git/diff?${params.toString()}`,
  )

  return handleResponse<GitFileDiffResponse>(response)
}