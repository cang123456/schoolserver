<template>
  <div class="page">
    <div class="panel">
      <div class="filter-bar">
        <el-input
          v-model="query.title"
          placeholder="搜索模块标题"
          :prefix-icon="Search"
          clearable
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-input
          v-model="query.operName"
          placeholder="搜索操作人"
          clearable
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select v-model="query.status" placeholder="全部状态" clearable @change="handleSearch">
          <el-option label="成功" :value="1" />
          <el-option label="失败" :value="0" />
        </el-select>
        <el-select
          v-model="query.businessType"
          placeholder="全部业务类型"
          clearable
          @change="handleSearch"
        >
          <el-option
            v-for="item in businessTypes"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">操作日志</div>
        <span class="text-muted">共 {{ total }} 条</span>
      </div>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="title" label="模块标题" min-width="140" />
        <el-table-column label="业务类型" width="110">
          <template #default="{ row }">
            <el-tag :type="businessTag(row.businessType)" effect="light">
              {{ businessText(row.businessType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="operName" label="操作人" width="110" />
        <el-table-column prop="requestMethod" label="请求方式" width="100" align="center" />
        <el-table-column prop="operUrl" label="请求URL" min-width="200" show-overflow-tooltip />
        <el-table-column prop="operIp" label="操作IP" width="130" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" effect="light">
              {{ row.status === 1 ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="耗时" width="100" align="center">
          <template #default="{ row }">{{ row.costTime != null ? `${row.costTime} ms` : '—' }}</template>
        </el-table-column>
        <el-table-column prop="createTime" label="操作时间" width="170" />
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
          </template>
        </el-table-column>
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

    <el-dialog v-model="detail.visible" title="操作日志详情" width="720px" destroy-on-close>
      <div v-if="detail.row" class="detail-wrap">
        <div class="detail-item">
          <div class="detail-label">方法名称（method）</div>
          <pre class="detail-pre">{{ detail.row.method || '—' }}</pre>
        </div>
        <div class="detail-item">
          <div class="detail-label">请求参数（operParam）</div>
          <pre class="detail-pre">{{ detail.row.operParam || '—' }}</pre>
        </div>
        <div class="detail-item">
          <div class="detail-label">返回结果（jsonResult）</div>
          <pre class="detail-pre">{{ detail.row.jsonResult || '—' }}</pre>
        </div>
        <div class="detail-item">
          <div class="detail-label">错误信息（errorMsg）</div>
          <pre class="detail-pre">{{ detail.row.errorMsg || '—' }}</pre>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'
import { getOperLogList } from '@/api/system'

/** 业务类型静态选项，与后端 BusinessType 枚举保持一致 */
const businessTypes = [
  { label: '新增', value: 'INSERT' },
  { label: '修改', value: 'UPDATE' },
  { label: '删除', value: 'DELETE' },
  { label: '导入', value: 'IMPORT' },
  { label: '导出', value: 'EXPORT' },
  { label: '其它', value: 'OTHER' }
]

const businessText = (type) => businessTypes.find((item) => item.value === type)?.label || type || '—'
const businessTag = (type) => {
  if (type === 'INSERT') return 'success'
  if (type === 'UPDATE') return 'primary'
  if (type === 'DELETE') return 'danger'
  return 'info'
}

const loading = ref(false)
const list = ref([])
const total = ref(0)

const query = reactive({
  title: '',
  operName: '',
  status: null,
  businessType: '',
  page: 1,
  size: 10
})

const detail = reactive({ visible: false, row: null })

/** 只提交有值的筛选条件 */
const buildParams = () => {
  const params = { page: query.page, size: query.size }
  if (query.title) params.title = query.title
  if (query.operName) params.operName = query.operName
  if (query.status !== null && query.status !== '') params.status = query.status
  if (query.businessType) params.businessType = query.businessType
  return params
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getOperLogList(buildParams())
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
  query.title = ''
  query.operName = ''
  query.status = null
  query.businessType = ''
  query.page = 1
  loadData()
}

const openDetail = (row) => {
  detail.row = row
  detail.visible = true
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.spacer {
  flex: 1;
}

.detail-wrap {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.detail-label {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-2);
  margin-bottom: 6px;
}

.detail-pre {
  margin: 0;
  padding: 10px 12px;
  max-height: 160px;
  overflow: auto;
  background: #f6fbf7;
  border: 1px solid var(--line);
  border-radius: 8px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--text-1);
  white-space: pre-wrap;
  word-break: break-all;
}
</style>