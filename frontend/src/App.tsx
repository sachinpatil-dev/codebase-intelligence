
import { useCallback, useEffect, useState } from 'react'
import {
  Activity,
  ArrowUpRight,
  Bell,
  Boxes,
  Braces,
  ChevronDown,
  CircleHelp,
  Clock3,
  Code2,
  Command,
  FolderGit2,
  GitBranch,
  GitCommitHorizontal,
  LayoutDashboard,
  Plus,
  RefreshCw,
  Search,
  Settings,
  ShieldCheck,
  Sparkles,
  Zap,
} from 'lucide-react'

import { Routes, Route, useLocation, useNavigate } from 'react-router-dom'
import ProjectsPage from './pages/ProjectsPage'
import ProjectDetailsPage from './pages/ProjectDetailsPage'

import { getProjects } from './services/projectService'
import { getRepositories } from './services/repositoryService'
import { getDependencyGraph } from './services/dependencyGraphService'
import type { Project } from './types/project'

type ServiceStatus = 'checking' | 'online' | 'offline'

type RepositoryRecord = Awaited<
  ReturnType<typeof getRepositories>
>['content'][number]

type DependencyGraph = Awaited<
  ReturnType<typeof getDependencyGraph>
>

type ActivityItem = {
  id: string
  title: string
  description: string
  date: string
  timestamp: number
  projectId?: string
  repositoryId?: string
}

type InsightTotals = {
  files: number
  lines: number
  dependencies: number
  internal: number
  external: number
  unresolved: number
}

const navigation = [
  { label: 'Overview', icon: LayoutDashboard },
  { label: 'Projects', icon: Boxes },
  { label: 'Repositories', icon: FolderGit2 },
  { label: 'Code Analysis', icon: Code2 },
  { label: 'Dependencies', icon: GitBranch },
]

async function checkService(url: string): Promise<ServiceStatus> {
  try {
    const response = await fetch(url, { cache: 'no-store' })

    if (!response.ok) {
      return 'offline'
    }

    const data = await response.json()
    return data.status === 'UP' ? 'online' : 'offline'
  } catch {
    return 'offline'
  }
}

function formatNumber(value: number): string {
  return value.toLocaleString()
}

function formatDate(value: string): string {
  const timestamp = Date.parse(value)

  if (Number.isNaN(timestamp)) {
    return 'Date unavailable'
  }

  return new Date(timestamp).toLocaleString()
}

