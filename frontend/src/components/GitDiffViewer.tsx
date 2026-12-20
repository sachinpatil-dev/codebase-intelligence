import { useMemo } from 'react'
import {
  FileCode2,
  FileWarning,
  Minus,
  Plus,
} from 'lucide-react'


import Prism from 'prismjs'

import 'prismjs/components/prism-clike'
import 'prismjs/components/prism-c'
import 'prismjs/components/prism-javascript'

import 'prismjs/components/prism-java'
import 'prismjs/components/prism-python'
import 'prismjs/components/prism-typescript'
import 'prismjs/components/prism-cpp'
import 'prismjs/components/prism-json'
import 'prismjs/components/prism-markup'
import 'prismjs/components/prism-css'
import 'prismjs/components/prism-sql'
import 'prismjs/components/prism-bash'

import 'prismjs/themes/prism-tomorrow.css'

import type { GitFileDiffResponse } from '../types/git'

interface GitDiffViewerProps {
  diff: GitFileDiffResponse
}

interface DiffLine {
  type: 'addition' | 'deletion' | 'context' | 'header' | 'meta'
  content: string
  oldNumber: number | null
  newNumber: number | null
}

function parsePatch(patch: string): DiffLine[] {
  const lines = patch.split('\n')
  const result: DiffLine[] = []

  let oldNumber = 0
  let newNumber = 0

  for (const line of lines) {
    if (line.startsWith('@@')) {
      const match = line.match(
        /@@ -(\d+)(?:,\d+)? \+(\d+)(?:,\d+)? @@/,
      )

      if (match) {
        oldNumber = Number(match[1])
        newNumber = Number(match[2])
      }

      result.push({
        type: 'header',
        content: line,
        oldNumber: null,
        newNumber: null,
      })
      continue
    }

    if (
      line.startsWith('diff --git') ||
      line.startsWith('index ') ||
      line.startsWith('--- ') ||
      line.startsWith('+++ ') ||
      line.startsWith('new file mode') ||
      line.startsWith('deleted file mode') ||
      line.startsWith('similarity index') ||
      line.startsWith('rename from') ||
      line.startsWith('rename to')
    ) {
      result.push({
        type: 'meta',
        content: line,
        oldNumber: null,
        newNumber: null,
      })
      continue
    }

    if (line.startsWith('+')) {
      result.push({
        type: 'addition',
        content: line.slice(1),
        oldNumber: null,
        newNumber: newNumber++,
      })
    } else if (line.startsWith('-')) {
      result.push({
        type: 'deletion',
        content: line.slice(1),
        oldNumber: oldNumber++,
        newNumber: null,
      })
    } else if (line.startsWith(' ') || line === '') {
      result.push({
        type: 'context',
        content: line.startsWith(' ') ? line.slice(1) : '',
        oldNumber: oldNumber++,
        newNumber: newNumber++,
      })
    } else {
      result.push({
        type: 'meta',
        content: line,
        oldNumber: null,
        newNumber: null,
      })
    }
  }

  return result
}

function detectLanguage(filePath: string): string | null {
  const extension = filePath.split('.').pop()?.toLowerCase()

  const languageMap: Record<string, string> = {
    java: 'java',
    py: 'python',
    js: 'javascript',
    jsx: 'javascript',
    mjs: 'javascript',
    cjs: 'javascript',
    ts: 'typescript',
    tsx: 'typescript',
    cpp: 'cpp',
    cc: 'cpp',
    cxx: 'cpp',
    h: 'cpp',
    hpp: 'cpp',
    c: 'cpp',
    json: 'json',
    html: 'markup',
    htm: 'markup',
    xml: 'markup',
    svg: 'markup',
    css: 'css',
    sql: 'sql',
    sh: 'bash',
    bash: 'bash',
  }

  return extension ? languageMap[extension] ?? null : null
}

