/**
 * 原创示意园区底图与热力绘制。
 * 画布逻辑坐标来自模型 width / height；页面只负责把画布等比缩放到容器。
 * 区域、标记、道路与起点全部使用同一坐标系绘制。
 */
const mapLayout = require('./map-layout')

function clamp(value, min, max) {
  return Math.min(max, Math.max(min, value))
}

function roundRectPath(ctx, x, y, width, height, radius) {
  const r = clamp(radius, 0, Math.min(width, height) / 2)
  ctx.beginPath()
  ctx.moveTo(x + r, y)
  ctx.lineTo(x + width - r, y)
  ctx.quadraticCurveTo(x + width, y, x + width, y + r)
  ctx.lineTo(x + width, y + height - r)
  ctx.quadraticCurveTo(x + width, y + height, x + width - r, y + height)
  ctx.lineTo(x + r, y + height)
  ctx.quadraticCurveTo(x, y + height, x, y + height - r)
  ctx.lineTo(x, y + r)
  ctx.quadraticCurveTo(x, y, x + r, y)
  ctx.closePath()
}

function fitText(ctx, text, maxWidth) {
  const value = text === null || text === undefined ? '' : String(text)
  if (!maxWidth || ctx.measureText(value).width <= maxWidth) {
    return value
  }
  let result = value
  while (result.length > 1 && ctx.measureText(result + '…').width > maxWidth) {
    result = result.slice(0, -1)
  }
  return result + '…'
}

function setDash(ctx, pattern) {
  if (ctx.setLineDash) {
    ctx.setLineDash(pattern)
  }
}

function strokePolyline(ctx, points) {
  if (!points || points.length < 2) {
    return
  }
  ctx.beginPath()
  ctx.moveTo(points[0].x, points[0].y)
  for (let i = 1; i < points.length; i += 1) {
    ctx.lineTo(points[i].x, points[i].y)
  }
  ctx.stroke()
}

function drawHill(ctx, x, y, width, height) {
  ctx.beginPath()
  ctx.moveTo(x, y)
  ctx.quadraticCurveTo(x + width * 0.45, y - height, x + width, y)
  ctx.closePath()
  ctx.fillStyle = 'rgba(191, 219, 254, 0.34)'
  ctx.fill()
  ctx.beginPath()
  ctx.moveTo(x + width * 0.3, y - height * 0.18)
  ctx.quadraticCurveTo(x + width * 0.45, y - height * 0.82, x + width * 0.62, y - height * 0.24)
  ctx.fillStyle = 'rgba(255, 255, 255, 0.75)'
  ctx.fill()
}

function drawPine(ctx, x, y, size) {
  ctx.fillStyle = 'rgba(45, 106, 79, 0.18)'
  ctx.beginPath()
  ctx.moveTo(x, y - size * 1.5)
  ctx.lineTo(x + size * 0.55, y)
  ctx.lineTo(x - size * 0.55, y)
  ctx.closePath()
  ctx.fill()
  ctx.beginPath()
  ctx.moveTo(x, y - size * 0.9)
  ctx.lineTo(x + size * 0.7, y + size * 0.25)
  ctx.lineTo(x - size * 0.7, y + size * 0.25)
  ctx.closePath()
  ctx.fill()
  ctx.fillStyle = 'rgba(255, 255, 255, 0.65)'
  ctx.beginPath()
  ctx.moveTo(x, y - size * 1.5)
  ctx.lineTo(x + size * 0.22, y - size * 0.85)
  ctx.lineTo(x - size * 0.22, y - size * 0.85)
  ctx.closePath()
  ctx.fill()
}

