
export interface Repository {
  id: string
  projectId: string
  name: string
  repositoryUrl: string
  defaultBranch: string
  primaryLanguage: string | null
  status: string
  createdAt: string
  updatedAt: string
}

export interface RepositoryPage {
  content: Repository[]
  totalElements: number
  totalPages: number
  number: number
  size: number
  first: boolean
  last: boolean
  empty: boolean
}

export interface RegisterRepositoryRequest {
  name: string
  repositoryUrl: string
  defaultBranch: string
  projectId: string
}

export interface RepositoryAnalysis {
  repositoryId: string
  repositoryName: string
  totalSourceFiles: number
  totalSourceCodeSizeBytes: number
  totalLines: number
  totalCodeLines: number
  totalCommentLines: number
  totalBlankLines: number
  parserAnalysis: ParserAnalysis | null
  codeLinePercentage: number
  commentLinePercentage: number
  codeToCommentRatio: number
  averageLinesPerFile: number
  languageDistribution: Record<string, number>
  languageSourceCodeSizeBytes: Record<string, number>
  extensionDistribution: Record<string, number>
  extensionSourceCodeSizeBytes: Record<string, number>
  largestFiles: SourceFile[]
  sourceFiles: SourceFile[]
}

export interface SourceFile {
  filePath: string
  fileName: string
  extension: string
  language: string
  sizeInBytes: number
  totalLines: number
  codeLines: number
  commentLines: number
  blankLines: number
}

export interface ParserAnalysis {
  repository_path: string
  total_files_discovered: number
  total_files_parsed: number
  total_syntax_errors: number
  total_files_skipped: number
  language_statistics: Record<string, ParserLanguageStatistics>
  files: ParsedSourceFile[]
  dependency_analysis: ParserDependencyAnalysis
}

export interface ParserLanguageStatistics {
  total_files: number
  syntax_errors: number
}

export interface ParserDependencyAnalysis {
  total_imports: number
  internal_dependencies: number
  external_dependencies: number
  unresolved_dependencies: number
  imports: ParserDependencyImport[]
}

export interface ParserDependencyImport {
  source_file: string
  imported_name: string
  imported_names?: string[]
  import_type: string
  target_file: string | null
  dependency_type: string
  line_number: number
}

export interface ParsedSourceFile {
  file_name: string
  extension: string
  language: string
  grammar: string
  root_node_type: string
  has_syntax_errors: boolean
  file_path: string
  file_size_bytes: number
  ast: JavaAST | null
}

export interface JavaAST {
  declarations: JavaDeclarations
  methods: JavaMethods
  fields: JavaFields
  inheritance: JavaInheritance
}

export interface JavaDeclarations {
  total_declarations: number
  total_classes: number
  total_interfaces: number
  total_enums: number
  total_records: number
  total_annotations: number
  declarations: JavaDeclaration[]
}

export interface JavaDeclaration {
  name: string
  type: string
  start_line: number
  end_line: number
  parent_name: string | null
}

export interface JavaMethods {
  total_methods: number
  total_constructors: number
  methods: JavaMethod[]
}

export interface JavaMethod {
  name: string
  type: string
  parent_name: string | null
  return_type: string | null
  parameters: JavaParameter[]
  modifiers: string[]
  access_modifier: string
  is_static: boolean
  is_abstract: boolean
  has_body: boolean
  start_line: number
  end_line: number
}

export interface JavaParameter {
  name: string
  type: string
}

export interface JavaFields {
  total_fields: number
  fields: JavaField[]
}

export interface JavaField {
  name: string
  data_type: string
  parent_name: string | null
  modifiers: string[]
  access_modifier: string
  is_static: boolean
  is_final: boolean
  start_line: number
  end_line: number
}

export interface JavaInheritance {
  total_types: number
  types: JavaInheritanceType[]
}

export interface JavaInheritanceType {
  name: string
  type: string
  superclass: string | null
  implemented_interfaces: string[]
  extended_interfaces: string[]
}
