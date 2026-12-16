
import { useEffect, useMemo, useState } from 'react'
import {
  Background,
  Controls,
  MiniMap,
  ReactFlow,
  useEdgesState,
  useNodesState,
  type Edge,
  type Node,
} from '@xyflow/react'
import '@xyflow/react/dist/style.css'

import type {
  DependencyGraphResponse,
  DependencyEdge,
  DependencyNode as DependencyNodeData,
} from '../types/dependencyGraph'

interface DependencyGraphProps {
  graph: DependencyGraphResponse
  onNodeClick?: (filePath: string) => void
  onEdgeClick?: (edge: DependencyEdge) => void
}

function getNodeColor(language: string) {
  switch (language.toLowerCase()) {
    case 'java':
      return '#f59e0b'
    case 'python':
      return '#3b82f6'
    case 'javascript':
    case 'typescript':
      return '#eab308'
    case 'c++':
    case 'c':
      return '#a78bfa'
    default:
      return '#71717a'
  }
}

function createGraphNodes(
  files: DependencyNodeData[],
  selectedNodeId: string | null,
  connectedNodeIds: Set<string>
): Node[] {
  const columns = Math.max(1, Math.ceil(Math.sqrt(files.length)))

  return files.map((file, index) => {
    const isSelected = file.id === selectedNodeId
    const isConnected = connectedNodeIds.has(file.id)

    let borderColor = getNodeColor(file.language)
    let backgroundColor = '#18181b'
    let opacity = 1

    if (selectedNodeId) {
      if (isSelected) {
        borderColor = '#3b82f6'
        backgroundColor = '#172554'
      } else if (isConnected) {
        borderColor = '#06b6d4'
        backgroundColor = '#083344'
      } else {
        opacity = 0.3
      }
    }

    return {
      id: file.id,
      position: {
        x: (index % columns) * 260,
        y: Math.floor(index / columns) * 150,
      },
      data: {
        label: (
          <div className="min-w-[180px] space-y-2">
            <div className="flex items-center gap-2">
              <span
                className="h-2.5 w-2.5 rounded-full"
                style={{ backgroundColor: getNodeColor(file.language) }}
              />

              <span className="truncate text-sm font-semibold text-white">
                {file.fileName}
              </span>
            </div>

            <p className="max-w-[210px] truncate text-xs text-zinc-400">
              {file.filePath}
            </p>

            <div className="flex justify-between text-xs text-zinc-400">
              <span>{file.language}</span>
              <span>{file.totalLines} lines</span>
            </div>

            {isSelected && (
              <p className="text-xs font-semibold text-blue-300">
                Selected file
              </p>
            )}

            {!isSelected && isConnected && (
              <p className="text-xs font-semibold text-cyan-300">
                Connected file
              </p>
            )}
          </div>
        ),
      },
      style: {
        background: backgroundColor,
        border: `2px solid ${borderColor}`,
        borderRadius: '10px',
        padding: '12px',
        width: 235,
        opacity,
        transition: 'all 0.2s ease',
      },
    }
  })
}

function createGraphEdges(
  graph: DependencyGraphResponse,
  selectedNodeId: string | null
): Edge[] {
  return graph.edges.map((edge) => {
    const isConnected =
      selectedNodeId !== null &&
      (edge.source === selectedNodeId ||
        edge.target === selectedNodeId)

    return {
      id: edge.id,
      source: edge.source,
      target: edge.target,
      label: edge.importPath,
      animated: isConnected || selectedNodeId === null,
      style: {
        stroke: isConnected ? '#22c55e' : '#52525b',
        strokeWidth: isConnected ? 3 : 2,
        opacity: selectedNodeId
          ? isConnected
            ? 1
            : 0.12
          : 1,
      },
      labelStyle: {
        fill: isConnected ? '#86efac' : '#a1a1aa',
        fontSize: 10,
      },
      labelBgStyle: {
        fill: '#18181b',
        fillOpacity: 0.9,
      },
    }
  })
}