function drawBaseMap(ctx, model) {
  const width = model.width
  const height = model.height

  const background = ctx.createLinearGradient(0, 0, width, height)
  background.addColorStop(0, '#f8fbff')
  background.addColorStop(0.55, '#eef7fc')
  background.addColorStop(1, '#e3eff8')
  ctx.fillStyle = background
  ctx.fillRect(0, 0, width, height)

  ctx.strokeStyle = 'rgba(148, 163, 184, 0.12)'
  ctx.lineWidth = 1
  for (let x = 100; x < width; x += 100) {
    ctx.beginPath()
    ctx.moveTo(x, 0)
    ctx.lineTo(x, height)
    ctx.stroke()
  }
  for (let y = 100; y < height; y += 100) {
    ctx.beginPath()
    ctx.moveTo(0, y)
    ctx.lineTo(width, y)
    ctx.stroke()
  }

  drawHill(ctx, width * 0.04, height * 0.2, width * 0.2, height * 0.14)
  drawHill(ctx, width * 0.73, height * 0.1, width * 0.22, height * 0.12)
  drawPine(ctx, width * 0.06, height * 0.42, height * 0.035)
  drawPine(ctx, width * 0.1, height * 0.37, height * 0.028)
  drawPine(ctx, width * 0.92, height * 0.82, height * 0.04)
  drawPine(ctx, width * 0.86, height * 0.87, height * 0.03)
  drawPine(ctx, width * 0.73, height * 0.88, height * 0.026)

  roundRectPath(ctx, width * 0.03, height * 0.04, width * 0.94, height * 0.92, 36)
  ctx.fillStyle = 'rgba(255, 255, 255, 0.42)'
  ctx.fill()
  ctx.strokeStyle = 'rgba(37, 99, 235, 0.24)'
  ctx.lineWidth = 4
  setDash(ctx, [18, 14])
  ctx.stroke()
  setDash(ctx, [])
}

function drawPaths(ctx, model) {
  if (!model.pathPoints || model.pathPoints.length < 2) {
    return
  }
  ctx.lineJoin = 'round'
  ctx.lineCap = 'round'
  ctx.strokeStyle = 'rgba(148, 163, 184, 0.32)'
  ctx.lineWidth = clamp(model.width * 0.028, 24, 40)
  strokePolyline(ctx, model.pathPoints)
  ctx.strokeStyle = 'rgba(255, 255, 255, 0.9)'
  ctx.lineWidth = clamp(model.width * 0.018, 14, 26)
  strokePolyline(ctx, model.pathPoints)
  ctx.strokeStyle = 'rgba(59, 130, 246, 0.22)'
  ctx.lineWidth = 3
  setDash(ctx, [14, 14])
  strokePolyline(ctx, model.pathPoints)
  setDash(ctx, [])
}

function drawHatch(ctx, area) {
  ctx.save()
  roundRectPath(ctx, area.x, area.y, area.width, area.height, 18)
  ctx.clip()
  ctx.strokeStyle = 'rgba(107, 114, 128, 0.24)'
  ctx.lineWidth = 3
  for (let offset = -area.height; offset < area.width; offset += 28) {
    ctx.beginPath()
    ctx.moveTo(area.x + offset, area.y + area.height)
    ctx.lineTo(area.x + offset + area.height, area.y)
    ctx.stroke()
  }
  ctx.restore()
}