function App() {
  const [activePage, setActivePage] = useState('Overview')
  const [search, setSearch] = useState('')

  const [totalProjects, setTotalProjects] = useState<number | null>(null)
  const [totalRepositories, setTotalRepositories] = useState<number | null>(null)

  const [recentProjects, setRecentProjects] = useState<Project[]>([])
  const [recentRepositories, setRecentRepositories] = useState<RepositoryRecord[]>([])
  const [allRepositories, setAllRepositories] = useState<RepositoryRecord[]>([])

  const [insightGraphs, setInsightGraphs] = useState<DependencyGraph[]>([])
  const [insightsLoading, setInsightsLoading] = useState(false)
  const [insightsError, setInsightsError] = useState('')

  const [dashboardLoading, setDashboardLoading] = useState(true)
  const [projectsError, setProjectsError] = useState('')
  const [repositoriesError, setRepositoriesError] = useState('')

  const [backendStatus, setBackendStatus] =
    useState<ServiceStatus>('checking')
  const [parserStatus, setParserStatus] =
    useState<ServiceStatus>('checking')

  const navigate = useNavigate()
  const location = useLocation()

  const isProjectRoute = location.pathname.startsWith('/projects')
  const currentPage = isProjectRoute ? 'Projects' : activePage

  const handleNavigation = (page: string) => {
    setActivePage(page)

    if (page === 'Projects') {
      navigate('/projects')
    } else {
      navigate('/')
    }
  }

  const refreshDashboard = useCallback(async () => {
    setDashboardLoading(true)
    setProjectsError('')
    setRepositoriesError('')
    setInsightsError('')
    setInsightsLoading(true)

    try {
      const [projectsResult, repositoriesResult] = await Promise.allSettled([
        getProjects(0, 5),
        getRepositories(0, 100),
      ])

      // Projects
      if (projectsResult.status === 'fulfilled') {
        setTotalProjects(projectsResult.value.totalElements)
        setRecentProjects(projectsResult.value.content)
      } else {
        setTotalProjects(null)
        setRecentProjects([])
        setProjectsError(
          projectsResult.reason instanceof Error
            ? projectsResult.reason.message
            : 'Unable to load projects.',
        )
      }

      // Repositories, including additional pages
      if (repositoriesResult.status === 'fulfilled') {
        const firstPage = repositoriesResult.value
        let repositories = [...firstPage.content]
        let paginationError = false

        if (firstPage.totalPages > 1) {
          const remainingPages = Array.from(
            { length: firstPage.totalPages - 1 },
            (_, index) => index + 1,
          )

          const pageResults = await Promise.allSettled(
            remainingPages.map((page) => getRepositories(page, 100)),
          )

          for (const result of pageResults) {
            if (result.status === 'fulfilled') {
              repositories.push(...result.value.content)
            } else {
              paginationError = true
            }
          }
        }

        setTotalRepositories(firstPage.totalElements)
        setAllRepositories(repositories)

        const sortedRepositories = [...repositories].sort(
          (a, b) =>
            Date.parse(b.updatedAt || b.createdAt) -
            Date.parse(a.updatedAt || a.createdAt),
        )

        setRecentRepositories(sortedRepositories.slice(0, 5))

        if (paginationError) {
          setRepositoriesError(
            'Some repository pages could not be loaded. Statistics may be incomplete.',
          )
        }

        // Only read graphs for repositories already analyzed.
        // The dashboard does not trigger new analysis.
        const analyzedRepositories = repositories.filter(
          (repository) => repository.status?.toUpperCase() === 'ANALYZED',
        )

        if (analyzedRepositories.length === 0) {
          setInsightGraphs([])
          setInsightsError(
            repositories.length === 0
              ? 'Register a repository to get started.'
              : 'Analyze a repository to generate dependency insights.',
          )
        } else {
          const graphResults = await Promise.allSettled(
            analyzedRepositories.map((repository) =>
              getDependencyGraph(repository.id),
            ),
          )

          const successfulGraphs = graphResults.flatMap((result) =>
            result.status === 'fulfilled' ? [result.value] : [],
          )

          setInsightGraphs(successfulGraphs)

          const failedCount = graphResults.filter(
            (result) => result.status === 'rejected',
          ).length

          if (successfulGraphs.length === 0) {
            setInsightsError(
              'Analyzed repositories were found, but their dependency graphs could not be loaded.',
            )
          } else if (failedCount > 0) {
            setInsightsError(
              `${failedCount} repository graph(s) could not be loaded. Showing available results.`,
            )
          }
        }
      } else {
        setTotalRepositories(null)
        setRecentRepositories([])
        setAllRepositories([])
        setInsightGraphs([])
        setInsightsError('Unable to load repository insights.')
        setRepositoriesError(
          repositoriesResult.reason instanceof Error
            ? repositoriesResult.reason.message
            : 'Unable to load repositories.',
        )
      }
    } finally {
      setDashboardLoading(false)
      setInsightsLoading(false)
    }

    const [backend, parser] = await Promise.all([
      checkService('/actuator/health'),
      checkService('/parser-api/health'),
    ])

    setBackendStatus(backend)
    setParserStatus(parser)
  }, [])

  useEffect(() => {
    if (!isProjectRoute) {
      void refreshDashboard()
    }
  }, [isProjectRoute, refreshDashboard])

  // Recent activity
  const recentActivity: ActivityItem[] = [
    ...recentProjects.flatMap((project) => {
      const activities: ActivityItem[] = []

      const createdTimestamp = Date.parse(project.createdAt)
      const updatedTimestamp = Date.parse(project.updatedAt)

      if (!Number.isNaN(createdTimestamp)) {
        activities.push({
          id: `project-created-${project.id}`,
          title: 'Project created',
          description: project.name,
          date: project.createdAt,
          timestamp: createdTimestamp,
          projectId: project.id,
        })
      }

      if (
        !Number.isNaN(updatedTimestamp) &&
        updatedTimestamp !== createdTimestamp
      ) {
        activities.push({
          id: `project-updated-${project.id}`,
          title: 'Project updated',
          description: project.name,
          date: project.updatedAt,
          timestamp: updatedTimestamp,
          projectId: project.id,
        })
      }

      return activities
    }),

    ...recentRepositories.flatMap((repository) => {
      const activities: ActivityItem[] = []

      const createdTimestamp = Date.parse(repository.createdAt)
      const updatedTimestamp = Date.parse(repository.updatedAt)

      if (!Number.isNaN(createdTimestamp)) {
        activities.push({
          id: `repository-created-${repository.id}`,
          title: 'Repository registered',
          description: repository.name,
          date: repository.createdAt,
          timestamp: createdTimestamp,
          projectId: repository.projectId,
          repositoryId: repository.id,
        })
      }

      if (
        !Number.isNaN(updatedTimestamp) &&
        updatedTimestamp !== createdTimestamp
      ) {
        activities.push({
          id: `repository-updated-${repository.id}`,
          title: 'Repository updated',
          description: repository.name,
          date: repository.updatedAt,
          timestamp: updatedTimestamp,
          projectId: repository.projectId,
          repositoryId: repository.id,
        })
      }

      return activities
    }),
  ]
    .sort((a, b) => b.timestamp - a.timestamp)
    .slice(0, 6)

  // Aggregate dependency graph statistics
  const insightTotals: InsightTotals = insightGraphs.reduce(
    (totals, graph) => ({
      files: totals.files + graph.totalNodes,
      lines:
        totals.lines +
        graph.nodes.reduce((sum, node) => sum + (node.totalLines || 0), 0),
      dependencies: totals.dependencies + graph.totalImports,
      internal: totals.internal + graph.totalInternalDependencies,
      external: totals.external + graph.totalExternalDependencies,
      unresolved: totals.unresolved + graph.totalUnresolvedDependencies,
    }),
    {
      files: 0,
      lines: 0,
      dependencies: 0,
      internal: 0,
      external: 0,
      unresolved: 0,
    },
  )

  // Language distribution from dependency graph nodes
  const languageDistribution = insightGraphs.reduce<Record<string, number>>(
    (distribution, graph) => {
      for (const node of graph.nodes) {
        const language = node.language || 'Unknown'
        distribution[language] = (distribution[language] || 0) + 1
      }

      return distribution
    },
    {},
  )

  const sortedLanguages = Object.entries(languageDistribution).sort(
    (a, b) => b[1] - a[1],
  )

  const analyzedRepositoryCount = allRepositories.filter(
    (repository) => repository.status?.toUpperCase() === 'ANALYZED',
  ).length

  const latestAnalyzedRepository = [...allRepositories]
    .filter((repository) => repository.status?.toUpperCase() === 'ANALYZED')
    .sort(
      (a, b) =>
        Date.parse(b.updatedAt || b.createdAt) -
        Date.parse(a.updatedAt || a.createdAt),
    )[0]

  const openRepositoryGraph = (repository: RepositoryRecord) => {
    navigate(`/projects/${repository.projectId}`, {
      state: { repositoryId: repository.id },
    })
  }

  const getStatusText = (status: ServiceStatus) => {
    if (status === 'checking') return 'Checking...'
    if (status === 'online') return 'Online'
    return 'Offline'
  }

  const getStatusColor = (status: ServiceStatus) => {
    if (status === 'online') return 'text-emerald-400'
    if (status === 'offline') return 'text-red-400'
    return 'text-amber-400'
  }

  const metrics = [
    {
      label: 'Total Projects',
      value: totalProjects === null ? '—' : formatNumber(totalProjects),
      description: 'Registered projects',
      icon: Boxes,
    },
    {
      label: 'Repositories',
      value:
        totalRepositories === null ? '—' : formatNumber(totalRepositories),
      description: repositoriesError || 'Registered repositories',
      icon: GitBranch,
    },
    {
      label: 'Source Files',
      value: formatNumber(insightTotals.files),
      description: 'Files in available analyzed graphs',
      icon: Braces,
    },
    {
      label: 'Analyzed Repositories',
      value: formatNumber(analyzedRepositoryCount),
      description: 'Repositories with ANALYZED status',
      icon: Activity,
    },
  ]

  const insightMetrics = [
    {
      label: 'Files Analyzed',
      value: insightTotals.files,
      description: 'Files represented in dependency graphs',
      icon: Code2,
    },
    {
      label: 'Total Lines',
      value: insightTotals.lines,
      description: 'Lines across analyzed source files',
      icon: Braces,
    },
    {
      label: 'Total Dependencies',
      value: insightTotals.dependencies,
      description: 'Imports detected by the parser',
      icon: GitBranch,
    },
    {
      label: 'Internal Dependencies',
      value: insightTotals.internal,
      description: 'Dependencies within the codebase',
      icon: Boxes,
    },
    {
      label: 'External Dependencies',
      value: insightTotals.external,
      description: 'Dependencies from external packages',
      icon: FolderGit2,
    },
    {
      label: 'Unresolved Dependencies',
      value: insightTotals.unresolved,
      description: 'Imports that could not be resolved',
      icon: Activity,
    },
  ]

  return (
    <div className="min-h-screen bg-[#090d16] text-slate-200">
      <div className="flex min-h-screen">
        {/* Sidebar */}
        <aside className="hidden w-64 shrink-0 flex-col border-r border-white/[0.07] bg-[#0c1220] lg:flex">
          <div className="flex h-20 items-center gap-3 border-b border-white/[0.07] px-6">
            <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-cyan-400/10 text-cyan-400">
              <Command size={23} />
            </div>

            <div>
              <h1 className="text-sm font-bold tracking-wide text-white">
                CODEBASE
              </h1>
              <p className="text-xs tracking-[0.2em] text-cyan-400">
                INTELLIGENCE
              </p>
            </div>
          </div>

          <div className="px-4 py-6">
            <p className="mb-3 px-3 text-[10px] font-semibold uppercase tracking-[0.18em] text-slate-500">
              Workspace
            </p>

            <nav className="space-y-1">
              {navigation.map((item) => {
                const Icon = item.icon
                const active = currentPage === item.label

                return (
                  <button
                    key={item.label}
                    onClick={() => handleNavigation(item.label)}
                    className={`flex w-full items-center gap-3 rounded-lg px-3 py-3 text-left text-sm transition ${
                      active
                        ? 'bg-cyan-400/10 font-medium text-cyan-300'
                        : 'text-slate-400 hover:bg-white/[0.04] hover:text-white'
                    }`}
                  >
                    <Icon size={18} />
                    {item.label}

                    {active && (
                      <span className="ml-auto h-1.5 w-1.5 rounded-full bg-cyan-400" />
                    )}
                  </button>
                )
              })}
            </nav>
          </div>

          <div className="mt-auto space-y-1 border-t border-white/[0.07] p-4">
            <button className="flex w-full items-center gap-3 rounded-lg px-3 py-3 text-sm text-slate-400 hover:bg-white/[0.04] hover:text-white">
              <Settings size={18} />
              Settings
            </button>

            <button className="flex w-full items-center gap-3 rounded-lg px-3 py-3 text-sm text-slate-400 hover:bg-white/[0.04] hover:text-white">
              <CircleHelp size={18} />
              Help &amp; Support
            </button>

            <div className="mt-4 flex items-center gap-3 rounded-xl bg-white/[0.04] p-3">
              <div className="flex h-9 w-9 items-center justify-center rounded-full bg-gradient-to-br from-cyan-400 to-blue-600 font-bold text-slate-950">
                S
              </div>

              <div className="min-w-0">
                <p className="text-sm font-medium text-white">Developer</p>
                <p className="text-xs text-slate-500">Personal workspace</p>
              </div>

              <ChevronDown size={15} className="ml-auto text-slate-500" />
            </div>
          </div>
        </aside>

        {/* Main content */}
        <main className="min-w-0 flex-1">
          {/* Top navigation */}
          <header className="flex h-20 items-center justify-between border-b border-white/[0.07] px-5 md:px-8">
            <div>
              <p className="text-xs text-slate-500">
                Workspace / {currentPage}
              </p>
              <h2 className="mt-1 text-lg font-semibold text-white">
                {currentPage}
              </h2>
            </div>

            <div className="flex items-center gap-3">
              <div className="hidden items-center gap-2 rounded-lg border border-white/10 bg-white/[0.03] px-3 py-2 md:flex">
                <Search size={16} className="text-slate-500" />

                <input
                  value={search}
                  onChange={(event) => setSearch(event.target.value)}
                  placeholder="Search..."
                  className="w-36 bg-transparent text-sm outline-none placeholder:text-slate-600"
                />

                <span className="rounded border border-white/10 px-1.5 py-0.5 text-[10px] text-slate-500">
                  /
                </span>
              </div>

              <button className="relative rounded-lg border border-white/10 p-2.5 text-slate-400 hover:text-white">
                <Bell size={18} />
                <span className="absolute right-2 top-2 h-1.5 w-1.5 rounded-full bg-cyan-400" />
              </button>

              <div className="flex h-9 w-9 items-center justify-center rounded-full bg-cyan-400/10 text-sm font-semibold text-cyan-300">
                S
              </div>
            </div>
          </header>

          {/* Page content */}
          <div className="mx-auto max-w-[1500px] p-5 md:p-8">
            <Routes>
              <Route path="/projects" element={<ProjectsPage />} />
              <Route path="/projects/:id" element={<ProjectDetailsPage />} />

              <Route
                path="*"
                element={
                  <>
                    {activePage === 'Overview' ? (
                      <div className="space-y-8">
                        {/* Welcome */}
                        <section className="flex flex-col justify-between gap-5 md:flex-row md:items-center">
                          <div>
                            <div className="mb-2 flex items-center gap-2 text-xs font-medium text-cyan-400">
                              <Sparkles size={14} />
                              CODE INTELLIGENCE PLATFORM
                            </div>

                            <h1 className="text-2xl font-bold tracking-tight text-white md:text-3xl">
                              Understand your codebase.
                              <br className="hidden md:block" /> Build with confidence.
                            </h1>

                            <p className="mt-3 max-w-xl text-sm leading-6 text-slate-400">
                              Analyze repositories, explore code structures,
                              discover dependencies and understand the impact
                              of code changes.
                            </p>
                          </div>

                          <button
                            onClick={() => handleNavigation('Projects')}
                            className="flex w-fit items-center gap-2 rounded-lg bg-cyan-400 px-5 py-3 text-sm font-semibold text-slate-950 transition hover:bg-cyan-300"
                          >
                            <Plus size={17} />
                            View Projects
                          </button>
                        </section>

                        {/* Workspace metrics */}
                        <section>
                          <div className="mb-4 flex items-center justify-between">
                            <div>
                              <h3 className="text-sm font-semibold text-white">
                                Workspace Overview
                              </h3>
                              <p className="mt-1 text-xs text-slate-500">
                                Live workspace statistics
                              </p>
                            </div>

                            <button
                              onClick={() => void refreshDashboard()}
                              disabled={dashboardLoading}
                              className="flex items-center gap-2 rounded-lg border border-white/10 px-3 py-2 text-xs text-slate-400 transition hover:border-cyan-400/30 hover:text-cyan-300 disabled:opacity-50"
                            >
                              <RefreshCw
                                size={14}
                                className={
                                  dashboardLoading ? 'animate-spin' : ''
                                }
                              />
                              Refresh
                            </button>
                          </div>

                          <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
                            {metrics.map((metric) => {
                              const Icon = metric.icon

                              return (
                                <div
                                  key={metric.label}
                                  className="rounded-xl border border-white/[0.07] bg-[#101827] p-5 transition hover:border-cyan-400/30"
                                >
                                  <div className="flex items-center justify-between">
                                    <p className="text-sm text-slate-400">
                                      {metric.label}
                                    </p>
                                    <div className="rounded-lg bg-cyan-400/10 p-2 text-cyan-400">
                                      <Icon size={18} />
                                    </div>
                                  </div>

                                  <p className="mt-5 text-3xl font-bold text-white">
                                    {dashboardLoading && metric.value === '—'
                                      ? '...'
                                      : metric.value}
                                  </p>

                                  <p className="mt-2 text-xs text-slate-500">
                                    {metric.description}
                                  </p>
                                </div>
                              )
                            })}
                          </div>
                        </section>

                        {/* Main panels */}
                        <section className="grid gap-5 xl:grid-cols-3">
                          {/* Recent projects */}
                          <div className="rounded-xl border border-white/[0.07] bg-[#101827] p-5 xl:col-span-2">
                            <div className="flex items-center justify-between">
                              <div>
                                <h3 className="font-semibold text-white">
                                  Recent Projects
                                </h3>
                                <p className="mt-1 text-xs text-slate-500">
                                  Your registered codebase workspaces
                                </p>
                              </div>

                              <button
                                onClick={() => handleNavigation('Projects')}
                                className="text-xs font-medium text-cyan-400 hover:text-cyan-300"
                              >
                                View all{' '}
                                <ArrowUpRight size={13} className="inline" />
                              </button>
                            </div>

                            <div className="mt-5 space-y-3">
                              {dashboardLoading &&
                              recentProjects.length === 0 ? (
                                <div className="py-10 text-center text-sm text-slate-500">
                                  Loading projects...
                                </div>
                              ) : projectsError ? (
                                <div className="rounded-lg border border-red-500/20 bg-red-500/[0.05] p-4 text-sm text-red-400">
                                  Could not load projects: {projectsError}
                                  <button
                                    onClick={() => void refreshDashboard()}
                                    className="ml-2 underline"
                                  >
                                    Retry
                                  </button>
                                </div>
                              ) : recentProjects.length > 0 ? (
                                recentProjects.map((project) => (
                                  <button
                                    key={project.id}
                                    onClick={() =>
                                      navigate(`/projects/${project.id}`)
                                    }
                                    className="flex w-full items-center gap-3 rounded-lg border border-white/[0.06] bg-white/[0.02] p-4 text-left transition hover:border-cyan-400/30 hover:bg-cyan-400/[0.04]"
                                  >
                                    <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-cyan-400/10 text-cyan-400">
                                      <FolderGit2 size={19} />
                                    </div>

                                    <div className="min-w-0 flex-1">
                                      <p className="truncate text-sm font-medium text-white">
                                        {project.name}
                                      </p>
                                      <p className="mt-1 truncate text-xs text-slate-500">
                                        {project.primaryLanguage ||
                                          'Language not specified'}
                                        {project.description
                                          ? ` · ${project.description}`
                                          : ''}
                                      </p>
                                    </div>

                                    <ArrowUpRight
                                      size={16}
                                      className="shrink-0 text-slate-500"
                                    />
                                  </button>
                                ))
                              ) : (
                                <div className="rounded-xl border border-dashed border-white/10 px-5 py-10 text-center">
                                  <FolderGit2
                                    size={25}
                                    className="mx-auto text-slate-600"
                                  />
                                  <p className="mt-3 text-sm text-slate-400">
                                    No projects found
                                  </p>
                                  <p className="mt-1 text-xs text-slate-600">
                                    Create a project to get started.
                                  </p>
                                  <button
                                    onClick={() =>
                                      handleNavigation('Projects')
                                    }
                                    className="mt-4 rounded-lg border border-cyan-400/30 px-4 py-2 text-xs font-medium text-cyan-300 hover:bg-cyan-400/10"
                                  >
                                    <Plus
                                      size={14}
                                      className="mr-1 inline"
                                    />
                                    View Projects
                                  </button>
                                </div>
                              )}
                            </div>
                          </div>

                          {/* Platform status */}
                          <div className="rounded-xl border border-white/[0.07] bg-[#101827] p-5">
                            <h3 className="font-semibold text-white">
                              Platform Status
                            </h3>
                            <p className="mt-1 text-xs text-slate-500">
                              Live service health checks
                            </p>

                            <div className="mt-6 space-y-5">
                              {[
                                {
                                  label: 'Backend API',
                                  detail: getStatusText(backendStatus),
                                  status: backendStatus,
                                  icon: ShieldCheck,
                                },
                                {
                                  label: 'Parser Worker',
                                  detail: getStatusText(parserStatus),
                                  status: parserStatus,
                                  icon: Braces,
                                },
                                {
                                  label: 'Analysis Engine',
                                  detail: 'Runs through backend API',
                                  status: 'online' as ServiceStatus,
                                  icon: Zap,
                                },
                              ].map((service) => {
                                const Icon = service.icon

                                return (
                                  <div
                                    key={service.label}
                                    className="flex items-start gap-3"
                                  >
                                    <div className="rounded-lg bg-white/[0.05] p-2 text-slate-400">
                                      <Icon size={17} />
                                    </div>

                                    <div className="min-w-0">
                                      <p className="text-sm font-medium text-slate-200">
                                        {service.label}
                                      </p>
                                      <p
                                        className={`mt-1 text-xs ${getStatusColor(
                                          service.status,
                                        )}`}
                                      >
                                        {service.detail}
                                      </p>
                                    </div>
                                  </div>
                                )
                              })}
                            </div>

                            <div className="mt-7 rounded-lg bg-cyan-400/[0.06] p-3">
                              <div className="flex items-center gap-2 text-xs font-medium text-cyan-300">
                                <Activity size={14} />
                                Service monitoring
                              </div>

                              <p className="mt-2 text-xs leading-5 text-slate-500">
                                Refresh to check the current health of
                                connected services.
                              </p>
                            </div>
                          </div>
                        </section>

                        {/* Bottom section */}
                        <section className="grid gap-5 md:grid-cols-2">
                          {/* Recent activity */}
                          <div className="rounded-xl border border-white/[0.07] bg-[#101827] p-5">
                            <div className="flex items-center gap-2">
                              <GitCommitHorizontal
                                size={18}
                                className="text-cyan-400"
                              />
                              <h3 className="text-sm font-semibold text-white">
                                Recent Activity
                              </h3>
                            </div>

                            <div className="mt-5 space-y-4">
                              {dashboardLoading &&
                              recentActivity.length === 0 ? (
                                <p className="py-8 text-center text-sm text-slate-500">
                                  Loading activity...
                                </p>
                              ) : projectsError && repositoriesError ? (
                                <p className="py-8 text-center text-sm text-red-400">
                                  Unable to load recent activity.
                                </p>
                              ) : recentActivity.length > 0 ? (
                                recentActivity.map((activity) => (
                                  <button
                                    key={activity.id}
                                    onClick={() => {
                                      if (activity.projectId) {
                                        navigate(
                                          `/projects/${activity.projectId}`,
                                          activity.repositoryId
                                            ? {
                                                state: {
                                                  repositoryId:
                                                    activity.repositoryId,
                                                },
                                              }
                                            : undefined,
                                        )
                                      }
                                    }}
                                    className="flex w-full items-start gap-3 rounded-lg p-2 text-left transition hover:bg-white/[0.04]"
                                  >
                                    <div className="mt-0.5 rounded-lg bg-cyan-400/10 p-2 text-cyan-400">
                                      {activity.title.startsWith('Project') ? (
                                        <Boxes size={16} />
                                      ) : (
                                        <GitBranch size={16} />
                                      )}
                                    </div>

                                    <div className="min-w-0 flex-1">
                                      <p className="text-sm font-medium text-slate-200">
                                        {activity.title}
                                      </p>
                                      <p className="mt-1 truncate text-xs text-slate-500">
                                        {activity.description}
                                      </p>
                                      <p className="mt-1 text-[11px] text-slate-600">
                                        {formatDate(activity.date)}
                                      </p>
                                    </div>

                                    <ArrowUpRight
                                      size={14}
                                      className="mt-1 shrink-0 text-slate-600"
                                    />
                                  </button>
                                ))
                              ) : (
                                <div className="py-8 text-center">
                                  <Clock3
                                    size={23}
                                    className="mx-auto text-slate-600"
                                  />
                                  <p className="mt-3 text-sm text-slate-400">
                                    No recent activity
                                  </p>
                                  <p className="mt-1 text-xs text-slate-600">
                                    Create a project or register a repository
                                    to get started.
                                  </p>
                                </div>
                              )}
                            </div>
                          </div>

                          {/* Intelligence insights */}
                          <div className="rounded-xl border border-white/[0.07] bg-[#101827] p-5">
                            <div className="flex items-center justify-between gap-3">
                              <div className="flex items-center gap-2">
                                <Sparkles
                                  size={18}
                                  className="text-cyan-400"
                                />
                                <h3 className="text-sm font-semibold text-white">
                                  Intelligence Insights
                                </h3>
                              </div>

                              <button
                                onClick={() => void refreshDashboard()}
                                disabled={
                                  insightsLoading || dashboardLoading
                                }
                                title="Refresh insights"
                                className="rounded-lg border border-white/10 p-2 text-slate-400 transition hover:border-cyan-400/30 hover:text-cyan-300 disabled:opacity-50"
                              >
                                <RefreshCw
                                  size={14}
                                  className={
                                    insightsLoading ? 'animate-spin' : ''
                                  }
                                />
                              </button>
                            </div>

                            <p className="mt-2 text-xs text-slate-500">
                              Dependency analysis from your analyzed
                              repositories.
                            </p>

                            {insightsLoading ? (
                              <div className="flex flex-col items-center py-10 text-center">
                                <RefreshCw
                                  size={22}
                                  className="animate-spin text-cyan-400"
                                />
                                <p className="mt-3 text-sm text-slate-400">
                                  Loading dependency insights...
                                </p>
                              </div>
                            ) : insightsError && insightGraphs.length === 0 ? (
                              <div className="py-9 text-center">
                                <Braces
                                  size={24}
                                  className="mx-auto text-slate-600"
                                />
                                <p className="mt-3 text-sm text-slate-400">
                                  No dependency insights available
                                </p>
                                <p className="mt-2 text-xs leading-5 text-slate-500">
                                  {insightsError}
                                </p>
                              </div>
                            ) : insightGraphs.length > 0 ? (
                              <>
                                {insightsError && (
                                  <p className="mt-4 rounded-lg border border-amber-400/20 bg-amber-400/[0.05] p-3 text-xs text-amber-300">
                                    {insightsError}
                                  </p>
                                )}

                                <div className="mt-5 grid grid-cols-2 gap-3">
                                  {insightMetrics.map((metric) => {
                                    const Icon = metric.icon

                                    return (
                                      <div
                                        key={metric.label}
                                        className="rounded-lg border border-white/[0.06] bg-white/[0.02] p-3"
                                      >
                                        <div className="flex items-center justify-between gap-2">
                                          <p className="text-xs text-slate-400">
                                            {metric.label}
                                          </p>
                                          <Icon
                                            size={15}
                                            className="shrink-0 text-cyan-400"
                                          />
                                        </div>

                                        <p className="mt-3 text-2xl font-bold text-white">
                                          {formatNumber(metric.value)}
                                        </p>

                                        <p className="mt-1 text-[10px] leading-4 text-slate-500">
                                          {metric.description}
                                        </p>
                                      </div>
                                    )
                                  })}
                                </div>

                                {/* Language distribution */}
                                <div className="mt-5 rounded-lg border border-white/[0.06] bg-white/[0.02] p-4">
                                  <div className="flex items-center justify-between">
                                    <p className="text-sm font-medium text-white">
                                      Language Distribution
                                    </p>
                                    <Code2
                                      size={16}
                                      className="text-cyan-400"
                                    />
                                  </div>

                                  {sortedLanguages.length > 0 ? (
                                    <div className="mt-4 space-y-3">
                                      {sortedLanguages.map(
                                        ([language, count]) => {
                                          const percentage =
                                            insightTotals.files > 0
                                              ? (count /
                                                  insightTotals.files) *
                                                100
                                              : 0

                                          return (
                                            <div key={language}>
                                              <div className="mb-1.5 flex items-center justify-between text-xs">
                                                <span className="text-slate-300">
                                                  {language}
                                                </span>
                                                <span className="text-slate-500">
                                                  {count} files ·{' '}
                                                  {percentage.toFixed(1)}%
                                                </span>
                                              </div>

                                              <div className="h-1.5 overflow-hidden rounded-full bg-white/[0.06]">
                                                <div
                                                  className="h-full rounded-full bg-cyan-400"
                                                  style={{
                                                    width: `${percentage}%`,
                                                  }}
                                                />
                                              </div>
                                            </div>
                                          )
                                        },
                                      )}
                                    </div>
                                  ) : (
                                    <p className="mt-3 text-xs text-slate-500">
                                      Language information is not available.
                                    </p>
                                  )}
                                </div>

                                {/* Dependency health */}
                                <div
                                  className={`mt-4 rounded-lg border p-3 ${
                                    insightTotals.unresolved > 0
                                      ? 'border-amber-400/20 bg-amber-400/[0.05]'
                                      : 'border-emerald-400/20 bg-emerald-400/[0.05]'
                                  }`}
                                >
                                  <div className="flex items-center gap-2">
                                    <Activity
                                      size={15}
                                      className={
                                        insightTotals.unresolved > 0
                                          ? 'text-amber-400'
                                          : 'text-emerald-400'
                                      }
                                    />
                                    <p
                                      className={`text-xs font-medium ${
                                        insightTotals.unresolved > 0
                                          ? 'text-amber-300'
                                          : 'text-emerald-300'
                                      }`}
                                    >
                                      {insightTotals.unresolved > 0
                                        ? 'Unresolved imports detected'
                                        : 'All detected imports resolved'}
                                    </p>
                                  </div>

                                  <p className="mt-1 text-xs text-slate-500">
                                    {insightTotals.unresolved > 0
                                      ? `${insightTotals.unresolved} unresolved import(s) need attention.`
                                      : 'No unresolved imports were reported by the available graphs.'}
                                  </p>
                                </div>

                                {/* Open latest graph */}
                                {latestAnalyzedRepository && (
                                  <button
                                    onClick={() =>
                                      openRepositoryGraph(
                                        latestAnalyzedRepository,
                                      )
                                    }
                                    className="mt-4 flex w-full items-center justify-center gap-2 rounded-lg border border-cyan-400/30 px-4 py-3 text-xs font-medium text-cyan-300 transition hover:bg-cyan-400/10"
                                  >
                                    Open Dependency Graph
                                    <ArrowUpRight size={14} />
                                  </button>
                                )}
                              </>
                            ) : (
                              <div className="py-9 text-center">
                                <Braces
                                  size={24}
                                  className="mx-auto text-slate-600"
                                />
                                <p className="mt-3 text-sm text-slate-400">
                                  No repositories available
                                </p>
                                <p className="mt-1 text-xs text-slate-500">
                                  Register and analyze a repository to see
                                  insights.
                                </p>
                              </div>
                            )}
                          </div>
                        </section>

                        <footer className="border-t border-white/[0.07] pt-5 text-center text-xs text-slate-600">
                          Codebase Intelligence Platform · Developer Workspace
                        </footer>
                      </div>
                    ) : (
                      <div className="rounded-xl border border-white/[0.07] bg-[#101827] p-8">
                        <h3 className="text-lg font-semibold text-white">
                          {activePage}
                        </h3>

                        <p className="mt-2 text-sm text-slate-400">
                          This section is under development.
                        </p>
                      </div>
                    )}
                  </>
                }
              />
            </Routes>
          </div>
        </main>
      </div>
    </div>
  )
}

export default App
