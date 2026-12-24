/**
 * 通用工具方法
 */

export const pad = (n) => String(n).padStart(2, '0')

/** 格式化日期：formatDate(new Date(), 'YYYY-MM-DD') */
export function formatDate(date, fmt = 'YYYY-MM-DD') {
  if (!date) return ''
  const d = date instanceof Date ? date : new Date(String(date).replace(/-/g, '/'))
  if (Number.isNaN(d.getTime())) return String(date)
  return fmt
    .replace('YYYY', d.getFullYear())
    .replace('MM', pad(d.getMonth() + 1))
    .replace('DD', pad(d.getDate()))
    .replace('HH', pad(d.getHours()))
    .replace('mm', pad(d.getMinutes()))
    .replace('ss', pad(d.getSeconds()))
}

/** 最近 n 天的日期区间 [startDate, endDate] */
export function lastDaysRange(days = 7) {
  const end = new Date()
  const start = new Date()
  start.setDate(start.getDate() - (days - 1))
  return [formatDate(start), formatDate(end)]
}

/** 导出 CSV（前端 Blob 下载） */
export function exportCsv(filename, columns, rows) {
  const header = columns.map((c) => `"${c.label}"`).join(',')
  const body = rows
    .map((row) =>
      columns
        .map((c) => {
          const value = typeof c.value === 'function' ? c.value(row) : row[c.prop]
          const text = value === undefined || value === null ? '' : String(value)
          return `"${text.replace(/"/g, '""')}"`
        })
        .join(',')
    )
    .join('\r\n')
  const csv = `\uFEFF${header}\r\n${body}`
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = filename.endsWith('.csv') ? filename : `${filename}.csv`
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}

/** 考勤状态文案与标签色 */
export const ATTENDANCE_STATUS_MAP = {
  NORMAL: { text: '正常', type: 'success' },
  LATE: { text: '迟到', type: 'warning' },
  EARLY: { text: '早退', type: 'info' },
  ABSENT: { text: '缺勤', type: 'danger' },
  LEAVE: { text: '请假', type: 'primary' }
}

export const CHECK_TYPE_MAP = {
  IN: '签到',
  OUT: '签退'
}

export const LEAVE_STATUS_MAP = {
  PENDING: { text: '待审批', type: 'warning' },
  APPROVED: { text: '已通过', type: 'success' },
  REJECTED: { text: '已拒绝', type: 'danger' }
}

export const WARNING_LEVEL_MAP = {
  HIGH: { text: '高', type: 'danger' },
  MEDIUM: { text: '中', type: 'warning' },
  LOW: { text: '低', type: 'info' }
}

export const WARNING_STATUS_MAP = {
  PENDING: { text: '待处理', type: 'warning' },
  HANDLED: { text: '已处理', type: 'success' }
}