function drawAreaLabel(ctx, area, heatEnabled, interactive) {
  const pad = clamp(Math.min(area.width, area.height) * 0.1, 10, 18)
  const codeSize = clamp(Math.min(area.width, area.height) * 0.15, 20, 30)
  const nameSize = clamp(Math.min(area.width, area.height) * 0.22, 26, 38)
  const metaSize = clamp(Math.min(area.width, area.height) * 0.15, 20, 30)
  const ink = heatEnabled && area.state === 'KNOWN' ? area.ink : '#334155'
  const maxWidth = area.width - pad * 2

  ctx.textAlign = 'left'
  ctx.textBaseline = 'top'
  ctx.fillStyle = ink
  ctx.globalAlpha = 0.72
  ctx.font = '600 ' + Math.round(codeSize) + 'px sans-serif'
  ctx.fillText(fitText(ctx, area.areaCode, maxWidth), area.x + pad, area.y + pad)
  ctx.globalAlpha = 1

  ctx.font = '700 ' + Math.round(nameSize) + 'px sans-serif'
  const nameY = area.y + pad + codeSize + 6
  ctx.fillText(fitText(ctx, area.shortName, maxWidth), area.x + pad, nameY)

  const metaY = area.y + area.height - pad - metaSize
  ctx.font = '600 ' + Math.round(metaSize) + 'px sans-serif'
  ctx.fillText(fitText(ctx, area.metaText, maxWidth * 0.55), area.x + pad, metaY)

  if (heatEnabled && area.state === 'KNOWN') {
    const label = area.levelLabel
    ctx.font = '600 ' + Math.round(metaSize * 0.92) + 'px sans-serif'
    const labelWidth = ctx.measureText(label).width + 18
    const pillHeight = metaSize + 10
    const pillX = area.x + area.width - pad - labelWidth
    const pillY = area.y + area.height - pad - pillHeight
    roundRectPath(ctx, pillX, pillY, labelWidth, pillHeight, pillHeight / 2)
    ctx.fillStyle = 'rgba(255, 255, 255, 0.38)'
    ctx.fill()
    ctx.fillStyle = area.ink
    ctx.textAlign = 'center'
    ctx.textBaseline = 'middle'
    ctx.fillText(label, pillX + labelWidth / 2, pillY + pillHeight / 2 + 1)
    ctx.textAlign = 'left'
    ctx.textBaseline = 'top'
  } else if (!heatEnabled && area.state === 'KNOWN' && interactive !== false) {
    ctx.font = '600 ' + Math.round(metaSize * 0.9) + 'px sans-serif'
    ctx.fillStyle = 'rgba(51, 65, 85, 0.55)'
    ctx.textAlign = 'right'
    ctx.fillText('点击查看', area.x + area.width - pad, metaY)
    ctx.textAlign = 'left'
  }
}

function drawAreas(ctx, model, options) {
  const heatEnabled = options.heatEnabled !== false
  model.areas.forEach((area) => {
    const selected = String(area.areaId) === String(options.selectedAreaId || '')
    ctx.save()
    if (selected) {
      ctx.shadowColor = 'rgba(29, 78, 216, 0.35)'
      ctx.shadowBlur = 20
    }
    roundRectPath(ctx, area.x, area.y, area.width, area.height, 18)

    if (!heatEnabled) {
      ctx.fillStyle = area.state === 'KNOWN'
        ? 'rgba(255, 255, 255, 0.94)'
        : 'rgba(241, 245, 249, 0.92)'
    } else if (area.state === 'KNOWN') {
      ctx.fillStyle = area.color
    } else if (area.state === 'CLOSED') {
      ctx.fillStyle = 'rgba(217, 217, 217, 0.86)'
    } else {
      ctx.fillStyle = 'rgba(140, 140, 140, 0.58)'
    }
    ctx.fill()
    ctx.restore()

    if (heatEnabled && area.state === 'CLOSED') {
      drawHatch(ctx, area)
    }

    roundRectPath(ctx, area.x, area.y, area.width, area.height, 18)
    if (selected) {
      ctx.strokeStyle = '#1D4ED8'
      ctx.lineWidth = 8
      setDash(ctx, [])
    } else if (!heatEnabled) {
      ctx.strokeStyle = '#CBD5E1'
      ctx.lineWidth = 4
      setDash(ctx, [])
    } else if (area.state === 'KNOWN') {
      ctx.strokeStyle = 'rgba(255, 255, 255, 0.85)'
      ctx.lineWidth = 4
      setDash(ctx, [])
    } else if (area.state === 'CLOSED') {
      ctx.strokeStyle = 'rgba(107, 114, 128, 0.65)'
      ctx.lineWidth = 4
      setDash(ctx, [10, 8])
    } else {
      ctx.strokeStyle = 'rgba(75, 85, 99, 0.75)'
      ctx.lineWidth = 4
      setDash(ctx, [10, 8])
    }
    ctx.stroke()
    setDash(ctx, [])

    drawAreaLabel(ctx, area, heatEnabled, options.interactive !== false)
  })
}

