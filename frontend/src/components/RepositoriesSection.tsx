
import { useCallback, useEffect, useState } from 'react'
import {
  Activity,
  AlertCircle,
  Check,
  CheckCircle2,
  Copy,
  ExternalLink,
  FileCode2,
  GitBranch,
  GitCompareArrows,
  Plus,
  RefreshCw,
  Search,
  Trash2,
  X,
} from 'lucide-react'

import {
  analyzeRepository,
  cloneRepository,
  deleteRepository,
  getRepositories,
  getSourceFileContent,
  registerRepository,
} from '../services/repositoryService'

import type { SourceFileContent } from '../services/repositoryService'

import type {
  Repository,
  RepositoryAnalysis,
  SourceFile,
} from '../types/repository'

import DependencyGraphSection from './DependencyGraphSection'
import ChangeImpactSection from './ChangeImpactSection'
import SourceStructureSection from './SourceStructureSection'
import GitIntelligenceSection from './GitIntelligenceSection'
interface RepositoriesSectionProps {
  projectId: string
}

export default function RepositoriesSection({
  projectId,
}: RepositoriesSectionProps) {
  const [repositories, setRepositories] = useState<Repository[]>([])
  const [loading, setLoading] = useState(true)
  const [fileSearch, setFileSearch] = useState('')
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')
  const [showForm, setShowForm] = useState(false)
  const [submitting, setSubmitting] = useState(false)
  const [actionId, setActionId] = useState('')
  const [analysis, setAnalysis] = useState<RepositoryAnalysis | null>(null)

  const [selectedGraphRepositoryId, setSelectedGraphRepositoryId] =
    useState<string | null>(null)

  const [selectedGitRepositoryId, setSelectedGitRepositoryId] =
    useState<string | null>(null)

  const [selectedFile, setSelectedFile] =
    useState<SourceFileContent | null>(null)
  const [fileLoading, setFileLoading] = useState(false)
  const [fileError, setFileError] = useState('')
  const [copied, setCopied] = useState(false)

  const [name, setName] = useState('')
  const [repositoryUrl, setRepositoryUrl] = useState('')
  const [defaultBranch, setDefaultBranch] = useState('main')

  const loadRepositories = useCallback(async () => {
    try {
      setLoading(true)
      setError('')

      const page = await getRepositories(0, 100)

      const projectRepositories = page.content.filter(
        (repository) => repository.projectId === projectId,
      )

      setRepositories(projectRepositories)

      setSelectedGraphRepositoryId((current) =>
        current &&
        projectRepositories.some(
          (repository) =>
            repository.id === current &&
            ['CLONED', 'ANALYZED'].includes(
              repository.status.toUpperCase(),
            ),
        )
          ? current
          : null,
      )
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'Unable to load repositories.',
      )
    } finally {
      setLoading(false)
    }
  }, [projectId])

  useEffect(() => {
    void loadRepositories()
  }, [loadRepositories])

  const handleRegister = async (
    event: React.FormEvent<HTMLFormElement>,
  ) => {
    event.preventDefault()

    try {
      setSubmitting(true)
      setError('')
      setSuccess('')

      await registerRepository({
        name: name.trim(),
        repositoryUrl: repositoryUrl.trim(),
        defaultBranch: defaultBranch.trim(),
        projectId,
      })

      setName('')
      setRepositoryUrl('')
      setDefaultBranch('main')
      setShowForm(false)
      setSuccess('Repository registered successfully.')

      await loadRepositories()
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'Unable to register repository.',
      )
    } finally {
      setSubmitting(false)
    }
  }

  const handleClone = async (repository: Repository) => {
    try {
      setActionId(repository.id)
      setError('')
      setSuccess('')

      await cloneRepository(repository.id)

      setSuccess('Repository cloned successfully.')
      await loadRepositories()
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'Unable to clone repository.',
      )
    } finally {
      setActionId('')
    }
  }

  const handleAnalyze = async (repository: Repository) => {
    try {
      setActionId(repository.id)
      setError('')
      setSuccess('')

      setSelectedFile(null)
      setFileError('')
      setCopied(false)

      const result = await analyzeRepository(repository.id)

      setAnalysis(result)
      setFileSearch('')
      setSuccess('Repository analysis completed.')

      await loadRepositories()
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'Unable to analyze repository.',
      )
    } finally {
      setActionId('')
    }
  }

  const handleDelete = async (repository: Repository) => {
    const confirmed = window.confirm(
      `Delete repository "${repository.name}"? This action cannot be undone.`,
    )

    if (!confirmed) return

    try {
      setActionId(repository.id)
      setError('')
      setSuccess('')

      await deleteRepository(repository.id)

      if (selectedGraphRepositoryId === repository.id) {
        setSelectedGraphRepositoryId(null)
      }

      if (analysis?.repositoryId === repository.id) {
        setAnalysis(null)
        setFileSearch('')
        setSelectedFile(null)
        setFileError('')
      }

      setSuccess('Repository deleted successfully.')
      await loadRepositories()
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'Unable to delete repository.',
      )
    } finally {
      setActionId('')
    }
  }

  const handleViewFile = async (file: SourceFile) => {
    if (!analysis) return

    try {
      setFileLoading(true)
      setFileError('')
      setSelectedFile(null)
      setCopied(false)

      const result = await getSourceFileContent(
        analysis.repositoryId,
        file.filePath,
      )

      setSelectedFile(result)
    } catch (err) {
      setFileError(
        err instanceof Error
          ? err.message
          : 'Unable to load source file.',
      )
    } finally {
      setFileLoading(false)
    }
  }

  const handleGraphFileSelect = async (filePath: string) => {
    if (!selectedGraphRepositoryId) return

    try {
      setFileLoading(true)
      setFileError('')
      setSelectedFile(null)
      setCopied(false)

      const result = await getSourceFileContent(
        selectedGraphRepositoryId,
        filePath,
      )

      setSelectedFile(result)
    } catch (err) {
      setFileError(
        err instanceof Error
          ? err.message
          : 'Unable to load source file.',
      )
    } finally {
      setFileLoading(false)
    }
  }

  const handleCopyFile = async () => {
    if (!selectedFile) return

    try {
      await navigator.clipboard.writeText(selectedFile.content)
      setCopied(true)
    } catch {
      setFileError('Unable to copy source code to clipboard.')
    }
  }

  const handleClosePreview = () => {
    setSelectedFile(null)
    setFileError('')
    setCopied(false)
  }

  const filteredSourceFiles: SourceFile[] = (
    analysis?.sourceFiles ?? []
  ).filter((file) => {
    const query = fileSearch.trim().toLowerCase()

    return (
      file.fileName.toLowerCase().includes(query) ||
      file.filePath.toLowerCase().includes(query) ||
      file.language.toLowerCase().includes(query)
    )
  })

  const formatFileSize = (bytes: number) => {
    if (bytes < 1024) return `${bytes} B`
    if (bytes < 1024 * 1024) {
      return `${(bytes / 1024).toFixed(2)} KB`
    }
    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`
  }

  return (
    <section className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="text-base font-semibold text-white">
            Connected Repositories
          </h2>
          <p className="mt-1 text-xs text-slate-500">
            Register, clone and analyze the code repositories for this project.
          </p>
        </div>

        <div className="flex gap-2">
          <button
            onClick={() => void loadRepositories()}
            disabled={loading}
            className="flex items-center gap-2 rounded-lg border border-white/10 px-3 py-2 text-xs text-slate-300 transition hover:bg-white/5 disabled:opacity-50"
          >
            <RefreshCw
              size={14}
              className={loading ? 'animate-spin' : ''}
            />
            Refresh
          </button>

          <button
            onClick={() => setShowForm((value) => !value)}
            className="flex items-center gap-2 rounded-lg bg-cyan-400 px-3 py-2 text-xs font-semibold text-slate-950 transition hover:bg-cyan-300"
          >
            {showForm ? <X size={14} /> : <Plus size={14} />}
            {showForm ? 'Cancel' : 'Add Repository'}
          </button>
        </div>
      </div>

      {error && (
        <div className="flex items-start gap-2 rounded-lg border border-red-500/20 bg-red-500/[0.05] p-3 text-sm text-red-400">
          <AlertCircle size={17} className="mt-0.5 shrink-0" />
          {error}
        </div>
      )}

      {success && (
        <div className="flex items-start gap-2 rounded-lg border border-emerald-500/20 bg-emerald-500/[0.05] p-3 text-sm text-emerald-400">
          <CheckCircle2 size={17} className="mt-0.5 shrink-0" />
          {success}
        </div>
      )}

      {showForm && (
        <form
          onSubmit={handleRegister}
          className="space-y-4 rounded-xl border border-cyan-400/20 bg-[#101827] p-5"
        >
          <h3 className="text-sm font-semibold text-white">
            Register GitHub Repository
          </h3>

          <div>
            <label className="mb-2 block text-xs text-slate-400">
              Repository Name
            </label>
            <input
              required
              maxLength={150}
              value={name}
              onChange={(event) => setName(event.target.value)}
              placeholder="e.g. codebase-intelligence"
              className="w-full rounded-lg border border-white/10 bg-[#090f1b] px-3 py-2.5 text-sm text-white outline-none focus:border-cyan-400"
            />
          </div>

          <div>
            <label className="mb-2 block text-xs text-slate-400">
              GitHub HTTPS URL
            </label>
            <input
              required
              type="url"
              maxLength={500}
              value={repositoryUrl}
              onChange={(event) => setRepositoryUrl(event.target.value)}
              placeholder="https://github.com/username/repository"
              className="w-full rounded-lg border border-white/10 bg-[#090f1b] px-3 py-2.5 text-sm text-white outline-none focus:border-cyan-400"
            />
          </div>

          <div>
            <label className="mb-2 block text-xs text-slate-400">
              Default Branch
            </label>
            <input
              required
              maxLength={100}
              value={defaultBranch}
              onChange={(event) => setDefaultBranch(event.target.value)}
              placeholder="main"
              className="w-full rounded-lg border border-white/10 bg-[#090f1b] px-3 py-2.5 text-sm text-white outline-none focus:border-cyan-400"
            />
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="rounded-lg bg-cyan-400 px-4 py-2.5 text-sm font-semibold text-slate-950 transition hover:bg-cyan-300 disabled:opacity-50"
          >
            {submitting ? 'Registering...' : 'Register Repository'}
          </button>
        </form>
      )}

      {loading ? (
        <div className="flex items-center justify-center gap-2 rounded-xl border border-white/[0.07] bg-[#101827] p-8 text-sm text-slate-400">
          <RefreshCw size={17} className="animate-spin" />
          Loading repositories...
        </div>
      ) : repositories.length === 0 ? (
        <div className="rounded-xl border border-dashed border-white/10 bg-[#101827] p-8 text-center">
          <GitBranch className="mx-auto text-slate-500" size={28} />
          <p className="mt-3 text-sm font-medium text-white">
            No repositories connected
          </p>
          <p className="mt-1 text-xs text-slate-500">
            Register a GitHub repository to start analyzing its codebase.
          </p>
        </div>
      ) : (
        <div className="grid gap-4">
          {repositories.map((repository) => (
            <div
              key={repository.id}
              className="rounded-xl border border-white/[0.07] bg-[#101827] p-5"
            >
              <div className="flex flex-col justify-between gap-4 md:flex-row md:items-start">
                <div className="min-w-0">
                  <div className="flex flex-wrap items-center gap-2">
                    <GitBranch size={17} className="text-cyan-400" />
                    <h3 className="break-words text-sm font-semibold text-white">
                      {repository.name}
                    </h3>
                    <span className="rounded-full border border-cyan-400/20 bg-cyan-400/10 px-2 py-1 text-[10px] text-cyan-300">
                      {repository.status}
                    </span>
                  </div>

                  <a
                    href={repository.repositoryUrl}
                    target="_blank"
                    rel="noreferrer"
                    className="mt-3 inline-flex max-w-full items-center gap-2 break-all text-xs text-slate-400 hover:text-cyan-400"
                  >
                    {repository.repositoryUrl}
                    <ExternalLink size={12} className="shrink-0" />
                  </a>

                  <p className="mt-2 text-xs text-slate-500">
                    Branch: {repository.defaultBranch}
                    {repository.primaryLanguage
                      ? ` Â· ${repository.primaryLanguage}`
                      : ''}
                  </p>
                </div>

                <div className="flex flex-wrap gap-2">
                  <button
                    onClick={() => void handleClone(repository)}
                    disabled={actionId !== ''}
                    className="rounded-lg border border-white/10 px-3 py-2 text-xs text-slate-300 transition hover:bg-white/5 disabled:opacity-50"
                  >
                    {actionId === repository.id ? 'Working...' : 'Clone'}
                  </button>

                  <button
                    onClick={() => void handleAnalyze(repository)}
                    disabled={actionId !== ''}
                    className="flex items-center gap-1.5 rounded-lg bg-cyan-400 px-3 py-2 text-xs font-semibold text-slate-950 transition hover:bg-cyan-300 disabled:opacity-50"
                  >
                    <Activity size={13} />
                    Analyze
                  </button>

                  {['CLONED', 'ANALYZED'].includes(
                    repository.status.toUpperCase(),
                  ) && (
                    <button
                      onClick={() => {
                        setSelectedGraphRepositoryId((current) =>
                          current === repository.id ? null : repository.id,
                        )
                      }}
                      className="flex items-center gap-1.5 rounded-lg border border-emerald-500/20 px-3 py-2 text-xs text-emerald-400 transition hover:bg-emerald-500/10"
                    >
                      <GitBranch size={13} />
                      {selectedGraphRepositoryId === repository.id
                        ? 'Hide Graph'
                        : 'View Dependency Graph'}
                    </button>
                  )}

                  {['CLONED', 'ANALYZED'].includes(
                    repository.status.toUpperCase(),
                  ) && (
                    <button
                      onClick={() => {
                        setSelectedGitRepositoryId((current) =>
                          current === repository.id ? null : repository.id,
                        )
                      }}
                      className="flex items-center gap-1.5 rounded-lg border border-cyan-500/20 px-3 py-2 text-xs text-cyan-300 transition hover:bg-cyan-500/10"
                    >
                      <GitCompareArrows size={13} />
                      {selectedGitRepositoryId === repository.id
                        ? 'Hide Git Intelligence'
                        : 'Git Intelligence'}
                    </button>
                  )}
                  <button
                    onClick={() => void handleDelete(repository)}
                    disabled={actionId !== ''}
                    title="Delete repository"
                    className="rounded-lg border border-red-500/20 p-2 text-red-400 transition hover:bg-red-500/10 disabled:opacity-50"
                  >
                    <Trash2 size={14} />
                  </button>
                </div>
              </div>
            </div>
          ))}
        </div>
      )}

      {selectedGitRepositoryId && (
        <GitIntelligenceSection
          repositoryId={selectedGitRepositoryId}
          repositoryName={
            repositories.find(
              (repository) => repository.id === selectedGitRepositoryId,
            )?.name ?? 'Repository'
          }
        />
      )}
      {selectedGraphRepositoryId && (
  <DependencyGraphSection
    repositoryId={selectedGraphRepositoryId}
    onFileSelect={handleGraphFileSelect}
  />
)}

{!analysis &&
  selectedGraphRepositoryId &&
  (fileLoading || fileError || selectedFile) && (
    <div className="rounded-xl border border-cyan-400/20 bg-[#101827] p-5">
      <div className="mb-4 flex items-center justify-between gap-3">
        <div className="min-w-0">
          <h3 className="text-sm font-semibold text-white">
            {selectedFile?.fileName ?? 'Source Code Preview'}
          </h3>
          {selectedFile && (
            <p className="mt-1 break-all text-xs text-slate-500">
              {selectedFile.filePath}
            </p>
          )}
        </div>

        <button
          onClick={handleClosePreview}
          className="rounded-lg border border-white/10 p-2 text-slate-400 hover:text-white"
          title="Close preview"
        >
          <X size={14} />
        </button>
      </div>

      {fileLoading && (
        <p className="p-5 text-sm text-slate-400">
          Loading source code...
        </p>
      )}

      {fileError && (
        <p className="p-4 text-sm text-red-400">{fileError}</p>
      )}

      {selectedFile && !fileLoading && (
        <div className="max-h-[500px] overflow-auto">
          <pre className="py-3 font-mono text-xs leading-6 text-slate-300">
            <code>{selectedFile.content}</code>
          </pre>
        </div>
      )}
    </div>
  )}

      {analysis && (
        <div className="rounded-xl border border-cyan-400/20 bg-[#101827] p-5">
          <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
            <div>
              <h3 className="text-sm font-semibold text-white">
                Repository Analysis
              </h3>
              <p className="mt-1 text-xs text-slate-500">
                {analysis.repositoryName}
              </p>
            </div>

            <button
              onClick={() => {
                setAnalysis(null)
                setFileSearch('')
                setSelectedFile(null)
                setFileError('')
                setCopied(false)
              }}
              className="rounded-lg border border-white/10 p-2 text-slate-400 hover:text-white"
              title="Close analysis"
            >
              <X size={15} />
            </button>
          </div>

          <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
            {[
              { label: 'Source Files', value: analysis.totalSourceFiles },
              { label: 'Total Lines', value: analysis.totalLines },
              { label: 'Code Lines', value: analysis.totalCodeLines },
              { label: 'Comment Lines', value: analysis.totalCommentLines },
            ].map((metric) => (
              <div
                key={metric.label}
                className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-4"
              >
                <p className="text-xs text-slate-500">{metric.label}</p>
                <p className="mt-2 text-xl font-bold text-white">
                  {metric.value.toLocaleString()}
                </p>
              </div>
            ))}
          </div>

          <div className="mt-4 grid gap-3 sm:grid-cols-2">
            <div className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-4">
              <p className="text-xs text-slate-500">Code Percentage</p>
              <p className="mt-2 text-lg font-semibold text-cyan-400">
                {analysis.codeLinePercentage.toFixed(2)}%
              </p>
            </div>

            <div className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-4">
              <p className="text-xs text-slate-500">Source Code Size</p>
              <p className="mt-2 text-lg font-semibold text-white">
                {analysis.totalSourceCodeSizeBytes.toLocaleString()} bytes
              </p>
            </div>
          </div>

          <div className="mt-5">
            <h4 className="mb-3 text-xs font-semibold text-slate-300">
              Language Distribution
            </h4>

            <div className="flex flex-wrap gap-2">
              {Object.entries(analysis.languageDistribution).map(
                ([language, count]) => (
                  <span
                    key={language}
                    className="rounded-lg border border-white/10 bg-[#090f1b] px-3 py-2 text-xs text-slate-300"
                  >
                    {language}: {count} files
                  </span>
                ),
              )}
            </div>
          </div>

          <div className="mt-6">
            <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
              <div>
                <h4 className="text-sm font-semibold text-white">
                  Source File Explorer
                </h4>
                <p className="mt-1 text-xs text-slate-500">
                  Select a file to inspect its source code.
                </p>
              </div>

              <span className="text-xs text-slate-400">
                {filteredSourceFiles.length} of {analysis.sourceFiles.length} files
              </span>
            </div>

            <div className="relative mb-4">
              <Search
                size={15}
                className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-500"
              />

              <input
                type="text"
                value={fileSearch}
                onChange={(event) => setFileSearch(event.target.value)}
                placeholder="Search by file name, path or language..."
                className="w-full rounded-lg border border-white/10 bg-[#090f1b] py-2.5 pl-9 pr-3 text-sm text-white outline-none focus:border-cyan-400"
              />
            </div>

            <div className="overflow-x-auto rounded-lg border border-white/[0.07]">
              <table className="w-full min-w-[850px] text-left text-xs">
                <thead className="bg-[#090f1b] text-slate-400">
                  <tr>
                    <th className="px-4 py-3">File</th>
                    <th className="px-4 py-3">Language</th>
                    <th className="px-4 py-3">Size</th>
                    <th className="px-4 py-3">Lines</th>
                    <th className="px-4 py-3">Code</th>
                    <th className="px-4 py-3">Comments</th>
                    <th className="px-4 py-3">Blank</th>
                  </tr>
                </thead>

                <tbody className="divide-y divide-white/[0.06]">
                  {filteredSourceFiles.map((file) => (
                    <tr
                      key={file.filePath}
                      className="text-slate-300 transition hover:bg-white/[0.03]"
                    >
                      <td className="px-4 py-3">
                        <button
                          onClick={() => void handleViewFile(file)}
                          className="group text-left"
                          title="View source code"
                        >
                          <span className="flex items-center gap-2 font-medium text-cyan-400 group-hover:text-cyan-300">
                            <FileCode2 size={14} />
                            {file.fileName}
                          </span>
                          <span className="mt-1 block text-[10px] text-slate-500 group-hover:text-slate-300">
                            {file.filePath}
                          </span>
                        </button>
                      </td>

                      <td className="px-4 py-3">{file.language}</td>
                      <td className="px-4 py-3">
                        {formatFileSize(file.sizeInBytes)}
                      </td>
                      <td className="px-4 py-3">{file.totalLines}</td>
                      <td className="px-4 py-3">{file.codeLines}</td>
                      <td className="px-4 py-3">{file.commentLines}</td>
                      <td className="px-4 py-3">{file.blankLines}</td>
                    </tr>
                  ))}

                  {filteredSourceFiles.length === 0 && (
                    <tr>
                      <td
                        colSpan={7}
                        className="px-4 py-8 text-center text-slate-500"
                      >
                        No matching source files found.
                      </td>
                    </tr>
                  )}
                </tbody>
              </table>
            </div>
          </div>

          {(fileLoading || fileError || selectedFile) && (
            <div className="mt-6 overflow-hidden rounded-xl border border-cyan-400/20 bg-[#090f1b]">
              <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/[0.07] px-4 py-3">
                <div className="flex min-w-0 items-center gap-2">
                  <FileCode2 size={16} className="shrink-0 text-cyan-400" />
                  <div className="min-w-0">
                    <h4 className="truncate text-xs font-semibold text-white">
                      {selectedFile?.fileName ?? 'Source Code Preview'}
                    </h4>
                    {selectedFile && (
                      <p className="truncate text-[10px] text-slate-500">
                        {selectedFile.filePath} Â· {selectedFile.language.toUpperCase()} Â· {formatFileSize(selectedFile.sizeInBytes)}
                      </p>
                    )}
                  </div>
                </div>

                <div className="flex shrink-0 items-center gap-2">
                  {selectedFile && (
                    <button
                      onClick={() => void handleCopyFile()}
                      className="flex items-center gap-1.5 rounded-lg border border-white/10 px-3 py-2 text-xs text-slate-300 transition hover:bg-white/5"
                    >
                      {copied ? <Check size={13} /> : <Copy size={13} />}
                      {copied ? 'Copied' : 'Copy'}
                    </button>
                  )}

                  <button
                    onClick={handleClosePreview}
                    title="Close preview"
                    className="rounded-lg border border-white/10 p-2 text-slate-400 transition hover:bg-white/5 hover:text-white"
                  >
                    <X size={14} />
                  </button>
                </div>
              </div>

              {fileLoading && (
                <div className="flex items-center justify-center gap-2 p-10 text-sm text-slate-400">
                  <RefreshCw size={16} className="animate-spin" />
                  Loading source code...
                </div>
              )}

              {fileError && (
                <div className="flex items-start gap-2 p-4 text-sm text-red-400">
                  <AlertCircle size={16} className="mt-0.5 shrink-0" />
                  {fileError}
                </div>
              )}

              {selectedFile && !fileLoading && (
                <div className="max-h-[600px] overflow-auto">
                  <pre className="min-w-max py-4 font-mono text-xs leading-6">
                    <code>
                      {selectedFile.content.split('\n').map((line, index) => (
                        <div
                          key={index}
                          className="flex min-h-6 hover:bg-white/[0.03]"
                        >
                          <span className="sticky left-0 w-12 shrink-0 select-none border-r border-white/[0.06] bg-[#090f1b] pr-3 text-right text-slate-600">
                            {index + 1}
                          </span>
                          <span className="whitespace-pre px-4 text-slate-300">
                            {line || ' '}
                          </span>
                        </div>
                      ))}
                    </code>
                  </pre>
                </div>
              )}
            </div>
          )}

          <ChangeImpactSection
            repositoryId={analysis.repositoryId}
            sourceFiles={analysis.sourceFiles}
          />
          <SourceStructureSection
  files={analysis.parserAnalysis?.files ?? []}
/>
        </div>
      )}
    </section>
  )
}
