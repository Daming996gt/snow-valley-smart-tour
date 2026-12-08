Component({
  properties: {
    message: { type: String, value: '加载失败，请稍后重试' },
    detail: { type: String, value: '' },
    retryText: { type: String, value: '重新加载' }
  },
  methods: {
    onRetry() {
      this.triggerEvent('retry')
    }
  }
})