function getMarkerRadius(model) {
  return clamp(Math.min(model.width, model.height) * 0.028, 22, 30)
}

function drawRouteLines(ctx, model, options) {
  const path = options.routePath
  if (!Array.isArray(path) || path.length < 2) {
    return
  }
  ctx.save()
  ctx.lineJoin = 'round'
  ctx.lineCap = 'round'
  ctx.strokeStyle = 'rgba(255, 255, 255, 0.94)'
  ctx.lineWidth = clamp(model.width * 0.017, 14, 24)
  strokePolyline(ctx, path)
  ctx.strokeStyle = '#1D4ED8'
  ctx.lineWidth = clamp(model.width * 0.009, 8, 13)
  strokePolyline(ctx, path)
  ctx.restore()
}

function drawRouteStops(ctx, model, options) {
  const stops = options.routeStops
  if (!Array.isArray(stops) || !stops.length) {
    return
  }
  const radius = clamp(Math.min(model.width, model.height) * 0.026, 20, 28)
  stops.forEach((stop) => {
    ctx.beginPath()
    ctx.arc(stop.x, stop.y, radius + 4, 0, Math.PI * 2)
    ctx.fillStyle = 'rgba(255, 255, 255, 0.96)'
    ctx.fill()
    ctx.beginPath()
    ctx.arc(stop.x, stop.y, radius, 0, Math.PI * 2)
    ctx.fillStyle = '#1D4ED8'
    ctx.fill()
    ctx.fillStyle = '#FFFFFF'
    ctx.font = '700 ' + Math.round(radius * 1.1) + 'px sans-serif'
    ctx.textAlign = 'center'
    ctx.textBaseline = 'middle'
    ctx.fillText(String(stop.sequence), stop.x, stop.y + 1)
    ctx.textAlign = 'left'
    ctx.textBaseline = 'top'
  })
}

function drawMarker(ctx, marker, radius, selected) {
  const centerX = marker.x
  const centerY = marker.y - radius * 1.15
  if (selected) {
    ctx.beginPath()
    ctx.arc(centerX, centerY, radius * 2.1, 0, Math.PI * 2)
    ctx.fillStyle = 'rgba(37, 99, 235, 0.18)'
    ctx.fill()
    ctx.strokeStyle = 'rgba(37, 99, 235, 0.55)'
    ctx.lineWidth = 3
    ctx.stroke()
  }

  ctx.beginPath()
  ctx.moveTo(centerX - radius * 0.62, marker.y - radius * 0.45)
  ctx.lineTo(centerX + radius * 0.62, marker.y - radius * 0.45)
  ctx.lineTo(centerX, marker.y + radius * 0.65)
  ctx.closePath()
  ctx.fillStyle = selected ? '#FFFFFF' : 'rgba(255, 255, 255, 0.96)'
  ctx.fill()
  ctx.strokeStyle = marker.color
  ctx.lineWidth = 5
  ctx.stroke()

  ctx.beginPath()
  ctx.arc(centerX, centerY, radius, 0, Math.PI * 2)
  ctx.fillStyle = '#FFFFFF'
  ctx.fill()
  ctx.strokeStyle = marker.color
  ctx.lineWidth = selected ? 7 : 5
  ctx.stroke()

  ctx.beginPath()
  ctx.arc(centerX, centerY, Math.max(4, radius * 0.32), 0, Math.PI * 2)
  ctx.fillStyle = marker.color
  ctx.fill()
}

