export interface GitFetchResponse {
  repositoryId: string
  repositoryName: string
  remote: string
  branch: string
  requestedDepth: number
  latestFetchedCommit: string
  message: string
}

export interface GitFileChange {
  changeType: string
  oldPath: string | null
  newPath: string | null
  additions: number
  deletions: number
}

export interface GitComparisonResponse {
  repositoryId: string
  repositoryName: string
  baseCommit: string
  headCommit: string
  totalChangedFiles: number
  totalAddedFiles: number
  totalModifiedFiles: number
  totalDeletedFiles: number
  totalRenamedFiles: number
  totalAdditions: number
  totalDeletions: number
  changes: GitFileChange[]
}

export interface GitImpactFile {
  filePath: string
  fileName: string
  language: string
  impactDepth: number
  impactType: string
  testFile: boolean
}

export interface TestCoverageImpact {
  productionFilePath: string
  productionFileName: string
  language: string
  hasAffectedTests: boolean
  affectedTestFiles: GitImpactFile[]
}

export interface GitImpactResponse {
  repositoryId: string
  repositoryName: string
  baseCommit: string
  headCommit: string
  totalChangedFiles: number
  totalAnalyzedChangedFiles: number
  totalUnanalyzedChangedFiles: number
  totalIgnoredChangedFiles: number
  totalAffectedFiles: number
  totalAffectedTestFiles: number
  totalDirectDependencies: number
  totalTransitiveDependencies: number
  maximumImpactDepth: number
  riskScore: number
  riskLevel: string
  changes: GitFileChange[]
  affectedFiles: GitImpactFile[]
  affectedTestFiles: GitImpactFile[]
  recommendedActions: string[]
  totalChangedProductionFiles: number
  totalProductionFilesWithTests: number
  totalProductionFilesWithoutTests: number
  testCoverageImpacts: TestCoverageImpact[]
}

export interface GitFileDiffResponse {
  repositoryId: string
  repositoryName: string
  baseCommit: string
  headCommit: string
  changeType: string
  oldPath: string | null
  newPath: string | null
  oldContent: string | null
  newContent: string | null
  patch: string | null
  binary: boolean
  contentAvailable: boolean
  message: string
}