import { describe, expect, it } from 'vitest'
import { createActivityChartOption } from './dashboardCharts'

describe('dashboardCharts', () => {
  it('maps weekly activity points into echarts series and labels', () => {
    const option = createActivityChartOption([
      { date: '2026-04-01', readCount: 2, commentCount: 1, questionCount: 3 },
      { date: '2026-04-02', readCount: 4, commentCount: 0, questionCount: 2 },
    ])

    expect(option.legend.data).toEqual(['Reads', 'Comments', 'Questions'])
    expect(option.xAxis.data).toEqual(['04/01', '04/02'])
    expect(option.series[0].data).toEqual([2, 4])
    expect(option.series[1].data).toEqual([1, 0])
    expect(option.series[2].data).toEqual([3, 2])
  })

  it('returns empty axes when there is no activity', () => {
    const option = createActivityChartOption([])

    expect(option.xAxis.data).toEqual([])
    expect(option.series.every((series) => Array.isArray(series.data) && series.data.length === 0)).toBe(true)
  })
})
