
import { useRef, useState } from 'react'
import {
  AlertCircle,
  CheckCircle2,
  GitCompareArrows,
  RefreshCw,
  ShieldAlert,
  Activity,
  FileCode2,
  LoaderCircle,
  FlaskConical,
  FileWarning,
  TestTube2,
} from 'lucide-react'

import {
  analyzeGitImpact,
  compareGitCommits,
  fetchGitHistory,
  fetchGitFileDiff,
} from '../services/gitService'

import GitDiffViewer from './GitDiffViewer'

import type {
  GitComparisonResponse,
  GitFetchResponse,
  GitImpactResponse,
  GitFileChange,
  GitFileDiffResponse,
  GitImpactFile,
} from '../types/git'

interface GitIntelligenceSectionProps {
  repositoryId: string
  repositoryName: string
}

export default function GitIntelligenceSection({
  repositoryId,
  repositoryName,
}: GitIntelligenceSectionProps) {
  const [baseCommit, setBaseCommit] = useState('')
  const [headCommit, setHeadCommit] = useState('')
  const [fetchResult, setFetchResult] = useState<GitFetchResponse | null>(null)
  const [comparison, setComparison] = useState<GitComparisonResponse | null>(null)
  const [impact, setImpact] = useState<GitImpactResponse | null>(null)
  const [selectedChange, setSelectedChange] = useState<GitFileChange | null>(null)
  const [fileDiff, setFileDiff] = useState<GitFileDiffResponse | null>(null)
  const [diffLoading, setDiffLoading] = useState(false)
  const [diffError, setDiffError] = useState('')
  const [loading, setLoading] = useState('')
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  const diffRequestId = useRef(0)

  const handleFetch = async () => {
    try {
      diffRequestId.current++
      setDiffLoading(false)
      setLoading('fetch')
      setError('')
      setSuccess('')
      setComparison(null)
      setImpact(null)
      setSelectedChange(null)
      setFileDiff(null)
      setDiffError('')

      const result = await fetchGitHistory(repositoryId, 50)

      setFetchResult(result)
      setHeadCommit(result.latestFetchedCommit)
      setSuccess(result.message || 'Remote Git history fetched successfully.')
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'Unable to fetch Git history.',
      )
    } finally {
      setLoading('')
    }
  }

  const validateCommits = () => {
    if (!baseCommit.trim() || !headCommit.trim()) {
      setError('Enter both the base commit and head commit.')
      return false
    }

    if (baseCommit.trim() === headCommit.trim()) {
      setError('Base and head commits must be different.')
      return false
    }

    return true
  }

  const handleCompare = async () => {
    setError('')
    setSuccess('')

    if (!validateCommits()) return

    try {
      diffRequestId.current++
      setDiffLoading(false)
      setLoading('compare')
      setComparison(null)
      setImpact(null)
      setSelectedChange(null)
      setFileDiff(null)
      setDiffError('')

      const result = await compareGitCommits(
        repositoryId,
        baseCommit.trim(),
        headCommit.trim(),
      )

      setComparison(result)
      setSuccess('Git commit comparison completed.')
    } catch (err) {
      setError(
        err instanceof Error ? err.message : 'Unable to compare commits.',
      )
    } finally {
      setLoading('')
    }
  }

  const handleImpact = async () => {
    setError('')
    setSuccess('')

    if (!validateCommits()) return

    try {
      diffRequestId.current++
      setDiffLoading(false)
      setSelectedChange(null)
      setFileDiff(null)
      setDiffError('')
      setLoading('impact')
      setImpact(null)

      const result = await analyzeGitImpact(
        repositoryId,
        baseCommit.trim(),
        headCommit.trim(),
      )

      setImpact(result)
      setSuccess('Git change impact analysis completed.')
    } catch (err) {
      setError(
        err instanceof Error
          ? err.message
          : 'Unable to analyze Git change impact.',
      )
    } finally {
      setLoading('')
    }
  }

  const handleFileSelect = async (change: GitFileChange) => {
    const requestId = ++diffRequestId.current
    const filePath = change.newPath || change.oldPath

    setSelectedChange(change)
    setFileDiff(null)
    setDiffError('')

    if (!filePath) {
      setDiffLoading(false)
      setDiffError('Unable to identify the selected file path.')
      return
    }

    setDiffLoading(true)

    try {
      const result = await fetchGitFileDiff(
        repositoryId,
        baseCommit.trim(),
        headCommit.trim(),
        filePath,
      )

      if (requestId !== diffRequestId.current) return

      setFileDiff(result)
    } catch (err) {
      if (requestId !== diffRequestId.current) return

      setDiffError(
        err instanceof Error ? err.message : 'Unable to load file diff.',
      )
    } finally {
      if (requestId === diffRequestId.current) {
        setDiffLoading(false)
      }
    }
  }

  const riskColor = (level: string) => {
    switch (level.toUpperCase()) {
      case 'LOW':
        return 'text-emerald-400 border-emerald-500/20 bg-emerald-500/10'
      case 'MEDIUM':
        return 'text-amber-400 border-amber-500/20 bg-amber-500/10'
      case 'HIGH':
        return 'text-orange-400 border-orange-500/20 bg-orange-500/10'
      case 'CRITICAL':
        return 'text-red-400 border-red-500/20 bg-red-500/10'
      default:
        return 'text-slate-300 border-white/10 bg-white/5'
    }
  }

  const getChangePath = (
    change: { oldPath: string | null; newPath: string | null },
  ) => change.newPath || change.oldPath || 'Unknown file'

  const getSharedTestCount = (testFile: GitImpactFile) => {
    return (
      impact?.testCoverageImpacts.filter((entry) =>
        entry.affectedTestFiles.some(
          (test) => test.filePath === testFile.filePath,
        ),
      ).length ?? 0
    )
  }

  const metrics = comparison
    ? [
        { label: 'Changed Files', value: comparison.totalChangedFiles },
        { label: 'Added', value: comparison.totalAddedFiles },
        { label: 'Modified', value: comparison.totalModifiedFiles },
        { label: 'Deleted', value: comparison.totalDeletedFiles },
        { label: 'Renamed', value: comparison.totalRenamedFiles },
        { label: 'Lines Added', value: comparison.totalAdditions },
        { label: 'Lines Deleted', value: comparison.totalDeletions },
      ]
    : []

  return (
    <section className="mt-5 space-y-4 rounded-xl border border-violet-400/20 bg-[#101827] p-5">
      {/* Header */}
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <div className="flex items-center gap-2">
            <GitCompareArrows size={18} className="text-violet-400" />
            <h3 className="text-sm font-semibold text-white">
              Git Intelligence
            </h3>
          </div>

          <p className="mt-1 text-xs text-slate-500">
            Compare commits and evaluate the impact and risk of code changes.
          </p>

          <p className="mt-2 text-xs text-slate-400">{repositoryName}</p>
        </div>

        <button
          onClick={() => void handleFetch()}
          disabled={loading !== ''}
          className="flex items-center gap-2 rounded-lg border border-violet-400/20 px-3 py-2 text-xs text-violet-300 transition hover:bg-violet-400/10 disabled:opacity-50"
        >
          <RefreshCw
            size={14}
            className={loading === 'fetch' ? 'animate-spin' : ''}
          />
          {loading === 'fetch' ? 'Fetching...' : 'Fetch Git History'}
        </button>
      </div>

      {/* Error */}
      {error && (
        <div className="flex items-start gap-2 rounded-lg border border-red-500/20 bg-red-500/[0.05] p-3 text-xs text-red-400">
          <AlertCircle size={15} className="mt-0.5 shrink-0" />
          {error}
        </div>
      )}

      {/* Success */}
      {success && (
        <div className="flex items-start gap-2 rounded-lg border border-emerald-500/20 bg-emerald-500/[0.05] p-3 text-xs text-emerald-400">
          <CheckCircle2 size={15} className="mt-0.5 shrink-0" />
          {success}
        </div>
      )}

      {/* Fetch result */}
      {fetchResult && (
        <div className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-4">
          <p className="text-xs font-semibold text-slate-300">
            Latest fetched remote commit
          </p>

          <p className="mt-2 break-all font-mono text-xs text-violet-300">
            {fetchResult.latestFetchedCommit}
          </p>

          <p className="mt-2 text-[11px] text-slate-500">
            Remote: {fetchResult.remote} · Branch: {fetchResult.branch} · Fetch
            depth: {fetchResult.requestedDepth}
          </p>
        </div>
      )}

      {/* Commit inputs */}
      <div className="grid gap-3 md:grid-cols-2">
        <div>
          <label className="mb-2 block text-xs text-slate-400">
            Base Commit
          </label>

          <input
            value={baseCommit}
            onChange={(event) => setBaseCommit(event.target.value)}
            placeholder="Enter base commit hash or reference"
            className="w-full rounded-lg border border-white/10 bg-[#090f1b] px-3 py-2.5 font-mono text-xs text-white outline-none focus:border-violet-400"
          />
        </div>

        <div>
          <label className="mb-2 block text-xs text-slate-400">
            Head Commit
          </label>

          <input
            value={headCommit}
            onChange={(event) => setHeadCommit(event.target.value)}
            placeholder="Fetch history or enter head commit"
            className="w-full rounded-lg border border-white/10 bg-[#090f1b] px-3 py-2.5 font-mono text-xs text-white outline-none focus:border-violet-400"
          />
        </div>
      </div>

      {/* Actions */}
      <div className="flex flex-wrap gap-2">
        <button
          onClick={() => void handleCompare()}
          disabled={loading !== ''}
          className="flex items-center gap-2 rounded-lg bg-violet-400 px-4 py-2.5 text-xs font-semibold text-slate-950 transition hover:bg-violet-300 disabled:opacity-50"
        >
          <GitCompareArrows size={14} />
          {loading === 'compare' ? 'Comparing...' : 'Compare Commits'}
        </button>

        <button
          onClick={() => void handleImpact()}
          disabled={loading !== ''}
          className="flex items-center gap-2 rounded-lg border border-violet-400/30 px-4 py-2.5 text-xs font-semibold text-violet-300 transition hover:bg-violet-400/10 disabled:opacity-50"
        >
          <ShieldAlert size={14} />
          {loading === 'impact' ? 'Analyzing...' : 'Analyze Change Impact'}
        </button>
      </div>

      {/* Comparison */}
      {comparison && (
        <div className="space-y-4 border-t border-white/[0.07] pt-5">
          <div>
            <h4 className="text-sm font-semibold text-white">
              Commit Comparison
            </h4>

            <p className="mt-1 break-all text-[10px] text-slate-500">
              {comparison.baseCommit} → {comparison.headCommit}
            </p>
          </div>

          <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-4">
            {metrics.map((metric) => (
              <div
                key={metric.label}
                className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-3"
              >
                <p className="text-[11px] text-slate-500">{metric.label}</p>

                <p className="mt-2 text-lg font-bold text-white">
                  {metric.value.toLocaleString()}
                </p>
              </div>
            ))}
          </div>

          {/* Changed files */}
          <div>
            <h4 className="mb-3 text-xs font-semibold text-slate-300">
              Changed Files ({comparison.changes.length})
            </h4>

            <div className="max-h-[350px] overflow-auto rounded-lg border border-white/[0.07]">
              {comparison.changes.length === 0 ? (
                <p className="p-5 text-center text-xs text-slate-500">
                  No changed files found.
                </p>
              ) : (
                <table className="w-full min-w-[500px] text-left text-xs">
                  <thead className="sticky top-0 bg-[#090f1b] text-slate-500">
                    <tr>
                      <th className="px-3 py-3">File</th>
                      <th className="px-3 py-3">Change</th>
                      <th className="px-3 py-3">+</th>
                      <th className="px-3 py-3">-</th>
                    </tr>
                  </thead>

                  <tbody className="divide-y divide-white/[0.06]">
                    {comparison.changes.map((change, index) => {
                      const selected = selectedChange === change

                      return (
                        <tr
                          key={`${getChangePath(change)}-${index}`}
                          onClick={() => void handleFileSelect(change)}
                          className={`cursor-pointer transition ${
                            selected
                              ? 'bg-violet-500/10'
                              : 'text-slate-300 hover:bg-white/[0.04]'
                          }`}
                        >
                          <td className="max-w-[350px] break-all px-3 py-3 font-mono text-[11px]">
                            <span className="flex items-center gap-2">
                              <FileCode2
                                size={13}
                                className="shrink-0 text-violet-400"
                              />
                              {getChangePath(change)}
                            </span>
                          </td>

                          <td className="px-3 py-3">{change.changeType}</td>

                          <td className="px-3 py-3 text-emerald-400">
                            +{change.additions}
                          </td>

                          <td className="px-3 py-3 text-red-400">
                            -{change.deletions}
                          </td>
                        </tr>
                      )
                    })}
                  </tbody>
                </table>
              )}
            </div>

            <p className="mt-2 text-[10px] text-slate-500">
              Select a changed file to inspect its code diff.
            </p>
          </div>

          {/* Diff viewer */}
          {selectedChange && (
            <div className="space-y-3 border-t border-white/[0.07] pt-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <h4 className="text-sm font-semibold text-white">
                  File Diff Viewer
                </h4>

                <button
                  onClick={() => {
                    diffRequestId.current++
                    setDiffLoading(false)
                    setSelectedChange(null)
                    setFileDiff(null)
                    setDiffError('')
                  }}
                  className="text-xs text-slate-400 hover:text-white"
                >
                  Close viewer
                </button>
              </div>

              {diffLoading && (
                <div className="flex items-center justify-center gap-2 rounded-lg border border-white/[0.07] bg-[#090f1b] p-8 text-xs text-violet-300">
                  <LoaderCircle size={16} className="animate-spin" />
                  Loading file diff...
                </div>
              )}

              {diffError && (
                <div className="flex items-start gap-2 rounded-lg border border-red-500/20 bg-red-500/[0.05] p-3 text-xs text-red-400">
                  <AlertCircle size={15} className="shrink-0" />
                  {diffError}
                </div>
              )}

              {fileDiff && !diffLoading && (
                <GitDiffViewer diff={fileDiff} />
              )}
            </div>
          )}
        </div>
      )}

      {/* Impact loading */}
      {loading === 'impact' && (
        <div className="flex items-center justify-center gap-2 rounded-lg border border-white/[0.07] bg-[#090f1b] p-6 text-xs text-violet-300">
          <LoaderCircle size={16} className="animate-spin" />
          Analyzing code changes and test dependencies...
        </div>
      )}

      {/* Git change impact */}
      {impact && (
        <div className="space-y-5 border-t border-white/[0.07] pt-5">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div>
              <h4 className="text-sm font-semibold text-white">
                Git Change Impact Analysis
              </h4>

              <p className="mt-1 text-xs text-slate-500">
                Impact assessment for the selected commit range.
              </p>
            </div>

            <span
              className={`rounded-full border px-3 py-1.5 text-xs font-semibold ${riskColor(impact.riskLevel)}`}
            >
              {impact.riskLevel} RISK
            </span>
          </div>

          {/* Impact metrics */}
          <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-4">
            {[
              { label: 'Risk Score', value: `${impact.riskScore}/100` },
              { label: 'Changed Files', value: impact.totalChangedFiles },
              { label: 'Analyzed Changes', value: impact.totalAnalyzedChangedFiles },
              { label: 'Unanalyzed Changes', value: impact.totalUnanalyzedChangedFiles },
              { label: 'Ignored Files', value: impact.totalIgnoredChangedFiles },
              { label: 'Affected Files', value: impact.totalAffectedFiles },
              { label: 'Affected Tests', value: impact.totalAffectedTestFiles },
              { label: 'Direct Dependencies', value: impact.totalDirectDependencies },
              { label: 'Transitive Dependencies', value: impact.totalTransitiveDependencies },
              { label: 'Maximum Impact Depth', value: impact.maximumImpactDepth },
            ].map((metric) => (
              <div
                key={metric.label}
                className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-3"
              >
                <p className="text-[11px] text-slate-500">{metric.label}</p>

                <p className="mt-2 text-lg font-bold text-white">
                  {metric.value}
                </p>
              </div>
            ))}
          </div>

          {/* Affected source files */}
          <div>
            <h4 className="mb-3 flex items-center gap-2 text-xs font-semibold text-slate-300">
              <Activity size={14} className="text-violet-400" />
              Affected Source Files ({impact.affectedFiles.length})
            </h4>

            <div className="max-h-[300px] overflow-auto rounded-lg border border-white/[0.07]">
              {impact.affectedFiles.length === 0 ? (
                <p className="p-5 text-center text-xs text-slate-500">
                  No dependent source files were identified.
                </p>
              ) : (
                <table className="w-full min-w-[500px] text-left text-xs">
                  <thead className="sticky top-0 bg-[#090f1b] text-slate-500">
                    <tr>
                      <th className="px-3 py-3">File</th>
                      <th className="px-3 py-3">Language</th>
                      <th className="px-3 py-3">Impact</th>
                      <th className="px-3 py-3">Depth</th>
                    </tr>
                  </thead>

                  <tbody className="divide-y divide-white/[0.06]">
                    {impact.affectedFiles.map((file) => (
                      <tr
                        key={file.filePath}
                        className="text-slate-300 hover:bg-white/[0.03]"
                      >
                        <td className="max-w-[300px] break-all px-3 py-3 font-mono text-[11px]">
                          {file.filePath}
                        </td>

                        <td className="px-3 py-3">{file.language}</td>
                        <td className="px-3 py-3">{file.impactType}</td>
                        <td className="px-3 py-3">{file.impactDepth}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          </div>

          {/* Affected test files */}
          <div>
            <h4 className="mb-3 text-xs font-semibold text-slate-300">
              Affected Test Files ({impact.affectedTestFiles.length})
            </h4>

            {impact.affectedTestFiles.length === 0 ? (
              <p className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-4 text-xs text-slate-500">
                No dependent test files were identified by the current impact analysis.
              </p>
            ) : (
              <div className="space-y-2">
                {impact.affectedTestFiles.map((file) => (
                  <div
                    key={file.filePath}
                    className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-3"
                  >
                    <p className="break-all font-mono text-xs text-slate-300">
                      {file.filePath}
                    </p>

                    <p className="mt-1 text-[10px] text-slate-500">
                      {file.language} · {file.impactType} · Depth {file.impactDepth}
                    </p>
                  </div>
                ))}
              </div>
            )}
          </div>

          {/* Test Impact Analysis */}
          <div className="space-y-4 border-t border-white/[0.07] pt-5">
            <div>
              <h4 className="flex items-center gap-2 text-sm font-semibold text-white">
                <FlaskConical size={16} className="text-violet-400" />
                Test Impact Analysis
              </h4>

              <p className="mt-1 text-xs text-slate-500">
                Dependency-based mapping of changed production files to their affected tests.
              </p>
            </div>

            {/* Test impact summary */}
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
              <div className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-4">
                <div className="flex items-center justify-between">
                  <p className="text-[11px] text-slate-500">
                    Changed Production Files
                  </p>
                  <FileCode2 size={15} className="text-violet-400" />
                </div>

                <p className="mt-2 text-2xl font-bold text-white">
                  {impact.totalChangedProductionFiles.toLocaleString()}
                </p>
              </div>

              <div className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-4">
                <div className="flex items-center justify-between">
                  <p className="text-[11px] text-slate-500">
                    Files With Identified Tests
                  </p>
                  <TestTube2 size={15} className="text-emerald-400" />
                </div>

                <p className="mt-2 text-2xl font-bold text-emerald-400">
                  {impact.totalProductionFilesWithTests.toLocaleString()}
                </p>
              </div>

              <div className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-4">
                <div className="flex items-center justify-between">
                  <p className="text-[11px] text-slate-500">
                    Files Without Identified Tests
                  </p>
                  <FileWarning size={15} className="text-amber-400" />
                </div>

                <p className="mt-2 text-2xl font-bold text-amber-400">
                  {impact.totalProductionFilesWithoutTests.toLocaleString()}
                </p>
              </div>
            </div>

            {/* Production file to test mapping */}
            {impact.testCoverageImpacts.length === 0 ? (
              <div className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-5 text-center">
                <FileWarning
                  size={22}
                  className="mx-auto mb-2 text-slate-500"
                />

                <p className="text-xs text-slate-400">
                  No production-file test associations were identified for this commit range.
                </p>
              </div>
            ) : (
              <div className="space-y-3">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <h5 className="text-xs font-semibold text-slate-300">
                    Production File Test Mapping
                  </h5>

                  <span className="text-[10px] text-slate-500">
                    {impact.testCoverageImpacts.length} files analyzed
                  </span>
                </div>

                {impact.testCoverageImpacts.map((item) => (
                  <div
                    key={item.productionFilePath}
                    className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-4"
                  >
                    {/* Production file */}
                    <div className="flex flex-wrap items-start justify-between gap-3">
                      <div className="min-w-0 flex-1">
                        <div className="flex items-center gap-2">
                          <FileCode2
                            size={14}
                            className="shrink-0 text-violet-400"
                          />

                          <p className="break-all font-mono text-xs font-semibold text-slate-200">
                            {item.productionFilePath}
                          </p>
                        </div>

                        <p className="mt-1 text-[10px] text-slate-500">
                          {item.language} · Production file
                        </p>
                      </div>

                      <span
                        className={`shrink-0 rounded-full border px-2.5 py-1 text-[10px] font-semibold ${
                          item.hasAffectedTests &&
                          item.affectedTestFiles.length > 0
                            ? 'border-emerald-500/20 bg-emerald-500/10 text-emerald-400'
                            : 'border-amber-500/20 bg-amber-500/10 text-amber-400'
                        }`}
                      >
                        {item.hasAffectedTests &&
                        item.affectedTestFiles.length > 0
                          ? 'Tests identified'
                          : 'No tests identified'}
                      </span>
                    </div>

                    {/* Associated tests */}
                    {item.affectedTestFiles.length === 0 ? (
                      <div className="mt-3 rounded-md border border-amber-500/10 bg-amber-500/[0.04] p-3">
                        <p className="text-[11px] text-amber-300">
                          No affected test files were identified for this production file.
                        </p>
                      </div>
                    ) : (
                      <div className="mt-3 space-y-2">
                        <p className="text-[10px] font-semibold uppercase tracking-wide text-slate-500">
                          Associated Test Files ({item.affectedTestFiles.length})
                        </p>

                        {item.affectedTestFiles.map((testFile) => {
                          const sharedCount = getSharedTestCount(testFile)

                          return (
                            <div
                              key={testFile.filePath}
                              className="rounded-md border border-white/[0.06] bg-white/[0.02] p-3"
                            >
                              <div className="flex flex-wrap items-center justify-between gap-2">
                                <div className="flex min-w-0 items-center gap-2">
                                  <TestTube2
                                    size={13}
                                    className="shrink-0 text-emerald-400"
                                  />

                                  <p className="break-all font-mono text-[11px] text-violet-300">
                                    {testFile.filePath}
                                  </p>
                                </div>

                                {sharedCount > 1 && (
                                  <span className="rounded-full border border-violet-400/20 bg-violet-400/10 px-2 py-1 text-[9px] text-violet-300">
                                    Shared test · {sharedCount} production files
                                  </span>
                                )}
                              </div>

                              <p className="mt-1 text-[10px] text-slate-500">
                                {testFile.language} · {testFile.impactType} ·
                                Impact depth {testFile.impactDepth}
                              </p>
                            </div>
                          )
                        })}
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}

            <p className="rounded-lg border border-violet-400/10 bg-violet-400/[0.03] p-3 text-[10px] leading-relaxed text-slate-400">
              <strong className="text-violet-300">Important:</strong> These
              results represent dependency-based test impact analysis. They
              identify test files associated with changed production files.
              They do not represent executed test results or actual code
              coverage percentages.
            </p>
          </div>

          {/* Recommended actions */}
          <div>
            <h4 className="mb-3 text-xs font-semibold text-slate-300">
              Recommended Actions
            </h4>

            {impact.recommendedActions.length === 0 ? (
              <p className="text-xs text-slate-500">
                No additional recommendations.
              </p>
            ) : (
              <ul className="space-y-2">
                {impact.recommendedActions.map((action, index) => (
                  <li
                    key={`${index}-${action}`}
                    className="flex items-start gap-2 rounded-lg border border-white/[0.07] bg-[#090f1b] p-3 text-xs text-slate-300"
                  >
                    <CheckCircle2
                      size={14}
                      className="mt-0.5 shrink-0 text-violet-400"
                    />
                    {action}
                  </li>
                ))}
              </ul>
            )}
          </div>
        </div>
      )}
    </section>
  )
}
