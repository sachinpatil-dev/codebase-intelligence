
export interface Project {
  id: string
  name: string
  description: string
  primaryLanguage: string
  repositoryUrl: string | null
  createdAt: string
  updatedAt: string
}

export interface ProjectPage {
  content: Project[]
  totalElements: number
  totalPages: number
  number: number
  size: number
  first: boolean
  last: boolean
  empty: boolean
}
