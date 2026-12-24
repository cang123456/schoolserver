<template>
  <div class="page">
    <div class="panel">
      <div class="filter-bar">
        <el-input
          v-model="query.username"
          placeholder="搜索登录账号"
          :prefix-icon="Search"
          clearable
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select v-model="query.status" placeholder="全部状态" clearable @change="handleSearch">
          <el-option label="成功" :value="1" />
          <el-option label="失败" :value="0" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">登录日志</div>
        <span class="text-muted">共 {{ total }} 条</span>
      </div>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="username" label="登录账号" width="150" />
        <el-table-column prop="ip" label="登录IP" width="150" />
        <el-table-column prop="browser" label="浏览器 / 客户端" min-width="200" show-overflow-tooltip />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" effect="light">
              {{ row.status === 1 ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="msg" label="提示信息" min-width="200" show-overflow-tooltip />
        <el-table-column prop="loginTime" label="登录时间" width="170" />
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="loadData"
          @current-change="loadData"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'
import { getLoginLogList } from '@/api/system'

const loading = ref(false)
const list = ref([])
const total = ref(0)

const query = reactive({
  username: '',
  status: null,
  page: 1,
  size: 10
})

/** 只提交有值的筛选条件 */
const buildParams = () => {
  const params = { page: query.page, size: query.size }
  if (query.username) params.username = query.username
  if (query.status !== null && query.status !== '') params.status = query.status
  return params
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getLoginLogList(buildParams())
    list.value = res.records || []
    total.value = res.total || 0
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  query.page = 1
  loadData()
}

const handleReset = () => {
  query.username = ''
  query.status = null
  query.page = 1
  loadData()
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.spacer {
  flex: 1;
}
</style>