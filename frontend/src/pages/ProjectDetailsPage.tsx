
import { useCallback, useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import {
  ArrowLeft,
  ExternalLink,
  FolderGit2,
  Code2,
  CalendarDays,
  Clock3,
  GitBranch,
  Activity,
  Braces,
  RefreshCw,
  AlertCircle,
  Copy,
  Check,
  Sparkles,
} from 'lucide-react'

import { getProjectById } from '../services/projectService'
import type { Project } from '../types/project'
import RepositoriesSection from '../components/RepositoriesSection'

export default function ProjectDetailsPage() {
  const { id } = useParams<{ id: string }>()
  const navigate = useNavigate()

  const [project, setProject] = useState<Project | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [copied, setCopied] = useState(false)

  const loadProject = useCallback(async () => {
    if (!id) {
      setError('Invalid project ID.')
      setLoading(false)
      return
    }

    try {
      setLoading(true)
      setError('')

      const data = await getProjectById(id)
      setProject(data)
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to load project details.',
      )
    } finally {
      setLoading(false)
    }
  }, [id])

  useEffect(() => {
    void loadProject()
  }, [loadProject])

  const copyProjectId = async () => {
    if (!project) return

    try {
      await navigator.clipboard.writeText(project.id)
      setCopied(true)
      window.setTimeout(() => setCopied(false), 2000)
    } catch {
      setError('Unable to copy project ID.')
    }
  }

  if (loading) {
    return (
      <div className="flex min-h-[400px] flex-col items-center justify-center">
        <RefreshCw className="animate-spin text-cyan-400" size={28} />
        <p className="mt-4 text-sm text-slate-400">
          Loading project details...
        </p>
      </div>
    )
  }

  if (error || !project) {
    return (
      <div className="rounded-xl border border-red-500/20 bg-red-500/[0.05] p-8 text-center">
        <AlertCircle className="mx-auto text-red-400" size={30} />

        <h2 className="mt-4 text-lg font-semibold text-white">
          Unable to load project
        </h2>

        <p className="mt-2 text-sm text-slate-400">
          {error || 'Project not found.'}
        </p>

        <div className="mt-6 flex justify-center gap-3">
          <button
            onClick={() => void loadProject()}
            className="rounded-lg border border-white/10 px-4 py-2 text-sm text-slate-300 hover:bg-white/5"
          >
            Try again
          </button>

          <button
            onClick={() => navigate('/projects')}
            className="rounded-lg bg-cyan-400 px-4 py-2 text-sm font-medium text-slate-950"
          >
            Back to Projects
          </button>
        </div>
      </div>
    )
  }

  const formatDate = (date: string) => {
    return new Date(date).toLocaleString()
  }

  return (
    <div className="space-y-7">

      {/* Back navigation */}
      <button
        onClick={() => navigate('/projects')}
        className="flex items-center gap-2 text-sm text-slate-400 transition hover:text-cyan-400"
      >
        <ArrowLeft size={17} />
        Back to Projects
      </button>

      {/* Project heading */}
      <section className="rounded-xl border border-white/[0.07] bg-[#101827] p-6 md:p-8">
        <div className="flex flex-col justify-between gap-5 md:flex-row md:items-start">

          <div className="flex min-w-0 items-start gap-4">
            <div className="rounded-xl bg-cyan-400/10 p-4 text-cyan-400">
              <FolderGit2 size={28} />
            </div>

            <div className="min-w-0">
              <div className="mb-2 flex flex-wrap items-center gap-2">
                <span className="rounded-full border border-emerald-500/20 bg-emerald-500/10 px-2.5 py-1 text-xs text-emerald-400">
                  Registered
                </span>

                <span className="text-xs text-slate-500">
                  Project workspace
                </span>
              </div>

              <h1 className="break-words text-2xl font-bold text-white md:text-3xl">
                {project.name}
              </h1>

              <p className="mt-3 max-w-2xl text-sm leading-6 text-slate-400">
                {project.description || 'No description provided.'}
              </p>
            </div>
          </div>

          <button
            onClick={() => void loadProject()}
            className="flex shrink-0 items-center justify-center gap-2 rounded-lg border border-white/10 px-4 py-2.5 text-sm text-slate-300 transition hover:bg-white/5"
          >
            <RefreshCw size={15} />
            Refresh
          </button>
        </div>

        <div className="mt-7 flex flex-wrap gap-5 border-t border-white/[0.07] pt-5 text-sm text-slate-400">
          <span className="flex items-center gap-2">
            <Code2 size={16} className="text-cyan-400" />
            {project.primaryLanguage || 'Not specified'}
          </span>

          <span className="flex items-center gap-2">
            <CalendarDays size={16} className="text-cyan-400" />
            Created {new Date(project.createdAt).toLocaleDateString()}
          </span>

          <span className="flex items-center gap-2">
            <Clock3 size={16} className="text-cyan-400" />
            Updated {new Date(project.updatedAt).toLocaleDateString()}
          </span>
        </div>
      </section>

      {/* Project information */}
      <section>
        <h2 className="mb-4 text-base font-semibold text-white">
          Project Information
        </h2>

        <div className="grid gap-4 md:grid-cols-2">

          <div className="rounded-xl border border-white/[0.07] bg-[#101827] p-5">
            <div className="flex items-center gap-2 text-sm text-slate-400">
              <FolderGit2 size={17} className="text-cyan-400" />
              Project ID
            </div>

            <div className="mt-4 flex items-center justify-between gap-3">
              <code className="break-all text-xs text-slate-300">
                {project.id}
              </code>

              <button
                onClick={() => void copyProjectId()}
                title="Copy project ID"
                className="shrink-0 rounded-lg border border-white/10 p-2 text-slate-400 hover:text-cyan-400"
              >
                {copied ? <Check size={16} /> : <Copy size={16} />}
              </button>
            </div>
          </div>

          <div className="rounded-xl border border-white/[0.07] bg-[#101827] p-5">
            <div className="flex items-center gap-2 text-sm text-slate-400">
              <Code2 size={17} className="text-cyan-400" />
              Primary Language
            </div>

            <p className="mt-4 text-lg font-semibold text-white">
              {project.primaryLanguage || 'Not specified'}
            </p>
          </div>

          <div className="rounded-xl border border-white/[0.07] bg-[#101827] p-5 md:col-span-2">
            <div className="flex items-center gap-2 text-sm text-slate-400">
              <GitBranch size={17} className="text-cyan-400" />
              Repository
            </div>

            {project.repositoryUrl ? (
              <a
                href={project.repositoryUrl}
                target="_blank"
                rel="noreferrer"
                className="mt-4 inline-flex max-w-full items-center gap-2 break-all text-sm text-cyan-400 hover:text-cyan-300"
              >
                {project.repositoryUrl}
                <ExternalLink size={14} className="shrink-0" />
              </a>
            ) : (
              <p className="mt-4 text-sm text-slate-500">
                No repository linked to this project.
              </p>
            )}
          </div>

          <div className="rounded-xl border border-white/[0.07] bg-[#101827] p-5">
            <div className="flex items-center gap-2 text-sm text-slate-400">
              <CalendarDays size={17} className="text-cyan-400" />
              Created At
            </div>

            <p className="mt-4 text-sm text-white">
              {formatDate(project.createdAt)}
            </p>
          </div>

          <div className="rounded-xl border border-white/[0.07] bg-[#101827] p-5">
            <div className="flex items-center gap-2 text-sm text-slate-400">
              <Clock3 size={17} className="text-cyan-400" />
              Last Updated
            </div>

            <p className="mt-4 text-sm text-white">
              {formatDate(project.updatedAt)}
            </p>
          </div>
        </div>
      </section>

      <RepositoriesSection projectId={project.id} />

      {/* Intelligence modules */}
      <section>
        <div className="mb-4">
          <h2 className="text-base font-semibold text-white">
            Code Intelligence
          </h2>
          <p className="mt-1 text-xs text-slate-500">
            Analysis capabilities for this project.
          </p>
        </div>

        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">

          {[
            {
              title: 'Repository Analysis',
              description: 'Discover source files and analyze code metrics.',
              icon: Activity,
            },
            {
              title: 'Source Structure',
              description: 'Explore classes, methods and code symbols.',
              icon: Braces,
            },
            {
              title: 'Dependency Mapping',
              description: 'Understand relationships across your codebase.',
              icon: GitBranch,
            },
            {
              title: 'Change Impact',
              description: 'Identify potentially affected code components.',
              icon: Sparkles,
            },
          ].map((item) => {
            const Icon = item.icon

            return (
              <div
                key={item.title}
                className="rounded-xl border border-white/[0.07] bg-[#101827] p-5"
              >
                <div className="mb-4 flex h-10 w-10 items-center justify-center rounded-lg bg-cyan-400/10 text-cyan-400">
                  <Icon size={19} />
                </div>

                <h3 className="text-sm font-semibold text-white">
                  {item.title}
                </h3>

                <p className="mt-2 text-xs leading-5 text-slate-500">
                  {item.description}
                </p>

                <span className="mt-4 inline-block rounded-full border border-amber-500/20 bg-amber-500/[0.06] px-2.5 py-1 text-[10px] text-amber-400">
                  Integration pending
                </span>
              </div>
            )
          })}
        </div>
      </section>

    </div>
  )
}
