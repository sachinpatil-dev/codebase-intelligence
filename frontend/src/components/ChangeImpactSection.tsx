
import { useState } from 'react'
import {
  Activity,
  AlertCircle,
  ArrowDown,
  FileCode2,
  RefreshCw,
} from 'lucide-react'

import {
  analyzeChangeImpact,
} from '../services/repositoryService'

import type {
  ChangeImpactResponse,
} from '../services/repositoryService'

import type { SourceFile } from '../types/repository'

interface ChangeImpactSectionProps {
  repositoryId: string
  sourceFiles: SourceFile[]
}

export default function ChangeImpactSection({
  repositoryId,
  sourceFiles,
}: ChangeImpactSectionProps) {
  const [selectedPath, setSelectedPath] = useState('')
  const [result, setResult] = useState<ChangeImpactResponse | null>(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')

  const handleAnalyze = async () => {
    if (!selectedPath) {
      setError('Please select a source file.')
      return
    }

    try {
      setLoading(true)
      setError('')
      setResult(null)

      const response = await analyzeChangeImpact(
        repositoryId,
        selectedPath,
      )

      setResult(response)
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to analyze change impact.',
      )
    } finally {
      setLoading(false)
    }
  }

  return (
    <section className="mt-6 rounded-xl border border-purple-400/20 bg-[#090f1b] p-5">
      <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
        <div>
          <div className="flex items-center gap-2">
            <Activity size={17} className="text-purple-400" />
            <h4 className="text-sm font-semibold text-white">
              Change Impact Analysis
            </h4>
          </div>

          <p className="mt-1 text-xs text-slate-500">
            Identify files affected by changes to a selected source file.
          </p>
        </div>
      </div>

      <div className="flex flex-col gap-3 sm:flex-row">
        <select
          value={selectedPath}
          onChange={(event) => {
            setSelectedPath(event.target.value)
            setResult(null)
            setError('')
          }}
          className="min-w-0 flex-1 rounded-lg border border-white/10 bg-[#101827] px-3 py-2.5 text-xs text-white outline-none focus:border-purple-400"
        >
          <option value="">Select a source file...</option>

          {sourceFiles.map((file) => (
            <option key={file.filePath} value={file.filePath}>
              {file.filePath}
            </option>
          ))}
        </select>

        <button
          onClick={() => void handleAnalyze()}
          disabled={loading || !selectedPath}
          className="flex items-center justify-center gap-2 rounded-lg bg-purple-400 px-4 py-2.5 text-xs font-semibold text-slate-950 transition hover:bg-purple-300 disabled:cursor-not-allowed disabled:opacity-50"
        >
          {loading ? (
            <RefreshCw size={14} className="animate-spin" />
          ) : (
            <Activity size={14} />
          )}

          {loading ? 'Analyzing...' : 'Analyze Impact'}
        </button>
      </div>

      {error && (
        <div className="mt-4 flex items-start gap-2 rounded-lg border border-red-500/20 bg-red-500/[0.05] p-3 text-xs text-red-400">
          <AlertCircle size={15} className="mt-0.5 shrink-0" />
          {error}
        </div>
      )}

      {result && (
        <div className="mt-6 space-y-5">
          <div>
            <p className="text-xs text-slate-500">Changed source file</p>
            <p className="mt-1 break-all text-sm font-medium text-purple-300">
              {result.changedFilePath}
            </p>
          </div>

          <div className="grid grid-cols-2 gap-3 lg:grid-cols-4">
            {[
              {
                label: 'Affected Files',
                value: result.totalAffectedFiles,
              },
              {
                label: 'Direct Dependencies',
                value: result.totalDirectDependencies,
              },
              {
                label: 'Transitive Dependencies',
                value: result.totalTransitiveDependencies,
              },
              {
                label: 'Maximum Impact Depth',
                value: result.maximumImpactDepth,
              },
            ].map((metric) => (
              <div
                key={metric.label}
                className="rounded-lg border border-white/[0.07] bg-[#101827] p-3"
              >
                <p className="text-[10px] text-slate-500">
                  {metric.label}
                </p>

                <p className="mt-2 text-xl font-bold text-white">
                  {metric.value.toLocaleString()}
                </p>
              </div>
            ))}
          </div>

          <div>
            <h5 className="mb-3 text-xs font-semibold text-slate-300">
              Affected Files
            </h5>

            {result.affectedFiles.length === 0 ? (
              <div className="rounded-lg border border-white/[0.07] bg-[#101827] p-5 text-center">
                <FileCode2
                  size={22}
                  className="mx-auto text-slate-500"
                />
                <p className="mt-2 text-xs text-slate-400">
                  No dependent files were found.
                </p>
              </div>
            ) : (
              <div className="space-y-2">
                {result.affectedFiles.map((file) => (
                  <div
                    key={file.filePath}
                    className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-white/[0.07] bg-[#101827] p-3"
                  >
                    <div className="flex min-w-0 items-center gap-3">
                      <FileCode2
                        size={16}
                        className="shrink-0 text-cyan-400"
                      />

                      <div className="min-w-0">
                        <p className="break-all text-xs font-medium text-white">
                          {file.fileName}
                        </p>

                        <p className="mt-1 break-all text-[10px] text-slate-500">
                          {file.filePath}
                        </p>
                      </div>
                    </div>

                    <div className="flex shrink-0 items-center gap-2">
                      <span
                        className={`rounded-full px-2 py-1 text-[10px] ${
                          file.impactType === 'DIRECT'
                            ? 'bg-amber-400/10 text-amber-300'
                            : 'bg-purple-400/10 text-purple-300'
                        }`}
                      >
                        {file.impactType}
                      </span>

                      <span className="flex items-center gap-1 text-[10px] text-slate-400">
                        <ArrowDown size={11} />
                        Depth {file.impactDepth}
                      </span>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}
    </section>
  )
}
