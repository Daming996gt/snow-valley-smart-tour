/**
 * CSV 导出工具。
 *
 * - 统一加 UTF-8 BOM，避免 Excel 打开中文乱码；
 * - 用户文本以 = + - @、制表符或回车开头时前置单引号，防止被解释为表格公式；
 * - 含逗号、引号或换行的单元格按 RFC 4180 加引号转义。
 */

const FORMULA_PREFIX = /^[=+\-@\t\r]/

export function sanitizeCsvCell(value) {
  if (value === null || value === undefined) return ''
  const text = String(value)
  return FORMULA_PREFIX.test(text) ? `'${text}` : text
}

export function escapeCsvCell(value) {
  const text = sanitizeCsvCell(value)
  if (/[",\r\n]/.test(text)) {
    return `"${text.replace(/"/g, '""')}"`
  }
  return text
}

export function buildCsvText(rows) {
  return rows.map((row) => row.map(escapeCsvCell).join(',')).join('\r\n')
}

export function downloadCsv(filename, rows) {
  const content = `\uFEFF${buildCsvText(rows)}\r\n`
  const blob = new Blob([content], { type: 'text/csv;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}
