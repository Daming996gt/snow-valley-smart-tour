/**
 * A09 区域对比图表配置。单位、缺失口径由页面副标题与提示说明。
 */
const AXIS_COLOR = '#94a3b8'
const TEXT_COLOR = '#475569'
const GRID_LINE = '#eef2f7'

export function areaComparisonOption(items) {
  const list = items || []
  return {
    color: ['#60a5fa', '#bfdbfe'],
    grid: { left: 8, right: 16, top: 40, bottom: 8, containLabel: true },
    legend: {
      top: 0,
      right: 0,
      itemWidth: 10,
      itemHeight: 8,
      textStyle: { color: TEXT_COLOR, fontSize: 11 }
    },
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow' },
      formatter: (params) => {
        const first = params && params[0]
        const index = first ? first.dataIndex : 0
        const item = list[index] || {}
        const avgIndex = item.avgCrowdIndex === null || item.avgCrowdIndex === undefined
          ? '暂无数据'
          : Number(item.avgCrowdIndex).toFixed(2)
        return `${item.areaName || ''}<br/>`
          + `平均人数：${item.avgVisitors === null || item.avgVisitors === undefined ? '暂无数据' : `${Number(item.avgVisitors).toFixed(1)} 人`}<br/>`
          + `最大人数：${item.maxVisitors === null || item.maxVisitors === undefined ? '暂无数据' : `${item.maxVisitors} 人`}<br/>`
          + `平均指数：${avgIndex}<br/>`
          + `拥挤记录数：${item.crowdedRecordCount ?? 0}`
      }
    },
    xAxis: {
      type: 'category',
      data: list.map((item) => item.areaName || item.areaId),
      axisLabel: { color: AXIS_COLOR, fontSize: 11, interval: 0, rotate: list.length > 6 ? 28 : 0 },
      axisTick: { show: false },
      axisLine: { lineStyle: { color: '#e5e7eb' } }
    },
    yAxis: {
      type: 'value',
      name: '人',
      nameTextStyle: { color: AXIS_COLOR, fontSize: 11 },
      axisLabel: { color: AXIS_COLOR, fontSize: 11 },
      splitLine: { lineStyle: { color: GRID_LINE } }
    },
    series: [
      {
        name: '平均人数',
        type: 'bar',
        barMaxWidth: 20,
        data: list.map((item) => (
          item.avgVisitors === null || item.avgVisitors === undefined
            ? null : Number(item.avgVisitors)
        )),
        itemStyle: { borderRadius: [3, 3, 0, 0] }
      },
      {
        name: '最大人数',
        type: 'bar',
        barMaxWidth: 20,
        data: list.map((item) => (
          item.maxVisitors === null || item.maxVisitors === undefined
            ? null : Number(item.maxVisitors)
        )),
        itemStyle: { borderRadius: [3, 3, 0, 0] }
      }
    ]
  }
}
