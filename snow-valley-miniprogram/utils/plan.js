const storage = require('./storage')

/**
 * 本地游玩计划：只保存项目快照，不写后端。
 * 关闭项目与重复项目在入口处拦截，页面不需要重复判断。
 */
function normalize(attraction) {
  return {
    id: String(attraction.id),
    name: attraction.name || '未命名项目',
    areaId: attraction.areaId ? String(attraction.areaId) : '',
    areaCode: attraction.areaCode || '',
    areaName: attraction.areaName || '',
    imageUrl: attraction.imageUrl || '',
    status: attraction.status === undefined ? 1 : Number(attraction.status),
    addedAt: Date.now()
  }
}

function getPlanItems() {
  return storage.getPlanItems()
}

function getPlanIds() {
  return getPlanItems().map((item) => String(item.id))
}

function has(id) {
  return getPlanIds().indexOf(String(id)) >= 0
}

function add(attraction) {
  if (!attraction || attraction.id === undefined || attraction.id === null) {
    return { added: false, reason: 'INVALID' }
  }
  if (Number(attraction.status) === 0) {
    return { added: false, reason: 'CLOSED' }
  }
  if (has(attraction.id)) {
    return { added: false, reason: 'DUPLICATE' }
  }
  const items = getPlanItems()
  const item = normalize(attraction)
  items.push(item)
  storage.setPlanItems(items)
  return { added: true, reason: 'ADDED', item }
}

function remove(id) {
  const target = String(id)
  const items = getPlanItems()
  const next = items.filter((item) => String(item.id) !== target)
  storage.setPlanItems(next)
  return next
}

function clear() {
  storage.setPlanItems([])
}

module.exports = {
  getPlanItems,
  getPlanIds,
  has,
  add,
  remove,
  clear
}
