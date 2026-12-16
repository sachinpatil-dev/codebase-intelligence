
export interface DependencyNode {
  id: string
  filePath: string
  fileName: string
  language: string
  fileSizeBytes: number
  totalLines: number
  codeLines: number
  commentLines: number
  blankLines: number
}

export interface DependencyEdge {
  id: string
  source: string
  target: string
  importPath: string
  importType: string
  dependencyType: string
  startLine: number
  endLine: number
}

export interface DependencyGraphResponse {
  repositoryId: string
  repositoryName: string
  totalNodes: number
  totalEdges: number
  totalImports: number
  totalInternalDependencies: number
  totalExternalDependencies: number
  totalUnresolvedDependencies: number
  nodes: DependencyNode[]
  edges: DependencyEdge[]
}