function drawMarkers(ctx, model, options) {
  const radius = getMarkerRadius(model)
  model.markers.forEach((marker) => {
    const selected = String(marker.id) === String(options.selectedMarkerId || '')
    drawMarker(ctx, marker, radius, selected)
    if (!selected) {
      return
    }
    ctx.font = '600 38px sans-serif'
    const name = fitText(ctx, marker.name, model.width * 0.32)
    const nameWidth = ctx.measureText(name).width
    ctx.font = '500 30px sans-serif'
    const wait = fitText(ctx, marker.waitText, model.width * 0.32)
    const boxWidth = Math.max(
      ctx.measureText(wait).width,
      nameWidth
    ) + 34
    const boxHeight = 96
    let boxX = clamp(marker.x - boxWidth / 2, 10, model.width - boxWidth - 10)
    let boxY = marker.y - radius * 2.1 - boxHeight - 10
    if (boxY < 10) {
      boxY = marker.y + radius * 1.2 + 12
    }
    roundRectPath(ctx, boxX, boxY, boxWidth, boxHeight, 14)
    ctx.fillStyle = 'rgba(255, 255, 255, 0.96)'
    ctx.fill()
    ctx.strokeStyle = 'rgba(37, 99, 235, 0.55)'
    ctx.lineWidth = 2
    ctx.stroke()
    ctx.textAlign = 'left'
    ctx.textBaseline = 'top'
    ctx.fillStyle = '#0F172A'
    ctx.font = '600 38px sans-serif'
    ctx.fillText(name, boxX + 17, boxY + 13)
    ctx.fillStyle = '#475569'
    ctx.font = '500 30px sans-serif'
    ctx.fillText(wait, boxX + 17, boxY + 55)
  })
}

function drawStart(ctx, model) {
  const start = model.start
  if (!start || !isFinite(start.x) || !isFinite(start.y)) {
    return
  }
  ctx.beginPath()
  ctx.arc(start.x, start.y, 56, 0, Math.PI * 2)
  ctx.fillStyle = 'rgba(37, 99, 235, 0.12)'
  ctx.fill()

  ctx.beginPath()
  ctx.arc(start.x, start.y, 26, 0, Math.PI * 2)
  ctx.fillStyle = '#FFFFFF'
  ctx.fill()
  ctx.strokeStyle = '#1D4ED8'
  ctx.lineWidth = 7
  ctx.stroke()

  ctx.beginPath()
  ctx.moveTo(start.x - 44, start.y)
  ctx.lineTo(start.x + 44, start.y)
  ctx.moveTo(start.x, start.y - 44)
  ctx.lineTo(start.x, start.y + 44)
  ctx.strokeStyle = 'rgba(29, 78, 216, 0.75)'
  ctx.lineWidth = 4
  ctx.stroke()

  ctx.font = '600 36px sans-serif'
  const label = fitText(ctx, start.label, model.width * 0.3)
  const labelWidth = ctx.measureText(label).width + 28
  let boxX = clamp(start.x - labelWidth / 2, 10, model.width - labelWidth - 10)
  let boxY = start.y + 62
  if (boxY > model.height - 62) {
    boxY = start.y - 104
  }
  roundRectPath(ctx, boxX, boxY, labelWidth, 52, 26)
  ctx.fillStyle = 'rgba(255, 255, 255, 0.94)'
  ctx.fill()
  ctx.strokeStyle = 'rgba(29, 78, 216, 0.45)'
  ctx.lineWidth = 2
  ctx.stroke()
  ctx.fillStyle = '#1D4ED8'
  ctx.textAlign = 'center'
  ctx.textBaseline = 'middle'
  ctx.fillText(label, boxX + labelWidth / 2, boxY + 27)
  ctx.textAlign = 'left'
  ctx.textBaseline = 'top'
}

