Component({
  properties: {
    attraction: { type: Object, value: null },
    selected: { type: Boolean, value: false },
    showArrow: { type: Boolean, value: true },
    showPlanAction: { type: Boolean, value: true },
    inPlan: { type: Boolean, value: false }
  },

  data: {
    coverFailed: false
  },

  observers: {
    attraction() {
      this.setData({ coverFailed: false })
    }
  },

  methods: {
    onCoverError() {
      this.setData({ coverFailed: true })
    },

    onTap() {
      const attraction = this.data.attraction
      if (!attraction) {
        return
      }
      this.triggerEvent('select', {
        id: attraction.id,
        attraction
      })
    },

    onPlanTap() {
      const attraction = this.data.attraction
      if (!attraction) {
        return
      }
      this.triggerEvent('plan', {
        id: attraction.id,
        attraction,
        closed: Number(attraction.status) === 0,
        already: this.data.inPlan
      })
    }
  }
})