export default function GitDiffViewer({ diff }: GitDiffViewerProps) {
  const filePath = diff.newPath || diff.oldPath || 'Unknown file'

  const language = useMemo(
    () => detectLanguage(filePath),
    [filePath],
  )

  const parsedLines = useMemo(
    () => parsePatch(diff.patch || ''),
    [diff.patch],
  )

  const highlightedLines = useMemo(() => {
    if (!language) {
      return parsedLines.map(() => null)
    }

    const grammar = Prism.languages[language]

    if (!grammar) {
      return parsedLines.map(() => null)
    }

    return parsedLines.map((line) => {
      if (
        line.type === 'header' ||
        line.type === 'meta'
      ) {
        return null
      }

      return Prism.highlight(
        line.content || ' ',
        grammar,
        language,
      )
    })
  }, [parsedLines, language])

  if (diff.binary) {
    return (
      <div className="rounded-xl border border-amber-500/20 bg-amber-500/[0.05] p-6 text-center">
        <FileWarning className="mx-auto mb-2 text-amber-400" size={24} />
        <p className="text-sm font-semibold text-amber-300">
          Binary file cannot be displayed
        </p>
        <p className="mt-1 text-xs text-slate-500">
          This file does not contain displayable source text.
        </p>
      </div>
    )
  }

  if (!diff.contentAvailable) {
    return (
      <div className="rounded-xl border border-amber-500/20 bg-amber-500/[0.05] p-6 text-center">
        <FileWarning className="mx-auto mb-2 text-amber-400" size={24} />
        <p className="text-sm font-semibold text-amber-300">
          File content unavailable
        </p>
        <p className="mt-1 text-xs text-slate-500">
          {diff.message || 'The file may exceed the supported size limit.'}
        </p>
      </div>
    )
  }

  return (
    <div className="overflow-hidden rounded-xl border border-white/[0.08] bg-[#090f1b]">
      <div className="flex flex-wrap items-center justify-between gap-3 border-b border-white/[0.07] px-4 py-3">
        <div className="flex min-w-0 items-center gap-2">
          <FileCode2 size={15} className="shrink-0 text-violet-400" />
          <span className="truncate font-mono text-xs text-slate-200">
            {filePath}
          </span>

          <span className="rounded-md border border-violet-400/20 bg-violet-400/10 px-2 py-1 text-[10px] text-violet-300">
            {diff.changeType}
          </span>

          {language && (
            <span className="rounded-md border border-white/[0.08] px-2 py-1 text-[10px] text-slate-400">
              {language}
            </span>
          )}
        </div>

        <div className="flex items-center gap-3 text-[11px]">
          <span className="flex items-center gap-1 text-emerald-400">
            <Plus size={12} />
            Additions
          </span>
          <span className="flex items-center gap-1 text-red-400">
            <Minus size={12} />
            Deletions
          </span>
        </div>
      </div>

      <div className="max-h-[550px] overflow-auto">
        {parsedLines.length === 0 ? (
          <p className="p-5 text-center text-xs text-slate-500">
            No textual diff is available.
          </p>
        ) : (
          <table className="w-full border-collapse font-mono text-[11px]">
            <tbody>
              {parsedLines.map((line, index) => {
                const background =
                  line.type === 'addition'
                    ? 'bg-emerald-500/[0.10]'
                    : line.type === 'deletion'
                      ? 'bg-red-500/[0.10]'
                      : line.type === 'header'
                        ? 'bg-violet-500/[0.10]'
                        : ''

                const textColor =
                  line.type === 'addition'
                    ? 'text-emerald-300'
                    : line.type === 'deletion'
                      ? 'text-red-300'
                      : line.type === 'header'
                        ? 'text-violet-300'
                        : line.type === 'meta'
                          ? 'text-slate-500'
                          : 'text-slate-300'

                return (
                  <tr key={index} className={background}>
                    <td className="w-12 select-none border-r border-white/[0.05] px-2 py-0.5 text-right text-slate-600">
                      {line.oldNumber ?? ''}
                    </td>

                    <td className="w-12 select-none border-r border-white/[0.05] px-2 py-0.5 text-right text-slate-600">
                      {line.newNumber ?? ''}
                    </td>

                    <td className={`whitespace-pre px-3 py-0.5 ${textColor}`}>
                      <span className="mr-2 select-none opacity-70">
                        {line.type === 'addition'
                          ? '+'
                          : line.type === 'deletion'
                            ? '-'
                            : line.type === 'context'
                              ? ' '
                              : ''}
                      </span>

                      {highlightedLines[index] !== null &&
                      highlightedLines[index] !== undefined ? (
                        <span
                          dangerouslySetInnerHTML={{
                            __html: highlightedLines[index],
                          }}
                        />
                      ) : (
                        line.content || ' '
                      )}
                    </td>
                  </tr>
                )
              })}
            </tbody>
          </table>
        )}
      </div>

      <div className="flex flex-wrap gap-4 border-t border-white/[0.07] px-4 py-2 text-[10px] text-slate-500">
        <span>Base: {diff.baseCommit.slice(0, 10)}</span>
        <span>Head: {diff.headCommit.slice(0, 10)}</span>
      </div>
    </div>
  )
}