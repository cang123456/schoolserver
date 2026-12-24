<template>
  <div class="page">
    <div class="panel">
      <div class="filter-bar">
        <el-select v-model="query.type" placeholder="全部类型" clearable @change="handleSearch">
          <el-option
            v-for="item in typeOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
        <el-select v-model="query.isRead" placeholder="全部状态" clearable @change="handleSearch">
          <el-option label="未读" :value="0" />
          <el-option label="已读" :value="1" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        <div class="spacer"></div>
        <el-button :icon="Check" :disabled="unread === 0" @click="handleReadAll">全部已读</el-button>
        <el-tag :type="unread > 0 ? 'warning' : 'info'" effect="plain">
          未读 {{ unread }} 条
        </el-tag>
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">我的消息</div>
        <span class="text-muted">共 {{ total }} 条</span>
      </div>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column label="类型" width="110">
          <template #default="{ row }">
            <dict-tag :options="typeOptions" :value="row.type" />
          </template>
        </el-table-column>
        <el-table-column prop="content" label="内容" min-width="280" show-overflow-tooltip />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.isRead === 1 ? 'info' : 'warning'" effect="light">
              {{ row.isRead === 1 ? '已读' : '未读' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="接收时间" width="170" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.isRead !== 1" link type="primary" @click="handleRead(row)">
              标记已读
            </el-button>
            <el-button link type="primary" @click="openView(row)">查看</el-button>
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

    <el-dialog v-model="detail.visible" :title="detail.row?.title || '消息详情'" width="620px" destroy-on-close>
      <div v-if="detail.row" class="msg-wrap">
        <div class="msg-meta">
          <dict-tag :options="typeOptions" :value="detail.row.type" />
          <span class="text-muted">{{ detail.row.createTime }}</span>
        </div>
        <div class="msg-content">{{ detail.row.content || '暂无内容' }}</div>
      </div>
      <template #footer>
        <el-button type="primary" @click="detail.visible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Refresh, Check } from '@element-plus/icons-vue'
import { getMessagePage, readMessage, readAllMessages, getUnreadCount } from '@/api/message'
import DictTag from '@/components/DictTag.vue'
import { useDict } from '@/composables/useDict'

const { options: typeOptions } = useDict('message_type')

const loading = ref(false)
const list = ref([])
const total = ref(0)
const unread = ref(0)
const detail = reactive({ visible: false, row: null })

const query = reactive({ type: '', isRead: null, page: 1, size: 10 })

const loadData = async () => {
  loading.value = true
  try {
    const res = await getMessagePage({
      page: query.page,
      size: query.size,
      type: query.type || undefined,
      isRead: query.isRead === null || query.isRead === '' ? undefined : query.isRead
    })
    list.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

const loadUnread = async () => {
  const res = await getUnreadCount()
  // 后端返回 { count: N }
  unread.value = typeof res === 'number' ? res : res?.count || 0
}

const loadAll = () => {
  loadData()
  loadUnread()
}

const handleSearch = () => {
  query.page = 1
  loadData()
}

const handleReset = () => {
  query.type = ''
  query.isRead = null
  query.page = 1
  loadData()
}

/** 标记已读：成功后刷新列表与未读数 */
const handleRead = async (row) => {
  await readMessage(row.id)
  ElMessage.success('已标记为已读')
  loadAll()
}

/** 全部标记已读 */
const handleReadAll = async () => {
  const res = await readAllMessages()
  ElMessage.success(`已将 ${res?.updated ?? 0} 条消息标记为已读`)
  loadAll()
}

/** 查看详情：未读时自动标记已读 */
const openView = async (row) => {
  detail.row = row
  detail.visible = true
  if (row.isRead !== 1) {
    await readMessage(row.id)
    row.isRead = 1
    loadUnread()
  }
}

onMounted(loadAll)
</script>

<style scoped lang="scss">
.spacer {
  flex: 1;
}

.msg-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 12px;
  padding-bottom: 14px;
  border-bottom: 1px dashed var(--line);
  margin-bottom: 14px;
}

.msg-content {
  max-height: 380px;
  overflow: auto;
  font-size: 14px;
  line-height: 2;
  color: var(--text-1);
  white-space: pre-wrap;
  word-break: break-word;
}
</style>