function drawOverlay(ctx, model, options) {
  const width = model.width
  const height = model.height
  ctx.textAlign = 'left'
  ctx.textBaseline = 'top'
  ctx.fillStyle = 'rgba(15, 23, 42, 0.62)'
  ctx.font = '700 34px sans-serif'
  ctx.fillText('示例园区示意图', 64, 56)
  ctx.fillStyle = 'rgba(71, 85, 105, 0.55)'
  ctx.font = '500 24px sans-serif'
  ctx.fillText('原创底图 · 非真实测绘 · 统一逻辑坐标', 64, 98)
  ctx.font = '500 20px sans-serif'
  ctx.fillText('虚线为园内主路示意，不是推荐路线', 64, 136)
  if (Array.isArray(options.routePath) && options.routePath.length > 1) {
    ctx.fillStyle = 'rgba(29, 78, 216, 0.85)'
    ctx.font = '600 22px sans-serif'
    ctx.fillText('蓝色实线为推荐路线 · 含中间区域 · 非实测距离', 64, 172)
  }

  const heatText = !options.heatEnabled
    ? '热力：关闭'
    : (model.crowdLoaded ? '热力：开启' : '热力：暂不可用')
  ctx.font = '600 26px sans-serif'
  const chipWidth = ctx.measureText(heatText).width + 32
  roundRectPath(ctx, width - chipWidth - 56, 52, chipWidth, 44, 22)
  ctx.fillStyle = options.heatEnabled && model.crowdLoaded
    ? 'rgba(37, 99, 235, 0.12)'
    : 'rgba(107, 114, 128, 0.14)'
  ctx.fill()
  ctx.fillStyle = options.heatEnabled && model.crowdLoaded ? '#1D4ED8' : '#4B5563'
  ctx.textAlign = 'center'
  ctx.textBaseline = 'middle'
  ctx.fillText(heatText, width - chipWidth / 2 - 56, 75)
  ctx.textAlign = 'right'
  ctx.textBaseline = 'top'
  ctx.fillStyle = 'rgba(71, 85, 105, 0.55)'
  ctx.font = '500 22px sans-serif'
  ctx.fillText('画布 ' + width + ' × ' + height, width - 56, 108)

  const scaleX = width - 70 - 200
  const scaleY = height - 28
  ctx.strokeStyle = 'rgba(51, 65, 85, 0.5)'
  ctx.lineWidth = 3
  ctx.beginPath()
  ctx.moveTo(scaleX, scaleY)
  ctx.lineTo(scaleX + 200, scaleY)
  ctx.moveTo(scaleX, scaleY - 8)
  ctx.lineTo(scaleX, scaleY + 8)
  ctx.moveTo(scaleX + 200, scaleY - 8)
  ctx.lineTo(scaleX + 200, scaleY + 8)
  ctx.stroke()
  ctx.fillStyle = 'rgba(51, 65, 85, 0.62)'
  ctx.font = '500 22px sans-serif'
  ctx.textAlign = 'right'
  ctx.fillText('200 逻辑单位 · 非实测距离', width - 70, scaleY - 34)
  ctx.textAlign = 'left'
}

function draw(ctx, model, options) {
  if (!ctx || !model) {
    return
  }
  const opts = options || {}
  ctx.clearRect(0, 0, model.width, model.height)
  drawBaseMap(ctx, model)
  drawPaths(ctx, model)
  drawAreas(ctx, model, opts)
  drawRouteLines(ctx, model, opts)
  if (opts.showMarkers !== false) {
    drawMarkers(ctx, model, opts)
  }
  drawRouteStops(ctx, model, opts)
  if (opts.showStart !== false) {
    drawStart(ctx, model)
  }
  drawOverlay(ctx, model, opts)
}

function hitTest(model, x, y, options) {
  if (!model) {
    return { type: 'none' }
  }
  const opts = options || {}
  if (opts.markers !== false) {
    const radius = getMarkerRadius(model)
    const hitRadius = radius * 2.2
    let nearest = null
    let nearestDistance = hitRadius
    model.markers.forEach((marker) => {
      const center = { x: marker.x, y: marker.y - radius * 1.15 }
      const distance = mapLayout.distance({ x, y }, center)
      if (distance <= nearestDistance) {
        nearest = marker
        nearestDistance = distance
      }
    })
    if (nearest) {
      return { type: 'marker', id: nearest.id, marker: nearest }
    }
  }

  for (let i = model.areas.length - 1; i >= 0; i -= 1) {
    const area = model.areas[i]
    if (x >= area.x && x <= area.x + area.width
      && y >= area.y && y <= area.y + area.height) {
      return { type: 'area', id: area.areaId, area }
    }
  }
  return { type: 'none' }
}

module.exports = {
  draw,
  hitTest,
  getMarkerRadius,
  roundRectPath,
  fitText
}
