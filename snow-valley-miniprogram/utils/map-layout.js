/**
 * 地图画布布局与坐标换算。
 * 画布逻辑坐标由 /park/map 的 width / height 决定（演示配置为 1200×900），
 * 屏幕只做等比映射；不把归一化坐标当经纬度，也不做非等比拉伸。
 */
const DEFAULT_WIDTH = 1200
const DEFAULT_HEIGHT = 900

function round(value) {
  return Math.round(value * 100) / 100
}

function getCanvasSize(containerWidth, designWidth, designHeight, maxWidth) {
  const sourceWidth = Number(designWidth) > 0 ? Number(designWidth) : DEFAULT_WIDTH
  const sourceHeight = Number(designHeight) > 0 ? Number(designHeight) : DEFAULT_HEIGHT
  const limit = Number(maxWidth) > 0 ? Number(maxWidth) : 720
  const available = Number(containerWidth) > 0 ? Number(containerWidth) : 320
  const width = Math.max(240, Math.min(available, limit))
  const ratio = sourceHeight / sourceWidth
  return {
    width: round(width),
    height: round(width * ratio),
    scale: width / sourceWidth,
    designWidth: sourceWidth,
    designHeight: sourceHeight
  }
}

function toLogical(rect, clientX, clientY, designWidth, designHeight) {
  if (!rect || !rect.width || !rect.height) {
    return null
  }
  const sourceWidth = Number(designWidth) > 0 ? Number(designWidth) : DEFAULT_WIDTH
  const sourceHeight = Number(designHeight) > 0 ? Number(designHeight) : DEFAULT_HEIGHT
  return {
    x: (clientX - rect.left) / rect.width * sourceWidth,
    y: (clientY - rect.top) / rect.height * sourceHeight
  }
}

function toScreen(rect, logicalX, logicalY, designWidth, designHeight) {
  if (!rect || !rect.width || !rect.height) {
    return null
  }
  const sourceWidth = Number(designWidth) > 0 ? Number(designWidth) : DEFAULT_WIDTH
  const sourceHeight = Number(designHeight) > 0 ? Number(designHeight) : DEFAULT_HEIGHT
  return {
    x: rect.left + logicalX / sourceWidth * rect.width,
    y: rect.top + logicalY / sourceHeight * rect.height
  }
}

function distance(first, second) {
  const dx = first.x - second.x
  const dy = first.y - second.y
  return Math.sqrt(dx * dx + dy * dy)
}

module.exports = {
  DEFAULT_WIDTH,
  DEFAULT_HEIGHT,
  getCanvasSize,
  toLogical,
  toScreen,
  distance
}
