const feedbackService = require('../../services/feedback')
const request = require('../../services/request')

const MIN_LENGTH = 5
const MAX_LENGTH = 500
const MAX_CONTACT = 64

Page({
  data: {
    content: '',
    contact: '',
    contentLength: 0,
    minLength: MIN_LENGTH,
    maxLength: MAX_LENGTH,
    maxContact: MAX_CONTACT,
    submitting: false,
    formError: '',
    error: '',
    result: null
  },

  onInputContent(event) {
    const value = event.detail.value || ''
    this.setData({
      content: value,
      contentLength: value.length,
      formError: '',
      error: ''
    })
  },

  onInputContact(event) {
    this.setData({ contact: event.detail.value || '', formError: '', error: '' })
  },

  validate() {
    const content = this.data.content.trim()
    if (content.length < MIN_LENGTH) {
      return '反馈内容至少 ' + MIN_LENGTH + ' 个字符'
    }
    if (content.length > MAX_LENGTH) {
      return '反馈内容不能超过 ' + MAX_LENGTH + ' 个字符'
    }
    if (this.data.contact.trim().length > MAX_CONTACT) {
      return '联系方式不能超过 ' + MAX_CONTACT + ' 个字符'
    }
    return ''
  },

  onSubmit() {
    if (this.data.submitting) {
      return
    }
    const message = this.validate()
    if (message) {
      this.setData({ formError: message })
      wx.showToast({ title: message, icon: 'none' })
      return
    }
    const payload = { content: this.data.content.trim() }
    const contact = this.data.contact.trim()
    if (contact) {
      payload.contact = contact
    }
    this.setData({ submitting: true, formError: '', error: '' })
    Promise.resolve()
      .then(() => {
        const app = getApp()
        if (!app || !app.ensureGuestSession) {
          throw request.createRequestError(request.ERROR_TYPES.CONFIG, '游客会话不可用')
        }
        return app.ensureGuestSession()
      })
      .then(() => feedbackService.submit(payload))
      .then((result) => {
        this.setData({
          submitting: false,
          result,
          content: '',
          contentLength: 0
        })
        wx.showToast({ title: '反馈已提交', icon: 'none' })
      })
      .catch((error) => {
        this.setData({
          submitting: false,
          error: request.getErrorMessage(error, '反馈提交失败，请稍后重试')
        })
      })
  },

  onAgain() {
    this.setData({ result: null, contact: '', formError: '', error: '' })
  },

  goUser() {
    wx.switchTab({ url: '/pages/user/index' })
  }
})
