
import { useCallback, useEffect, useState } from 'react'
import {
  AlertCircle,
  RefreshCw,
  Network,
  FileCode2,
  Link2,
  Globe,
  CircleHelp,
  ArrowRight,
  X,
  ExternalLink,
} from 'lucide-react'

import { getDependencyGraph } from '../services/dependencyGraphService'

import type {
  DependencyGraphResponse,
  DependencyEdge,
} from '../types/dependencyGraph'

import DependencyGraph from './DependencyGraph'

interface DependencyGraphSectionProps {
  repositoryId: string
  onFileSelect?: (filePath: string) => void
}

export default function DependencyGraphSection({
  repositoryId,
  onFileSelect,
}: DependencyGraphSectionProps) {
  const [graph, setGraph] = useState<DependencyGraphResponse | null>(null)

  const [selectedEdge, setSelectedEdge] =
    useState<DependencyEdge | null>(null)

  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  const loadGraph = useCallback(async () => {
    if (!repositoryId) {
      setError('Repository ID is required.')
      setLoading(false)
      return
    }

    try {
      setLoading(true)
      setError('')
      setSelectedEdge(null)

      const data = await getDependencyGraph(repositoryId)
      setGraph(data)
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to load dependency graph.',
      )
    } finally {
      setLoading(false)
    }
  }, [repositoryId])

  useEffect(() => {
    void loadGraph()
  }, [loadGraph])

  const sourceNode = selectedEdge
    ? graph?.nodes.find((node) => node.id === selectedEdge.source)
    : null

  const targetNode = selectedEdge
    ? graph?.nodes.find((node) => node.id === selectedEdge.target)
    : null

  if (loading) {
    return (
      <div className="flex min-h-[300px] flex-col items-center justify-center rounded-xl border border-white/[0.07] bg-[#101827]">
        <RefreshCw className="animate-spin text-cyan-400" size={28} />
        <p className="mt-4 text-sm text-slate-400">
          Building dependency graph...
        </p>
      </div>
    )
  }

  if (error || !graph) {
    return (
      <div className="rounded-xl border border-red-500/20 bg-red-500/[0.05] p-8 text-center">
        <AlertCircle className="mx-auto text-red-400" size={30} />

        <h3 className="mt-4 text-base font-semibold text-white">
          Unable to load dependency graph
        </h3>

        <p className="mt-2 text-sm text-slate-400">
          {error || 'No graph data available.'}
        </p>

        <button
          onClick={() => void loadGraph()}
          className="mt-5 inline-flex items-center gap-2 rounded-lg border border-white/10 px-4 py-2 text-sm text-slate-300 hover:bg-white/5"
        >
          <RefreshCw size={15} />
          Try again
        </button>
      </div>
    )
  }

  return (
    <section className="space-y-5">
      <div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center">
        <div>
          <h2 className="flex items-center gap-2 text-base font-semibold text-white">
            <Network size={19} className="text-cyan-400" />
            Dependency Mapping
          </h2>

          <p className="mt-1 text-xs text-slate-500">
            Visualize internal relationships between source files.
          </p>
        </div>

        <button
          onClick={() => void loadGraph()}
          className="inline-flex items-center justify-center gap-2 rounded-lg border border-white/10 px-4 py-2 text-sm text-slate-300 hover:bg-white/5"
        >
          <RefreshCw size={15} />
          Refresh Graph
        </button>
      </div>

      <div className="grid grid-cols-2 gap-3 xl:grid-cols-4">
        {[
          {
            label: 'Source Files',
            value: graph.totalNodes,
            icon: FileCode2,
            color: 'text-cyan-400',
          },
          {
            label: 'Internal Connections',
            value: graph.totalInternalDependencies,
            icon: Link2,
            color: 'text-emerald-400',
          },
          {
            label: 'External Imports',
            value: graph.totalExternalDependencies,
            icon: Globe,
            color: 'text-blue-400',
          },
          {
            label: 'Unresolved Imports',
            value: graph.totalUnresolvedDependencies,
            icon: CircleHelp,
            color: 'text-amber-400',
          },
        ].map((metric) => {
          const Icon = metric.icon

          return (
            <div
              key={metric.label}
              className="rounded-xl border border-white/[0.07] bg-[#101827] p-4"
            >
              <div className="flex items-center justify-between gap-2">
                <span className="text-xs text-slate-400">
                  {metric.label}
                </span>
                <Icon size={17} className={metric.color} />
              </div>

              <p className="mt-3 text-2xl font-bold text-white">
                {metric.value}
              </p>
            </div>
          )
        })}
      </div>

      <div className="rounded-xl border border-white/[0.07] bg-[#101827] p-4">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
          <div>
            <h3 className="text-sm font-semibold text-white">
              Repository Dependency Graph
            </h3>

            <p className="mt-1 text-xs text-slate-500">
              {graph.repositoryName}
            </p>
          </div>

          <span className="rounded-full border border-emerald-500/20 bg-emerald-500/10 px-3 py-1 text-xs text-emerald-400">
            {graph.totalEdges} connections
          </span>
        </div>

        {graph.totalNodes === 0 ? (
          <div className="py-16 text-center text-sm text-slate-500">
            No source files found in this repository.
          </div>
        ) : (
          <DependencyGraph
            graph={graph}
            onNodeClick={onFileSelect}
            onEdgeClick={setSelectedEdge}
          />
        )}
      </div>

      {selectedEdge && (
        <div className="overflow-hidden rounded-xl border border-emerald-500/20 bg-[#101827]">
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/[0.07] p-4">
            <div className="flex items-center gap-2">
              <Link2 size={18} className="text-emerald-400" />

              <div>
                <h3 className="text-sm font-semibold text-white">
                  Dependency Details
                </h3>

                <p className="mt-1 text-xs text-slate-500">
                  Information about the selected connection.
                </p>
              </div>
            </div>

            <button
              onClick={() => setSelectedEdge(null)}
              title="Close dependency details"
              className="rounded-lg border border-white/10 p-2 text-slate-400 hover:bg-white/5 hover:text-white"
            >
              <X size={15} />
            </button>
          </div>

          <div className="space-y-5 p-4">
            <div className="grid gap-4 md:grid-cols-2">
              <div className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-4">
                <p className="mb-2 text-xs text-slate-500">
                  Source File
                </p>

                <div className="flex items-start gap-2">
                  <FileCode2
                    size={16}
                    className="mt-0.5 shrink-0 text-cyan-400"
                  />

                  <div className="min-w-0">
                    <p className="break-all text-sm font-medium text-white">
                      {sourceNode?.fileName ?? selectedEdge.source}
                    </p>

                    <p className="mt-1 break-all text-xs text-slate-500">
                      {sourceNode?.filePath ?? selectedEdge.source}
                    </p>
                  </div>
                </div>

                {onFileSelect && (
                  <button
                    onClick={() =>
                      onFileSelect(
                        sourceNode?.filePath ?? selectedEdge.source,
                      )
                    }
                    className="mt-4 inline-flex items-center gap-2 text-xs font-medium text-cyan-400 hover:text-cyan-300"
                  >
                    View source code
                    <ExternalLink size={13} />
                  </button>
                )}
              </div>

              <div className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-4">
                <p className="mb-2 text-xs text-slate-500">
                  Target File
                </p>

                <div className="flex items-start gap-2">
                  <FileCode2
                    size={16}
                    className="mt-0.5 shrink-0 text-emerald-400"
                  />

                  <div className="min-w-0">
                    <p className="break-all text-sm font-medium text-white">
                      {targetNode?.fileName ?? selectedEdge.target}
                    </p>

                    <p className="mt-1 break-all text-xs text-slate-500">
                      {targetNode?.filePath ?? selectedEdge.target}
                    </p>
                  </div>
                </div>

                {onFileSelect && (
                  <button
                    onClick={() =>
                      onFileSelect(
                        targetNode?.filePath ?? selectedEdge.target,
                      )
                    }
                    className="mt-4 inline-flex items-center gap-2 text-xs font-medium text-cyan-400 hover:text-cyan-300"
                  >
                    View source code
                    <ExternalLink size={13} />
                  </button>
                )}
              </div>
            </div>

            <div className="grid grid-cols-2 gap-3 md:grid-cols-3">
              <div className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-3">
                <p className="text-xs text-slate-500">
                  Dependency Type
                </p>

                <p className="mt-2 text-sm font-semibold capitalize text-emerald-400">
                  {selectedEdge.dependencyType}
                </p>
              </div>

              <div className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-3">
                <p className="text-xs text-slate-500">
                  Import Type
                </p>

                <p className="mt-2 text-sm font-semibold uppercase text-white">
                  {selectedEdge.importType}
                </p>
              </div>

              <div className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-3">
                <p className="text-xs text-slate-500">
                  Source Line
                </p>

                <p className="mt-2 text-sm font-semibold text-white">
                  {selectedEdge.startLine === selectedEdge.endLine
                    ? selectedEdge.startLine
                    : `${selectedEdge.startLine}–${selectedEdge.endLine}`}
                </p>
              </div>
            </div>

            <div className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-4">
              <p className="mb-2 text-xs text-slate-500">
                Import Path / Statement
              </p>

              <code className="break-all text-sm text-cyan-300">
                {selectedEdge.importPath}
              </code>
            </div>

            <div className="flex flex-wrap items-center gap-2 text-xs text-slate-500">
              <span>Source</span>
              <ArrowRight size={14} />
              <span>Target</span>
            </div>
          </div>
        </div>
      )}

      <p className="text-xs text-slate-500">
        Total imports detected: {graph.totalImports}
      </p>
    </section>
  )
}
