import { ElMessage, ElMessageBox } from 'element-plus'

/**
 * 统一确认对话框与提示。危险操作必须先确认，不做“静默成功”。
 */
export async function confirmAction(message, title = '请确认') {
  try {
    await ElMessageBox.confirm(message, title, {
      type: 'warning',
      confirmButtonText: '确认',
      cancelButtonText: '取消',
      closeOnClickModal: false
    })
    return true
  } catch (error) {
    return false
  }
}

export function confirmDelete(targetName) {
  return confirmAction(`确定删除“${targetName || '该记录'}”吗？删除后不可恢复。`, '删除确认')
}

export function showSuccess(message) {
  ElMessage.success(message)
}

export function showError(error, fallback = '操作失败') {
  const message = error && error.message ? error.message : fallback
  ElMessage.error(message)
}
