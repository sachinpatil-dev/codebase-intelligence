
import { useState } from 'react'
import {
  Activity,
  AlertCircle,
  ArrowDown,
  CheckCircle2,
  FileCode2,
  FlaskConical,
  Lightbulb,
  RefreshCw,
  ShieldAlert,
} from 'lucide-react'

import { analyzeChangeImpact } from '../services/repositoryService'

import type {
  ChangeImpactResponse,
  ImpactFile,
} from '../services/repositoryService'

import type { SourceFile } from '../types/repository'

interface ChangeImpactSectionProps {
  repositoryId: string
  sourceFiles: SourceFile[]
}

const riskStyles = {
  LOW: {
    text: 'text-emerald-400',
    background: 'bg-emerald-400/10',
    bar: 'bg-emerald-400',
    border: 'border-emerald-400/20',
  },
  MEDIUM: {
    text: 'text-yellow-400',
    background: 'bg-yellow-400/10',
    bar: 'bg-yellow-400',
    border: 'border-yellow-400/20',
  },
  HIGH: {
    text: 'text-orange-400',
    background: 'bg-orange-400/10',
    bar: 'bg-orange-400',
    border: 'border-orange-400/20',
  },
  CRITICAL: {
    text: 'text-red-400',
    background: 'bg-red-400/10',
    bar: 'bg-red-400',
    border: 'border-red-400/20',
  },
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

  const riskScore = Math.min(
    100,
    Math.max(0, Number(result?.riskScore ?? 0)),
  )

  const riskLevel = result?.riskLevel ?? 'LOW'
  const riskStyle = riskStyles[riskLevel] ?? riskStyles.LOW

  const affectedFiles: ImpactFile[] = result?.affectedFiles ?? []
  const affectedTestFiles: ImpactFile[] =
    result?.affectedTestFiles ?? []
  const recommendedActions = result?.recommendedActions ?? []

  return (
    <section className="mt-6 rounded-xl border border-purple-400/20 bg-[#090f1b] p-5">
      <div className="mb-5 flex flex-wrap items-center justify-between gap-3">
        <div>
          <div className="flex items-center gap-2">
            <Activity size={17} className="text-purple-400" />

            <h4 className="text-sm font-semibold text-white">
              Change Impact Intelligence
            </h4>
          </div>

          <p className="mt-1 text-xs text-slate-500">
            Analyze dependency impact, estimate change risk, and identify
            testing requirements.
          </p>
        </div>
      </div>

      {/* File selection */}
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

      {/* Error */}
      {error && (
        <div className="mt-4 flex items-start gap-2 rounded-lg border border-red-500/20 bg-red-500/[0.05] p-3 text-xs text-red-400">
          <AlertCircle size={15} className="mt-0.5 shrink-0" />
          {error}
        </div>
      )}

      {/* Results */}
      {result && (
        <div className="mt-6 space-y-6">

          {/* Changed file */}
          <div>
            <p className="text-xs text-slate-500">
              Changed source file
            </p>

            <p className="mt-1 break-all text-sm font-medium text-purple-300">
              {result.changedFilePath}
            </p>
          </div>

          {/* Risk assessment */}
          <div
            className={`rounded-xl border ${riskStyle.border} bg-[#101827] p-4`}
          >
            <div className="flex flex-wrap items-center justify-between gap-3">
              <div className="flex items-center gap-2">
                <ShieldAlert
                  size={18}
                  className={riskStyle.text}
                />

                <div>
                  <h5 className="text-xs font-semibold text-white">
                    Change Risk Assessment
                  </h5>

                  <p className="mt-1 text-[10px] text-slate-500">
                    Dependency-based heuristic score
                  </p>
                </div>
              </div>

              <span
                className={`rounded-full px-3 py-1.5 text-[10px] font-bold ${riskStyle.background} ${riskStyle.text}`}
              >
                {riskLevel} RISK
              </span>
            </div>

            <div className="mt-5">
              <p className="text-3xl font-bold text-white">
                {riskScore}
                <span className="ml-1 text-sm font-medium text-slate-500">
                  / 100
                </span>
              </p>

              <p className="mt-1 text-[10px] text-slate-500">
                Calculated from dependency reach and impact depth
              </p>
            </div>

            <div className="mt-4 h-2 overflow-hidden rounded-full bg-white/[0.07]">
              <div
                className={`h-full rounded-full transition-all duration-500 ${riskStyle.bar}`}
                style={{ width: `${riskScore}%` }}
              />
            </div>

            <p className="mt-3 text-[10px] text-slate-500">
              This is a heuristic indicator, not a prediction of production
              failure probability.
            </p>
          </div>

          {/* Metrics */}
          <div className="grid grid-cols-2 gap-3 lg:grid-cols-5">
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
                label: 'Maximum Depth',
                value: result.maximumImpactDepth,
              },
              {
                label: 'Affected Test Files',
                value: result.totalAffectedTestFiles,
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
                  {Number(metric.value ?? 0).toLocaleString()}
                </p>
              </div>
            ))}
          </div>

          {/* Affected test files */}
          <div>
            <div className="mb-3 flex items-center gap-2">
              <FlaskConical
                size={15}
                className="text-emerald-400"
              />

              <h5 className="text-xs font-semibold text-slate-300">
                Affected Test Files
              </h5>

              <span className="rounded-full bg-emerald-400/10 px-2 py-0.5 text-[10px] text-emerald-300">
                {affectedTestFiles.length}
              </span>
            </div>

            {affectedTestFiles.length === 0 ? (
              <div className="rounded-lg border border-white/[0.07] bg-[#101827] p-4">
                <p className="text-xs text-slate-400">
                  No affected test files were identified by the current
                  naming and path conventions.
                </p>
              </div>
            ) : (
              <div className="space-y-2">
                {affectedTestFiles.map((file) => (
                  <div
                    key={file.filePath}
                    className="flex flex-wrap items-center justify-between gap-2 rounded-lg border border-emerald-400/10 bg-[#101827] p-3"
                  >
                    <div className="flex min-w-0 items-center gap-2">
                      <FlaskConical
                        size={15}
                        className="shrink-0 text-emerald-400"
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

                    <span className="text-[10px] text-emerald-300">
                      {file.impactType} · Depth {file.impactDepth}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </div>

          {/* Recommendations */}
          <div>
            <div className="mb-3 flex items-center gap-2">
              <Lightbulb
                size={15}
                className="text-yellow-400"
              />

              <h5 className="text-xs font-semibold text-slate-300">
                Recommended Testing Actions
              </h5>
            </div>

            {recommendedActions.length === 0 ? (
              <p className="rounded-lg border border-white/[0.07] bg-[#101827] p-3 text-xs text-slate-400">
                No testing recommendations were returned.
              </p>
            ) : (
              <div className="space-y-2">
                {recommendedActions.map((action, index) => (
                  <div
                    key={`${index}-${action}`}
                    className="flex items-start gap-2 rounded-lg border border-white/[0.07] bg-[#101827] p-3"
                  >
                    <CheckCircle2
                      size={14}
                      className="mt-0.5 shrink-0 text-purple-400"
                    />

                    <p className="text-xs leading-relaxed text-slate-300">
                      {action}
                    </p>
                  </div>
                ))}
              </div>
            )}
          </div>

          {/* Complete affected files */}
          <div>
            <h5 className="mb-3 text-xs font-semibold text-slate-300">
              Complete Dependency Impact
            </h5>

            {affectedFiles.length === 0 ? (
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
                {affectedFiles.map((file) => (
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

                        {file.testFile && (
                          <span className="mt-2 inline-block rounded bg-emerald-400/10 px-2 py-0.5 text-[9px] text-emerald-300">
                            TEST FILE
                          </span>
                        )}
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
