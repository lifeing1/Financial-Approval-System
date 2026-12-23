import { ref } from 'vue'

export function usePagedList(fetchPage, filters = () => ({})) {
  const loading = ref(false)
  const tableData = ref([])
  const pagination = ref({
    page: 1, pageSize: 10, itemCount: 0, showSizePicker: true, pageSizes: [10, 20, 50]
  })
  let latest = 0

  async function loadData() {
    const requestId = ++latest
    const { page, pageSize } = pagination.value
    loading.value = true
    try {
      const { data } = await fetchPage({ current: page, size: pageSize, ...filters() })
      if (requestId !== latest) return
      const last = Math.max(1, Math.ceil(data.total / pageSize))
      if (page > last) return handlePageChange(last)
      tableData.value = data.records
      pagination.value.itemCount = data.total
    } catch (error) {
      if (requestId !== latest) return
      tableData.value = []
      pagination.value.itemCount = 0
      console.error('加载列表失败', error)
    } finally {
      if (requestId === latest) loading.value = false
    }
  }

  function handlePageChange(page) {
    pagination.value.page = page
    return loadData()
  }

  function handleSizeChange(size) {
    pagination.value.pageSize = size
    return handlePageChange(1)
  }

  return { loading, tableData, pagination, loadData, handlePageChange, handleSizeChange }
}
