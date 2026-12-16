
import { useCallback, useEffect, useState } from 'react'
import {
  FolderGit2,
  Plus,
  RefreshCw,
  Search,
  AlertCircle,
  Code2,
  CalendarDays,
  ExternalLink,
  X,
  Pencil,
  Trash2,
} from 'lucide-react'

import {
  getProjects,
  createProject,
  updateProject,
  deleteProject,
} from '../services/projectService'
import { useNavigate } from 'react-router-dom'
import type { Project } from '../types/project'

export default function ProjectsPage() {
  const navigate = useNavigate()
  const [projects, setProjects] = useState<Project[]>([])
  const [search, setSearch] = useState('')
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const [showForm, setShowForm] = useState(false)
  const [editingProject, setEditingProject] = useState<Project | null>(null)
  const [submitting, setSubmitting] = useState(false)
  const [formError, setFormError] = useState('')
  const [success, setSuccess] = useState('')

  const [deletingId, setDeletingId] = useState<string | null>(null)
  const [deleteError, setDeleteError] = useState('')

  const [name, setName] = useState('')
  const [description, setDescription] = useState('')
  const [primaryLanguage, setPrimaryLanguage] = useState('Java')
  const [repositoryUrl, setRepositoryUrl] = useState('')

  const loadProjects = useCallback(async () => {
    try {
      setLoading(true)
      setError('')

      const data = await getProjects(0, 50)
      setProjects(data.content)
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'Unable to load projects',
      )
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    void loadProjects()
  }, [loadProjects])

  const resetForm = () => {
    setName('')
    setDescription('')
    setPrimaryLanguage('Java')
    setRepositoryUrl('')
    setEditingProject(null)
    setFormError('')
  }

  const openCreateForm = () => {
    resetForm()
    setSuccess('')
    setShowForm(true)
  }

  const openEditForm = (project: Project) => {
    resetForm()

    setEditingProject(project)
    setName(project.name)
    setDescription(project.description || '')
    setPrimaryLanguage(project.primaryLanguage || 'Java')
    setRepositoryUrl(project.repositoryUrl || '')

    setSuccess('')
    setShowForm(true)
  }

  const handleSubmit = async (
    event: React.FormEvent<HTMLFormElement>,
  ) => {
    event.preventDefault()

    try {
      setSubmitting(true)
      setFormError('')
      setSuccess('')

      const projectData = {
        name: name.trim(),
        description: description.trim(),
        primaryLanguage: primaryLanguage.trim(),
        repositoryUrl: repositoryUrl.trim() || null,
      }

      if (editingProject) {
        await updateProject(editingProject.id, projectData)
        setSuccess('Project updated successfully.')
      } else {
        await createProject(projectData)
        setSuccess('Project created successfully.')
      }

      setShowForm(false)
      resetForm()

      await loadProjects()
    } catch (err) {
      setFormError(
        err instanceof Error ? err.message : 'Unable to save project',
      )
    } finally {
      setSubmitting(false)
    }
  }

  const handleDelete = async (project: Project) => {
    const confirmed = window.confirm(
      `Are you sure you want to delete "${project.name}"? This action cannot be undone.`,
    )

    if (!confirmed) return

    try {
      setDeletingId(project.id)
      setDeleteError('')
      setSuccess('')

      await deleteProject(project.id)

      setSuccess(`"${project.name}" deleted successfully.`)

      setProjects((currentProjects) =>
        currentProjects.filter((item) => item.id !== project.id),
      )
    } catch (err) {
      setDeleteError(
        err instanceof Error ? err.message : 'Unable to delete project',
      )
    } finally {
      setDeletingId(null)
    }
  }

  const filteredProjects = projects.filter((project) => {
    const query = search.toLowerCase()

    return (
      project.name.toLowerCase().includes(query) ||
      (project.description || '').toLowerCase().includes(query) ||
      (project.primaryLanguage || '').toLowerCase().includes(query)
    )
  })

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h2 className="text-2xl font-semibold text-white">Projects</h2>
          <p className="mt-1 text-sm text-zinc-400">
            Manage and explore your software projects.
          </p>
        </div>

        <button
          onClick={openCreateForm}
          className="flex items-center justify-center gap-2 rounded-lg bg-violet-600 px-4 py-2.5 text-sm font-medium text-white transition hover:bg-violet-500"
        >
          <Plus size={17} />
          New Project
        </button>
      </div>

      {success && (
        <div className="rounded-lg border border-emerald-900 bg-emerald-950/30 p-3 text-sm text-emerald-400">
          {success}
        </div>
      )}

      {deleteError && (
        <div className="rounded-lg border border-red-900 bg-red-950/30 p-3 text-sm text-red-400">
          {deleteError}
        </div>
      )}

      <div className="flex flex-col gap-3 sm:flex-row">
        <div className="relative flex-1">
          <Search
            className="absolute left-3 top-1/2 -translate-y-1/2 text-zinc-500"
            size={17}
          />
          <input
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Search projects by name, description or language..."
            className="w-full rounded-lg border border-zinc-800 bg-zinc-900 py-3 pl-10 pr-4 text-sm text-white outline-none placeholder:text-zinc-500 focus:border-violet-500"
          />
        </div>

        <button
          onClick={() => void loadProjects()}
          disabled={loading || deletingId !== null}
          className="flex items-center justify-center gap-2 rounded-lg border border-zinc-800 bg-zinc-900 px-4 py-3 text-sm text-zinc-300 hover:bg-zinc-800 disabled:opacity-50"
        >
          <RefreshCw
            size={16}
            className={loading ? 'animate-spin' : ''}
          />
          Refresh
        </button>
      </div>

      <div className="flex items-center gap-2 text-sm text-zinc-400">
        <FolderGit2 size={17} />
        {loading
          ? 'Loading projects...'
          : `${filteredProjects.length} project(s) found`}
      </div>

      {error && (
        <div className="flex items-start gap-3 rounded-lg border border-red-900/60 bg-red-950/30 p-4 text-sm text-red-300">
          <AlertCircle size={18} className="mt-0.5 shrink-0" />
          <div>
            <p className="font-medium">Could not load projects</p>
            <p className="mt-1">{error}</p>
            <button
              onClick={() => void loadProjects()}
              className="mt-2 underline"
            >
              Try again
            </button>
          </div>
        </div>
      )}

      {!loading && !error && filteredProjects.length === 0 && (
        <div className="rounded-xl border border-dashed border-zinc-800 bg-zinc-900/40 px-6 py-16 text-center">
          <FolderGit2 size={36} className="mx-auto text-zinc-600" />
          <h3 className="mt-4 text-lg font-medium text-white">
            {search ? 'No matching projects' : 'No projects found'}
          </h3>
          <p className="mt-2 text-sm text-zinc-500">
            {search
              ? 'Try a different search term.'
              : 'Your registered projects will appear here.'}
          </p>
        </div>
      )}

      {!loading && !error && filteredProjects.length > 0 && (
        <div className="grid grid-cols-1 gap-4 xl:grid-cols-2">
          {filteredProjects.map((project) => (
            <article
              key={project.id}
              className="rounded-xl border border-zinc-800 bg-zinc-900/60 p-5 transition hover:border-violet-500/50"
            >
              <div className="flex items-start justify-between gap-3">
                <div className="flex min-w-0 items-center gap-3">
                  <div className="rounded-lg bg-violet-500/10 p-3 text-violet-400">
                    <FolderGit2 size={21} />
                  </div>

                  <div className="min-w-0">
                    <h3 className="truncate font-semibold text-white">
                      {project.name}
                    </h3>
                    <p className="mt-1 text-xs text-zinc-500">
                      ID: {project.id.slice(0, 8)}
                    </p>
                  </div>
                </div>

                <span className="shrink-0 rounded-full border border-emerald-900 bg-emerald-950/40 px-2.5 py-1 text-xs text-emerald-400">
                  Registered
                </span>
              </div>

              <p className="mt-4 min-h-10 text-sm leading-6 text-zinc-400">
                {project.description || 'No description provided.'}
              </p>

              <div className="mt-5 flex flex-wrap items-center gap-4 border-t border-zinc-800 pt-4 text-xs text-zinc-400">
                <span className="flex items-center gap-1.5">
                  <Code2 size={14} />
                  {project.primaryLanguage || 'Not specified'}
                </span>

                <span className="flex items-center gap-1.5">
                  <CalendarDays size={14} />
                  {new Date(project.createdAt).toLocaleDateString()}
                </span>
              </div>

              <div className="mt-4 flex flex-wrap items-center justify-between gap-3">
                {project.repositoryUrl ? (
                  <a
                    href={project.repositoryUrl}
                    target="_blank"
                    rel="noreferrer"
                    className="inline-flex items-center gap-2 text-sm text-violet-400 hover:text-violet-300"
                  >
                    View repository
                    <ExternalLink size={14} />
                  </a>
                ) : (
                  <span className="text-xs text-zinc-500">
                    No repository linked
                  </span>
                )}

                <div className="flex items-center gap-2">
                  <button
  onClick={() => navigate(`/projects/${project.id}`)}
  className="rounded-lg border border-cyan-500/30 px-3 py-2 text-sm text-cyan-400 transition hover:bg-cyan-500/10"
>
  View Details
</button>
                  <button
                    onClick={() => openEditForm(project)}
                    disabled={deletingId !== null}
                    className="flex items-center gap-2 rounded-lg border border-zinc-700 px-3 py-2 text-sm text-zinc-300 transition hover:border-violet-500 hover:text-violet-400 disabled:opacity-50"
                  >
                    <Pencil size={14} />
                    Edit
                  </button>

                  <button
                    onClick={() => void handleDelete(project)}
                    disabled={deletingId !== null}
                    className="flex items-center gap-2 rounded-lg border border-red-900/70 px-3 py-2 text-sm text-red-400 transition hover:bg-red-950/50 disabled:cursor-not-allowed disabled:opacity-50"
                  >
                    {deletingId === project.id ? (
                      <RefreshCw size={14} className="animate-spin" />
                    ) : (
                      <Trash2 size={14} />
                    )}
                    {deletingId === project.id ? 'Deleting...' : 'Delete'}
                  </button>
                </div>
              </div>
            </article>
          ))}
        </div>
      )}

      {showForm && (
        <div className="fixed inset-0 z-50 flex items-center justify-center overflow-y-auto bg-black/70 p-4">
          <div className="my-auto w-full max-w-lg rounded-xl border border-zinc-800 bg-zinc-950 p-6 shadow-2xl">
            <div className="mb-6 flex items-center justify-between">
              <div>
                <h3 className="text-xl font-semibold text-white">
                  {editingProject ? 'Edit Project' : 'Create New Project'}
                </h3>
                <p className="mt-1 text-sm text-zinc-400">
                  {editingProject
                    ? 'Update your project details.'
                    : 'Add a software project to your workspace.'}
                </p>
              </div>

              <button
                type="button"
                onClick={() => {
                  setShowForm(false)
                  resetForm()
                }}
                disabled={submitting}
                aria-label="Close dialog"
                className="rounded-lg p-2 text-zinc-400 hover:bg-zinc-800 hover:text-white"
              >
                <X size={20} />
              </button>
            </div>

            <form onSubmit={handleSubmit} className="space-y-4">
              <div>
                <label className="mb-2 block text-sm text-zinc-300">
                  Project Name *
                </label>
                <input
                  required
                  maxLength={150}
                  value={name}
                  onChange={(event) => setName(event.target.value)}
                  placeholder="Enter project name"
                  className="w-full rounded-lg border border-zinc-800 bg-zinc-900 px-4 py-3 text-sm text-white outline-none focus:border-violet-500"
                />
              </div>

              <div>
                <label className="mb-2 block text-sm text-zinc-300">
                  Description
                </label>
                <textarea
                  rows={3}
                  maxLength={1000}
                  value={description}
                  onChange={(event) => setDescription(event.target.value)}
                  placeholder="Describe your project"
                  className="w-full resize-none rounded-lg border border-zinc-800 bg-zinc-900 px-4 py-3 text-sm text-white outline-none focus:border-violet-500"
                />
              </div>

              <div>
                <label className="mb-2 block text-sm text-zinc-300">
                  Primary Language
                </label>
                <select
                  value={primaryLanguage}
                  onChange={(event) => setPrimaryLanguage(event.target.value)}
                  className="w-full rounded-lg border border-zinc-800 bg-zinc-900 px-4 py-3 text-sm text-white outline-none focus:border-violet-500"
                >
                  <option value="Java">Java</option>
                  <option value="Python">Python</option>
                  <option value="JavaScript">JavaScript</option>
                  <option value="TypeScript">TypeScript</option>
                  <option value="C++">C++</option>
                  <option value="C">C</option>
                  <option value="Go">Go</option>
                  <option value="Other">Other</option>
                </select>
              </div>

              <div>
                <label className="mb-2 block text-sm text-zinc-300">
                  Repository URL
                </label>
                <input
                  type="url"
                  maxLength={500}
                  value={repositoryUrl}
                  onChange={(event) => setRepositoryUrl(event.target.value)}
                  placeholder="https://github.com/username/repository"
                  className="w-full rounded-lg border border-zinc-800 bg-zinc-900 px-4 py-3 text-sm text-white outline-none focus:border-violet-500"
                />
              </div>

              {formError && (
                <div className="flex items-start gap-2 rounded-lg border border-red-900/60 bg-red-950/30 p-3 text-sm text-red-300">
                  <AlertCircle size={17} className="mt-0.5 shrink-0" />
                  {formError}
                </div>
              )}

              <div className="flex justify-end gap-3 border-t border-zinc-800 pt-5">
                <button
                  type="button"
                  disabled={submitting}
                  onClick={() => {
                    setShowForm(false)
                    resetForm()
                  }}
                  className="rounded-lg border border-zinc-700 px-4 py-2.5 text-sm text-zinc-300 hover:bg-zinc-800 disabled:opacity-50"
                >
                  Cancel
                </button>

                <button
                  type="submit"
                  disabled={submitting || !name.trim()}
                  className="flex items-center gap-2 rounded-lg bg-violet-600 px-4 py-2.5 text-sm font-medium text-white hover:bg-violet-500 disabled:cursor-not-allowed disabled:opacity-50"
                >
                  {submitting && (
                    <RefreshCw size={15} className="animate-spin" />
                  )}
                  {submitting
                    ? 'Saving...'
                    : editingProject
                      ? 'Save Changes'
                      : 'Create Project'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  )
}
