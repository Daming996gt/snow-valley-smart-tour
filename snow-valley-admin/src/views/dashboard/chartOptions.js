import { crowdLevelColor } from '@/constants/park'

/**
 * A02 驾驶舱图表配置。只做展示映射，不补造缺失值：
 * - 后端为 null 的指标保持 null，ECharts 不绘制为 0；
 * - 区域颜色统一使用游客端热力色；
 * - 单位、时间范围与场景说明由页面标题/副标题给出。
 */

const AXIS_COLOR = '#94a3b8'
const TEXT_COLOR = '#475569'
const GRID_LINE = '#eef2f7'

function barRankingOption(items, colorOf, valueUnit, labelUnit) {
  const data = [...items].reverse()
  return {
    grid: { left: 8, right: 56, top: 12, bottom: 8, containLabel: true },
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      valueFormatter: (value) => `${value} ${valueUnit}`
    },
    xAxis: {
      type: 'value',
      axisLabel: { color: AXIS_COLOR, fontSize: 11 },
      splitLine: { lineStyle: { color: GRID_LINE } },
      axisLine: { show: false },
      axisTick: { show: false }
    },
    yAxis: {
      type: 'category',
      data: data.map((item) => item.areaName || item.name || '—'),
      axisLabel: {
        color: TEXT_COLOR,
        fontSize: 11,
        width: 92,
        overflow: 'truncate'
      },
      axisLine: { show: false },
      axisTick: { show: false }
    },
    series: [
      {
        type: 'bar',
        barMaxWidth: 16,
        data: data.map((item) => ({
          value: item.visitorCount,
          itemStyle: {
            color: colorOf(item),
            borderRadius: [0, 4, 4, 0]
          }
        })),
        label: {
          show: true,
          position: 'right',
          color: TEXT_COLOR,
          fontSize: 11,
          formatter: `{c} ${labelUnit}`
        }
      }
    ]
  }
}

export function areaRankingOption(items) {
  return barRankingOption(
    items || [],
    (item) => crowdLevelColor(item.crowdLevel),
    '人',
    '人'
  )
}

export function waitRankingOption(items) {
  return barRankingOption(
    items || [],
    () => '#60a5fa',
    '分钟',
    '分'
  )
}

export function crowdTrendOption(points) {
  const list = points || []
  const buckets = list.map((item) => {
    const text = String(item.bucket || '')
    return text.length >= 16 ? text.slice(11, 16) : text
  })
  const visitors = list.map((item) => (
    item.avgVisitors === null || item.avgVisitors === undefined
      ? null
      : Number(item.avgVisitors)
  ))
  const indexes = list.map((item) => (
    item.avgCrowdIndex === null || item.avgCrowdIndex === undefined
      ? null
      : Number(item.avgCrowdIndex)
  ))

  return {
    color: ['#60a5fa', '#f59e0b'],
    grid: { left: 8, right: 8, top: 36, bottom: 8, containLabel: true },
    legend: {
      top: 0,
      right: 0,
      itemWidth: 10,
      itemHeight: 8,
      textStyle: { color: TEXT_COLOR, fontSize: 11 }
    },
    tooltip: {
      trigger: 'axis',
      formatter: (params) => {
        const first = params && params[0]
        const index = first ? first.dataIndex : 0
        const point = list[index] || {}
        const visitorsText = point.avgVisitors === null || point.avgVisitors === undefined
          ? '暂无数据'
          : `${Number(point.avgVisitors).toFixed(1)} 人`
        const indexText = point.avgCrowdIndex === null || point.avgCrowdIndex === undefined
          ? '暂无数据'
          : Number(point.avgCrowdIndex).toFixed(2)
        return `${point.bucket || ''}<br/>平均人数：${visitorsText}<br/>平均指数：${indexText}`
      }
    },
    xAxis: {
      type: 'category',
      data: buckets,
      axisLabel: { color: AXIS_COLOR, fontSize: 11 },
      axisTick: { show: false },
      axisLine: { lineStyle: { color: '#e5e7eb' } }
    },
    yAxis: [
      {
        type: 'value',
        name: '人',
        nameTextStyle: { color: AXIS_COLOR, fontSize: 11 },
        axisLabel: { color: AXIS_COLOR, fontSize: 11 },
        splitLine: { lineStyle: { color: GRID_LINE } }
      },
      {
        type: 'value',
        name: '指数',
        min: 0,
        max: 100,
        nameTextStyle: { color: AXIS_COLOR, fontSize: 11 },
        axisLabel: { color: AXIS_COLOR, fontSize: 11 },
        splitLine: { show: false }
      }
    ],
    series: [
      {
        name: '平均人数',
        type: 'bar',
        barMaxWidth: 14,
        data: visitors,
        itemStyle: { borderRadius: [3, 3, 0, 0] }
      },
      {
        name: '平均指数',
        type: 'line',
        yAxisIndex: 1,
        data: indexes,
        smooth: true,
        symbolSize: 5,
        lineStyle: { width: 2 },
        connectNulls: false
      }
    ]
  }
}

export function crowdDistributionOption(distribution) {
  const dist = distribution || {}
  const definition = [
    { name: '平滑 0—30', key: 'smooth', level: 'SMOOTH' },
    { name: '适中 31—60', key: 'moderate', level: 'MODERATE' },
    { name: '拥挤 61—80', key: 'crowded', level: 'CROWDED' },
    { name: '极拥挤 81—100', key: 'highlyCrowded', level: 'HIGHLY_CROWDED' },
    { name: '未知', key: 'unknown', level: '' }
  ]

  const data = definition
    .map((item) => ({
      name: item.name,
      value: Number(dist[item.key] || 0),
      itemStyle: {
        color: item.level ? crowdLevelColor(item.level) : '#cbd5e1'
      }
    }))
    .filter((item) => item.value > 0)

  return {
    tooltip: {
      trigger: 'item',
      formatter: '{b}<br/>{c} 个区域（{d}%）'
    },
    legend: {
      bottom: 0,
      left: 'center',
      itemWidth: 9,
      itemHeight: 9,
      textStyle: { color: TEXT_COLOR, fontSize: 11 }
    },
    series: [
      {
        type: 'pie',
        radius: ['44%', '66%'],
        center: ['50%', '42%'],
        avoidLabelOverlap: true,
        label: {
          color: TEXT_COLOR,
          fontSize: 11,
          formatter: '{b}\n{c} 个'
        },
        labelLine: { length: 8, length2: 6 },
        data
      }
    ]
  }
}
