
import { useMemo, useState } from 'react'
import {
  Braces,
  Code2,
  FileCode2,
  Layers3,
  Search,
  ShieldAlert,
} from 'lucide-react'

import type {
  JavaAST,
  ParsedSourceFile,
} from '../types/repository'

interface SourceStructureSectionProps {
  files: ParsedSourceFile[]
}

type StructureTab = 'declarations' | 'methods' | 'fields' | 'inheritance'

export default function SourceStructureSection({
  files,
}: SourceStructureSectionProps) {
  const safeFiles = Array.isArray(files) ? files : []

  const javaFiles = useMemo(
    () =>
      safeFiles.filter(
        (file) =>
          file?.grammar === 'java' &&
          file.ast &&
          typeof file.ast === 'object',
      ),
    [safeFiles],
  )

  const [selectedFilePath, setSelectedFilePath] = useState(
    javaFiles[0]?.file_path ?? '',
  )
  const [activeTab, setActiveTab] =
    useState<StructureTab>('declarations')
  const [search, setSearch] = useState('')

  const selectedFile =
    javaFiles.find((file) => file.file_path === selectedFilePath) ??
    javaFiles[0]

  const ast: JavaAST | null = selectedFile?.ast ?? null

  // Safely extract AST sections.
  const declarations = Array.isArray(ast?.declarations?.declarations)
    ? ast.declarations.declarations
    : []

  const methods = Array.isArray(ast?.methods?.methods)
    ? ast.methods.methods
    : []

  const fields = Array.isArray(ast?.fields?.fields)
    ? ast.fields.fields
    : []

  const inheritance = Array.isArray(ast?.inheritance?.types)
    ? ast.inheritance.types
    : []

  const filteredDeclarations = useMemo(() => {
    const query = search.trim().toLowerCase()

    return declarations.filter((item) =>
      `${item.name ?? ''} ${item.type ?? ''} ${item.parent_name ?? ''}`
        .toLowerCase()
        .includes(query),
    )
  }, [declarations, search])

  const filteredMethods = useMemo(() => {
    const query = search.trim().toLowerCase()

    return methods.filter((item) =>
      `${item.name ?? ''} ${item.return_type ?? ''} ${item.parent_name ?? ''} ${item.access_modifier ?? ''}`
        .toLowerCase()
        .includes(query),
    )
  }, [methods, search])

  const filteredFields = useMemo(() => {
    const query = search.trim().toLowerCase()

    return fields.filter((item) =>
      `${item.name ?? ''} ${item.data_type ?? ''} ${item.parent_name ?? ''} ${item.access_modifier ?? ''}`
        .toLowerCase()
        .includes(query),
    )
  }, [fields, search])

  const filteredInheritance = useMemo(() => {
    const query = search.trim().toLowerCase()

    return inheritance.filter((item) =>
      `${item.name ?? ''} ${item.type ?? ''} ${item.superclass ?? ''} ${(item.implemented_interfaces ?? []).join(' ')} ${(item.extended_interfaces ?? []).join(' ')}`
        .toLowerCase()
        .includes(query),
    )
  }, [inheritance, search])

  const tabs: {
    id: StructureTab
    label: string
    count: number
  }[] = [
    {
      id: 'declarations',
      label: 'Declarations',
      count: ast?.declarations?.total_declarations ?? declarations.length,
    },
    {
      id: 'methods',
      label: 'Methods',
      count:
        (ast?.methods?.total_methods ?? methods.length) +
        (ast?.methods?.total_constructors ?? 0),
    },
    {
      id: 'fields',
      label: 'Fields',
      count: ast?.fields?.total_fields ?? fields.length,
    },
    {
      id: 'inheritance',
      label: 'Inheritance',
      count: ast?.inheritance?.total_types ?? inheritance.length,
    },
  ]

  const metrics = [
    {
      label: 'Java Files',
      value: javaFiles.length,
      icon: FileCode2,
    },
    {
      label: 'Declarations',
      value: ast?.declarations?.total_declarations ?? declarations.length,
      icon: Layers3,
    },
    {
      label: 'Methods',
      value: ast?.methods?.total_methods ?? methods.length,
      icon: Code2,
    },
    {
      label: 'Fields',
      value: ast?.fields?.total_fields ?? fields.length,
      icon: Braces,
    },
  ]

  const activeCount =
    activeTab === 'declarations'
      ? filteredDeclarations.length
      : activeTab === 'methods'
        ? filteredMethods.length
        : activeTab === 'fields'
          ? filteredFields.length
          : filteredInheritance.length

  return (
    <section className="mt-6 overflow-hidden rounded-xl border border-cyan-400/20 bg-[#101827]">
      <div className="border-b border-white/[0.07] p-5">
        <div className="flex flex-wrap items-start justify-between gap-3">
          <div>
            <div className="flex items-center gap-2">
              <Braces size={18} className="text-cyan-400" />
              <h3 className="text-sm font-semibold text-white">
                Source Structure Intelligence
              </h3>
            </div>

            <p className="mt-2 text-xs text-slate-500">
              Explore Java declarations, methods, fields and inheritance
              extracted from the repository AST.
            </p>
          </div>

          <span className="rounded-full border border-emerald-500/20 bg-emerald-500/10 px-3 py-1 text-xs text-emerald-400">
            AST Analysis
          </span>
        </div>

        <div className="mt-5 grid grid-cols-2 gap-3 sm:grid-cols-4">
          {metrics.map((metric) => {
            const Icon = metric.icon

            return (
              <div
                key={metric.label}
                className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-3"
              >
                <div className="flex items-center gap-2 text-slate-500">
                  <Icon size={14} />
                  <span className="text-[11px]">{metric.label}</span>
                </div>

                <p className="mt-2 text-xl font-bold text-white">
                  {metric.value.toLocaleString()}
                </p>
              </div>
            )
          })}
        </div>
      </div>

      {javaFiles.length === 0 ? (
        <div className="p-8 text-center">
          <Braces className="mx-auto text-slate-500" size={30} />
          <h4 className="mt-3 text-sm font-semibold text-white">
            No Java AST data available
          </h4>
          <p className="mt-2 text-xs text-slate-500">
            Run repository analysis to extract Java source structure.
          </p>
        </div>
      ) : (
        <div className="p-5">
          <div className="mb-4">
            <label className="mb-2 block text-xs text-slate-400">
              Select Java source file
            </label>

            <select
              value={selectedFile?.file_path ?? ''}
              onChange={(event) => {
                setSelectedFilePath(event.target.value)
                setSearch('')
              }}
              className="w-full rounded-lg border border-white/10 bg-[#090f1b] px-3 py-2.5 text-sm text-white outline-none focus:border-cyan-400"
            >
              {javaFiles.map((file) => (
                <option key={file.file_path} value={file.file_path}>
                  {file.file_path}
                </option>
              ))}
            </select>
          </div>

          {selectedFile && (
            <div className="mb-4 flex flex-wrap items-center gap-3 text-xs">
              <span className="text-slate-400">
                {selectedFile.file_name}
              </span>

              <span className="rounded-md border border-white/10 px-2 py-1 text-slate-400">
                {(selectedFile.file_size_bytes ?? 0).toLocaleString()} bytes
              </span>

              {selectedFile.has_syntax_errors && (
                <span className="flex items-center gap-1 rounded-md border border-amber-500/20 bg-amber-500/10 px-2 py-1 text-amber-400">
                  <ShieldAlert size={12} />
                  Syntax errors detected
                </span>
              )}
            </div>
          )}

          <div className="mb-4 flex flex-wrap gap-2">
            {tabs.map((tab) => (
              <button
                key={tab.id}
                onClick={() => {
                  setActiveTab(tab.id)
                  setSearch('')
                }}
                className={`rounded-lg px-3 py-2 text-xs transition ${
                  activeTab === tab.id
                    ? 'bg-cyan-400 font-semibold text-slate-950'
                    : 'border border-white/10 text-slate-400 hover:bg-white/5'
                }`}
              >
                {tab.label} ({tab.count})
              </button>
            ))}
          </div>

          <div className="relative mb-4">
            <Search
              size={14}
              className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-500"
            />
            <input
              value={search}
              onChange={(event) => setSearch(event.target.value)}
              placeholder={`Search ${activeTab}...`}
              className="w-full rounded-lg border border-white/10 bg-[#090f1b] py-2.5 pl-9 pr-3 text-sm text-white outline-none focus:border-cyan-400"
            />
          </div>

          <div className="space-y-2">
            {activeTab === 'declarations' &&
              filteredDeclarations.map((item, index) => (
                <div
                  key={`${item.name}-${item.start_line}-${index}`}
                  className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-3"
                >
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="text-sm font-medium text-cyan-300">
                      {item.name}
                    </span>
                    <span className="rounded-md bg-cyan-400/10 px-2 py-1 text-[10px] text-cyan-300">
                      {item.type}
                    </span>
                  </div>
                  <p className="mt-2 text-[11px] text-slate-500">
                    Lines {item.start_line}–{item.end_line}
                    {item.parent_name ? ` · Parent: ${item.parent_name}` : ''}
                  </p>
                </div>
              ))}

            {activeTab === 'methods' &&
              filteredMethods.map((item, index) => (
                <div
                  key={`${item.name}-${item.start_line}-${index}`}
                  className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-3"
                >
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="text-sm font-medium text-cyan-300">
                      {item.name}
                    </span>
                    <span className="rounded-md bg-violet-400/10 px-2 py-1 text-[10px] text-violet-300">
                      {item.type}
                    </span>
                  </div>

                  <p className="mt-2 break-all font-mono text-xs text-slate-300">
                    {item.return_type ?? 'Constructor'} {item.name}(
                    {(item.parameters ?? [])
                      .map((parameter) =>
                        `${parameter.type} ${parameter.name}`,
                      )
                      .join(', ')}
                    )
                  </p>

                  <div className="mt-2 flex flex-wrap gap-2 text-[10px] text-slate-500">
                    <span>{item.access_modifier}</span>
                    {(item.modifiers ?? []).map((modifier) => (
                      <span key={modifier}>{modifier}</span>
                    ))}
                    <span>Lines {item.start_line}–{item.end_line}</span>
                  </div>
                </div>
              ))}

            {activeTab === 'fields' &&
              filteredFields.map((item, index) => (
                <div
                  key={`${item.name}-${item.start_line}-${index}`}
                  className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-3"
                >
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <span className="text-sm font-medium text-cyan-300">
                      {item.name}
                    </span>
                    <span className="font-mono text-xs text-slate-300">
                      {item.data_type}
                    </span>
                  </div>
                  <p className="mt-2 text-[11px] text-slate-500">
                    {item.access_modifier}
                    {item.is_static ? ' · static' : ''}
                    {item.is_final ? ' · final' : ''}
                    {` · Lines ${item.start_line}–${item.end_line}`}
                  </p>
                </div>
              ))}

            {activeTab === 'inheritance' &&
              filteredInheritance.map((item, index) => (
                <div
                  key={`${item.name}-${index}`}
                  className="rounded-lg border border-white/[0.07] bg-[#090f1b] p-3"
                >
                  <p className="text-sm font-medium text-cyan-300">
                    {item.type}: {item.name}
                  </p>

                  <div className="mt-2 space-y-1 text-xs text-slate-400">
                    <p>
                      Extends:{' '}
                      <span className="text-slate-200">
                        {item.superclass ?? 'None'}
                      </span>
                    </p>
                    <p>
                      Implements:{' '}
                      <span className="text-slate-200">
                        {(item.implemented_interfaces ?? []).join(', ') || 'None'}
                      </span>
                    </p>
                    <p>
                      Extended interfaces:{' '}
                      <span className="text-slate-200">
                        {(item.extended_interfaces ?? []).join(', ') || 'None'}
                      </span>
                    </p>
                  </div>
                </div>
              ))}

            {activeCount === 0 && (
              <div className="rounded-lg border border-dashed border-white/10 p-8 text-center text-xs text-slate-500">
                No matching {activeTab} found in this file.
              </div>
            )}
          </div>
        </div>
      )}
    </section>
  )
}