export default function DependencyGraph({
  graph,
  onNodeClick,
  onEdgeClick,
}: DependencyGraphProps) {
  const [searchQuery, setSearchQuery] = useState('')
  const [selectedLanguage, setSelectedLanguage] = useState('all')
  const [selectedNodeId, setSelectedNodeId] = useState<string | null>(null)

  const languages = useMemo(
    () =>
      [...new Set(graph.nodes.map((node) => node.language))]
        .filter(Boolean)
        .sort(),
    [graph.nodes]
  )

  const filteredFiles = useMemo(() => {
    const query = searchQuery.trim().toLowerCase()

    return graph.nodes.filter((file) => {
      const matchesSearch =
        !query ||
        file.fileName.toLowerCase().includes(query) ||
        file.filePath.toLowerCase().includes(query)

      const matchesLanguage =
        selectedLanguage === 'all' ||
        file.language.toLowerCase() === selectedLanguage.toLowerCase()

      return matchesSearch && matchesLanguage
    })
  }, [graph.nodes, searchQuery, selectedLanguage])

  const filteredFileIds = useMemo(
    () => new Set(filteredFiles.map((file) => file.id)),
    [filteredFiles]
  )

  const filteredGraph = useMemo(
    () => ({
      ...graph,
      nodes: filteredFiles,
      edges: graph.edges.filter(
        (edge) =>
          filteredFileIds.has(edge.source) &&
          filteredFileIds.has(edge.target)
      ),
    }),
    [graph, filteredFiles, filteredFileIds]
  )

  useEffect(() => {
    if (selectedNodeId && !filteredFileIds.has(selectedNodeId)) {
      setSelectedNodeId(null)
    }
  }, [selectedNodeId, filteredFileIds])

  const connectedNodeIds = useMemo(() => {
    const connected = new Set<string>()

    if (selectedNodeId) {
      filteredGraph.edges.forEach((edge) => {
        if (edge.source === selectedNodeId) {
          connected.add(edge.target)
        }

        if (edge.target === selectedNodeId) {
          connected.add(edge.source)
        }
      })
    }

    return connected
  }, [filteredGraph.edges, selectedNodeId])

  // Selected file information
  const selectedFile = filteredGraph.nodes.find(
    (file) => file.id === selectedNodeId
  )

  // Files that import the selected file
  const incomingDependencies = filteredGraph.edges.filter(
    (edge) => edge.target === selectedNodeId
  )

  // Files imported by the selected file
  const outgoingDependencies = filteredGraph.edges.filter(
    (edge) => edge.source === selectedNodeId
  )

  // Unique directly connected files
  const totalConnections = connectedNodeIds.size

  // Direct dependency impact
  const dependencyImpact = totalConnections

  const initialNodes = useMemo(
    () =>
      createGraphNodes(
        filteredGraph.nodes,
        selectedNodeId,
        connectedNodeIds
      ),
    [filteredGraph.nodes, selectedNodeId, connectedNodeIds]
  )

  const initialEdges = useMemo(
    () => createGraphEdges(filteredGraph, selectedNodeId),
    [filteredGraph, selectedNodeId]
  )

  const [nodes, setNodes, onNodesChange] = useNodesState(initialNodes)
  const [edges, setEdges, onEdgesChange] = useEdgesState(initialEdges)

  useEffect(() => {
    setNodes(initialNodes)
    setEdges(initialEdges)
  }, [initialNodes, initialEdges, setNodes, setEdges])

  const handleNodeClick = (filePath: string) => {
    setSelectedNodeId((current) =>
      current === filePath ? null : filePath
    )

    onNodeClick?.(filePath)
  }

  const getFileName = (filePath: string) => {
    const file = graph.nodes.find((node) => node.id === filePath)
    return file?.fileName ?? filePath
  }

  return (
    <div className="space-y-3">
      {/* Search and language filters */}
      <div className="flex flex-col gap-3 rounded-xl border border-zinc-800 bg-zinc-900 p-3 sm:flex-row">
        <div className="flex-1">
          <label className="mb-1 block text-xs font-medium text-zinc-400">
            Search files
          </label>

          <input
            type="text"
            value={searchQuery}
            onChange={(event) => setSearchQuery(event.target.value)}
            placeholder="Search filename or path..."
            className="w-full rounded-lg border border-zinc-700 bg-zinc-950 px-3 py-2 text-sm text-white outline-none focus:border-blue-500"
          />
        </div>

        <div className="sm:w-52">
          <label className="mb-1 block text-xs font-medium text-zinc-400">
            Filter by language
          </label>

          <select
            value={selectedLanguage}
            onChange={(event) => setSelectedLanguage(event.target.value)}
            className="w-full rounded-lg border border-zinc-700 bg-zinc-950 px-3 py-2 text-sm text-white outline-none focus:border-blue-500"
          >
            <option value="all">All languages</option>

            {languages.map((language) => (
              <option key={language} value={language}>
                {language}
              </option>
            ))}
          </select>
        </div>

        <div className="flex items-end">
          <button
            type="button"
            onClick={() => {
              setSearchQuery('')
              setSelectedLanguage('all')
              setSelectedNodeId(null)
            }}
            className="rounded-lg border border-zinc-700 px-4 py-2 text-sm text-zinc-300 hover:bg-zinc-800"
          >
            Reset filters
          </button>
        </div>
      </div>

      {/* Graph counts */}
      <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-zinc-400">
        <span>
          Showing {filteredFiles.length} of {graph.totalNodes} files
        </span>

        <span>
          {filteredGraph.edges.length} visible dependencies
        </span>
      </div>

      {/* Selection information */}
      {selectedNodeId && selectedFile && (
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-blue-900 bg-blue-950/40 px-4 py-3">
          <div className="text-sm text-blue-200">
            <span className="font-semibold">File selected:</span>{' '}
            {selectedFile.fileName}

            <span className="ml-2 text-xs text-blue-300">
              {connectedNodeIds.size} connected files
            </span>
          </div>

          <button
            type="button"
            onClick={() => setSelectedNodeId(null)}
            className="rounded-lg border border-blue-800 px-3 py-1.5 text-xs text-blue-200 hover:bg-blue-900"
          >
            Clear selection
          </button>
        </div>
      )}

      {/* File-level dependency metrics */}
      {selectedNodeId && selectedFile && (
        <div className="space-y-4 rounded-xl border border-zinc-800 bg-zinc-900 p-4">
          <div>
            <h3 className="text-base font-semibold text-white">
              File Dependency Metrics
            </h3>

            <p className="mt-1 break-all text-xs text-zinc-400">
              {selectedFile.filePath}
            </p>
          </div>

          <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
            <div className="rounded-lg border border-zinc-800 bg-zinc-950 p-3">
              <p className="text-xs text-zinc-400">
                Incoming dependencies
              </p>

              <p className="mt-2 text-2xl font-semibold text-blue-400">
                {incomingDependencies.length}
              </p>

              <p className="mt-1 text-xs text-zinc-500">
                Files importing this file
              </p>
            </div>

            <div className="rounded-lg border border-zinc-800 bg-zinc-950 p-3">
              <p className="text-xs text-zinc-400">
                Outgoing dependencies
              </p>

              <p className="mt-2 text-2xl font-semibold text-cyan-400">
                {outgoingDependencies.length}
              </p>

              <p className="mt-1 text-xs text-zinc-500">
                Files imported by this file
              </p>
            </div>

            <div className="rounded-lg border border-zinc-800 bg-zinc-950 p-3">
              <p className="text-xs text-zinc-400">
                Total connections
              </p>

              <p className="mt-2 text-2xl font-semibold text-green-400">
                {totalConnections}
              </p>

              <p className="mt-1 text-xs text-zinc-500">
                Unique connected files
              </p>
            </div>

            <div className="rounded-lg border border-zinc-800 bg-zinc-950 p-3">
              <p className="text-xs text-zinc-400">
                Dependency impact
              </p>

              <p className="mt-2 text-2xl font-semibold text-amber-400">
                {dependencyImpact}
              </p>

              <p className="mt-1 text-xs text-zinc-500">
                Directly affected connections
              </p>
            </div>
          </div>

          {/* Incoming dependency list */}
          <div className="grid gap-4 lg:grid-cols-2">
            <div className="rounded-lg border border-zinc-800 bg-zinc-950 p-3">
              <h4 className="mb-3 text-sm font-semibold text-blue-300">
                Incoming Dependencies
              </h4>

              {incomingDependencies.length === 0 ? (
                <p className="text-xs text-zinc-500">
                  No incoming dependencies found.
                </p>
              ) : (
                <div className="space-y-2">
                  {incomingDependencies.map((edge) => (
                    <div
                      key={edge.id}
                      className="rounded-md border border-zinc-800 p-2"
                    >
                      <p className="text-sm text-zinc-200">
                        {getFileName(edge.source)}
                      </p>

                      <p className="mt-1 break-all text-xs text-zinc-500">
                        {edge.importPath}
                      </p>
                    </div>
                  ))}
                </div>
              )}
            </div>

            {/* Outgoing dependency list */}
            <div className="rounded-lg border border-zinc-800 bg-zinc-950 p-3">
              <h4 className="mb-3 text-sm font-semibold text-cyan-300">
                Outgoing Dependencies
              </h4>

              {outgoingDependencies.length === 0 ? (
                <p className="text-xs text-zinc-500">
                  No outgoing dependencies found.
                </p>
              ) : (
                <div className="space-y-2">
                  {outgoingDependencies.map((edge) => (
                    <div
                      key={edge.id}
                      className="rounded-md border border-zinc-800 p-2"
                    >
                      <p className="text-sm text-zinc-200">
                        {getFileName(edge.target)}
                      </p>

                      <p className="mt-1 break-all text-xs text-zinc-500">
                        {edge.importPath}
                      </p>
                    </div>
                  ))}
                </div>
              )}
            </div>
          </div>
        </div>
      )}

      {/* Graph legend */}
      <div className="flex flex-wrap gap-4 text-xs text-zinc-400">
        <span className="flex items-center gap-2">
          <span className="h-3 w-3 rounded border-2 border-blue-500" />
          Selected file
        </span>

        <span className="flex items-center gap-2">
          <span className="h-3 w-3 rounded border-2 border-cyan-500" />
          Connected file
        </span>

        <span className="flex items-center gap-2">
          <span className="h-3 w-3 rounded border-2 border-zinc-500" />
          Other files
        </span>
      </div>

      {/* Dependency graph */}
      {filteredFiles.length === 0 ? (
        <div className="flex h-64 items-center justify-center rounded-xl border border-zinc-800 bg-zinc-950 text-sm text-zinc-400">
          No files match your search or language filter.
        </div>
      ) : (
        <div className="h-[650px] w-full overflow-hidden rounded-xl border border-zinc-800 bg-zinc-950">
          <ReactFlow
            nodes={nodes}
            edges={edges}
            onNodesChange={onNodesChange}
            onEdgesChange={onEdgesChange}
            onNodeClick={(_, node) => handleNodeClick(node.id)}
            onEdgeClick={(_, edge) => {
              const selectedEdge = graph.edges.find(
                (item) => item.id === edge.id
              )

              if (selectedEdge) {
                onEdgeClick?.(selectedEdge)
              }
            }}
            fitView
            minZoom={0.1}
            maxZoom={2}
            attributionPosition="bottom-left"
          >
            <Background color="#3f3f46" gap={20} />
            <Controls />

            <MiniMap
              nodeColor={(node) => {
                if (node.id === selectedNodeId) {
                  return '#3b82f6'
                }

                if (connectedNodeIds.has(node.id)) {
                  return '#06b6d4'
                }

                const file = filteredGraph.nodes.find(
                  (item) => item.id === node.id
                )

                return file
                  ? getNodeColor(file.language)
                  : '#71717a'
              }}
              maskColor="rgba(9, 9, 11, 0.7)"
            />
          </ReactFlow>
        </div>
      )}
    </div>
  )
}
