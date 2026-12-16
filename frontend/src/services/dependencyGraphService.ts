
import type { DependencyGraphResponse } from '../types/dependencyGraph'

const API_BASE_URL = '/api/v1/repositories'

export async function getDependencyGraph(
  repositoryId: string
): Promise<DependencyGraphResponse> {
  const response = await fetch(
    `${API_BASE_URL}/${encodeURIComponent(repositoryId)}/dependencies/graph`
  )

  if (!response.ok) {
    const message = await response.text()
    throw new Error(message || 'Failed to load dependency graph')
  }

  return response.json()
}
