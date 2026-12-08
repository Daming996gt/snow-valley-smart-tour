const storage = require('./storage')

function focus(attractionId) {
  storage.setMapFocus(attractionId)
}

function consumeFocus() {
  return storage.consumeMapFocus()
}

module.exports = {
  focus,
  consumeFocus
}
