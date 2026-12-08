import { computed, reactive } from 'vue'

const MAX_PAGE_SIZE = 100

/**
 * 管理端列表统一分页口径：pageNum 从 1 开始，pageSize 上限 100。
 * 业务查询参数统一通过 buildQuery 合并，避免各页面自行拼装。
 */
export function usePagination(options = {}) {
  const initialPageSize = Math.min(Math.max(Number(options.pageSize) || 20, 1), MAX_PAGE_SIZE)
  const pagination = reactive({
    pageNum: 1,
    pageSize: initialPageSize,
    total: 0
  })

  const pageCount = computed(() => (
    pagination.total > 0 ? Math.ceil(pagination.total / pagination.pageSize) : 0
  ))

  function reset() {
    pagination.pageNum = 1
  }

  function setTotal(total) {
    pagination.total = Number(total) > 0 ? Number(total) : 0
  }

  function buildQuery(extra = {}) {
    return {
      ...extra,
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize
    }
  }

  return {
    pagination,
    pageCount,
    reset,
    setTotal,
    buildQuery
  }
}

export default usePagination
