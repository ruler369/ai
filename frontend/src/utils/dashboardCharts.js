function formatDateLabel(date) {
  return date ? date.slice(5).replace('-', '/') : '--'
}

export function createActivityChartOption(points = []) {
  const labels = points.map((point) => formatDateLabel(point.date))

  return {
    tooltip: {
      trigger: 'axis',
    },
    legend: {
      data: ['Reads', 'Comments', 'Questions'],
      top: 0,
      textStyle: {
        color: '#475569',
      },
    },
    grid: {
      left: 24,
      right: 16,
      top: 48,
      bottom: 24,
      containLabel: true,
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: labels,
      axisLine: {
        lineStyle: {
          color: '#cbd5e1',
        },
      },
      axisLabel: {
        color: '#64748b',
      },
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      axisLine: {
        show: false,
      },
      splitLine: {
        lineStyle: {
          color: '#e2e8f0',
        },
      },
      axisLabel: {
        color: '#64748b',
      },
    },
    series: [
      {
        name: 'Reads',
        type: 'line',
        smooth: true,
        data: points.map((point) => point.readCount),
        lineStyle: { color: '#0f766e', width: 3 },
        itemStyle: { color: '#0f766e' },
        areaStyle: { color: 'rgba(15, 118, 110, 0.12)' },
      },
      {
        name: 'Comments',
        type: 'line',
        smooth: true,
        data: points.map((point) => point.commentCount),
        lineStyle: { color: '#2563eb', width: 3 },
        itemStyle: { color: '#2563eb' },
        areaStyle: { color: 'rgba(37, 99, 235, 0.1)' },
      },
      {
        name: 'Questions',
        type: 'line',
        smooth: true,
        data: points.map((point) => point.questionCount),
        lineStyle: { color: '#ea580c', width: 3 },
        itemStyle: { color: '#ea580c' },
        areaStyle: { color: 'rgba(234, 88, 12, 0.1)' },
      },
    ],
  }
}
