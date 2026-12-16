
import { useState } from 'react'
import {
  Activity,
  ArrowUpRight,
  Bell,
  Boxes,
  Braces,
  ChevronDown,
  CircleHelp,
  Code2,
  Command,
  GitBranch,
  GitCommitHorizontal,
  LayoutDashboard,
  Plus,
  Search,
  Settings,
  ShieldCheck,
  Sparkles,
  FolderGit2,
  Clock3,
  Zap,
} from 'lucide-react'

import { Routes, Route, useLocation, useNavigate } from 'react-router-dom'
import ProjectsPage from './pages/ProjectsPage'
import ProjectDetailsPage from './pages/ProjectDetailsPage'

const navigation = [
  { label: 'Overview', icon: LayoutDashboard },
  { label: 'Projects', icon: Boxes },
  { label: 'Repositories', icon: FolderGit2 },
  { label: 'Code Analysis', icon: Code2 },
  { label: 'Dependencies', icon: GitBranch },
]

const metrics = [
  {
    label: 'Total Projects',
    value: '—',
    description: 'Your registered projects',
    icon: Boxes,
  },
  {
    label: 'Repositories',
    value: '—',
    description: 'Connected repositories',
    icon: GitBranch,
  },
  {
    label: 'Source Files',
    value: '—',
    description: 'Files discovered',
    icon: Braces,
  },
  {
    label: 'Analyses',
    value: '—',
    description: 'Completed analyses',
    icon: Activity,
  },
]

function App() {
  const [activePage, setActivePage] = useState('Overview')
  const [search, setSearch] = useState('')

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
              Help & Support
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

              {/* Projects list */}
              <Route
                path="/projects"
                element={<ProjectsPage />}
              />

              {/* Individual project details */}
              <Route
                path="/projects/:id"
                element={<ProjectDetailsPage />}
              />

              {/* Dashboard and other sections */}
              <Route
                path="*"
                element={
                  <>
                    {activePage === 'Overview' ? (

                      /* Dashboard body */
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
                              Analyze repositories, explore code structures, discover
                              dependencies and understand the impact of code changes.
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

                        {/* Metrics */}
                        <section>
                          <div className="mb-4 flex items-center justify-between">
                            <h3 className="text-sm font-semibold text-white">
                              Workspace Overview
                            </h3>
                            <span className="text-xs text-slate-500">
                              Live data pending API integration
                            </span>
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
                                    {metric.value}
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

                          {/* Projects panel */}
                          <div className="rounded-xl border border-white/[0.07] bg-[#101827] p-5 xl:col-span-2">
                            <div className="flex items-center justify-between">
                              <div>
                                <h3 className="font-semibold text-white">Projects</h3>
                                <p className="mt-1 text-xs text-slate-500">
                                  Your codebase workspaces
                                </p>
                              </div>

                              <button
                                onClick={() => handleNavigation('Projects')}
                                className="text-xs font-medium text-cyan-400 hover:text-cyan-300"
                              >
                                View all <ArrowUpRight size={13} className="inline" />
                              </button>
                            </div>

                            <div className="mt-6 rounded-xl border border-dashed border-white/10 px-5 py-12 text-center">
                              <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-xl bg-cyan-400/10 text-cyan-400">
                                <FolderGit2 size={23} />
                              </div>

                              <h4 className="mt-4 text-sm font-semibold text-white">
                                Your projects will appear here
                              </h4>

                              <p className="mx-auto mt-2 max-w-sm text-xs leading-5 text-slate-500">
                                Connect a repository to begin exploring its architecture,
                                source files and dependencies.
                              </p>

                              <button
                                onClick={() => handleNavigation('Projects')}
                                className="mt-5 rounded-lg border border-cyan-400/30 px-4 py-2 text-xs font-medium text-cyan-300 hover:bg-cyan-400/10"
                              >
                                <Plus size={14} className="mr-1 inline" />
                                View your projects
                              </button>
                            </div>
                          </div>

                          {/* System status */}
                          <div className="rounded-xl border border-white/[0.07] bg-[#101827] p-5">
                            <h3 className="font-semibold text-white">Platform Status</h3>
                            <p className="mt-1 text-xs text-slate-500">
                              Intelligence services
                            </p>

                            <div className="mt-6 space-y-5">
                              {[
                                {
                                  label: 'Backend API',
                                  detail: 'Integration pending',
                                  icon: ShieldCheck,
                                },
                                {
                                  label: 'Parser Worker',
                                  detail: 'Integration pending',
                                  icon: Braces,
                                },
                                {
                                  label: 'Analysis Engine',
                                  detail: 'Under development',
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

                                    <div>
                                      <p className="text-sm font-medium text-slate-200">
                                        {service.label}
                                      </p>
                                      <p className="mt-1 text-xs text-slate-500">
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
                                Development mode
                              </div>

                              <p className="mt-2 text-xs leading-5 text-slate-500">
                                Connect your backend services to enable live platform
                                monitoring.
                              </p>
                            </div>
                          </div>
                        </section>

                        {/* Bottom section */}
                        <section className="grid gap-5 md:grid-cols-2">

                          {/* Recent activity */}
                          <div className="rounded-xl border border-white/[0.07] bg-[#101827] p-5">
                            <div className="flex items-center gap-2">
                              <GitCommitHorizontal size={18} className="text-cyan-400" />
                              <h3 className="text-sm font-semibold text-white">
                                Recent Activity
                              </h3>
                            </div>

                            <div className="mt-5 flex flex-col items-center py-7 text-center">
                              <Clock3 size={23} className="text-slate-600" />

                              <p className="mt-3 text-sm text-slate-400">
                                No recent activity
                              </p>

                              <p className="mt-1 text-xs text-slate-600">
                                Repository and analysis events will appear here.
                              </p>
                            </div>
                          </div>

                          {/* Intelligence insights */}
                          <div className="rounded-xl border border-white/[0.07] bg-[#101827] p-5">
                            <div className="flex items-center gap-2">
                              <Sparkles size={18} className="text-cyan-400" />
                              <h3 className="text-sm font-semibold text-white">
                                Intelligence Insights
                              </h3>
                            </div>

                            <div className="mt-5 flex flex-col items-center py-7 text-center">
                              <Braces size={23} className="text-slate-600" />

                              <p className="mt-3 text-sm text-slate-400">
                                Insights coming soon
                              </p>

                              <p className="mt-1 text-xs text-slate-600">
                                Code quality and dependency insights will appear here.
                              </p>
                            </div>
                          </div>
                        </section>

                        {/* Footer */}
                        <footer className="border-t border-white/[0.07] pt-5 text-center text-xs text-slate-600">
                          Codebase Intelligence Platform · Developer Workspace
                        </footer>
                      </div>

                    ) : (

                      /* Other pages */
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
