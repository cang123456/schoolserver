<template>
  <div class="page">
    <div class="panel">
      <div class="filter-bar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索学号 / 姓名 / 用户名"
          clearable
          :prefix-icon="Search"
          @keyup.enter="handleSearch"
        />
        <el-select v-model="query.buildingId" placeholder="全部楼栋" filterable clearable>
          <el-option v-for="b in buildings" :key="b.id" :label="b.buildingName" :value="b.id" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable>
          <el-option label="有效" :value="0" />
          <el-option label="已释放" :value="1" />
          <el-option label="已作废" :value="2" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">分配记录</div>
        <span class="text-muted">共 {{ total }} 条记录</span>
      </div>

      <el-table v-loading="loading" :data="list" row-key="id" stripe>
        <el-table-column prop="studentNo" label="学号" width="130" />
        <el-table-column prop="realName" label="姓名" width="100" />
        <el-table-column prop="className" label="班级" min-width="140" show-overflow-tooltip />
        <el-table-column prop="buildingName" label="楼栋" min-width="120" show-overflow-tooltip />
        <el-table-column prop="floorNo" label="楼层" width="70" align="center" />
        <el-table-column prop="roomNo" label="房间" width="90" />
        <el-table-column prop="bedNo" label="床位" width="80" />
        <el-table-column prop="sessionName" label="批次" min-width="150" show-overflow-tooltip />
        <el-table-column prop="assignedTime" label="分配时间" width="170" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="ASSIGN_STATUS_MAP[row.status]?.type || 'info'" effect="light">
              {{ row.statusText || ASSIGN_STATUS_MAP[row.status]?.text || '-' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="释放时间" width="170">
          <template #default="{ row }">{{ row.releaseTime || '-' }}</template>
        </el-table-column>
        <el-table-column label="释放原因" min-width="170" show-overflow-tooltip>
          <template #default="{ row }">{{ row.releaseReason || '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right" align="center">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 0"
              v-permi="'dorm:assignment:release'"
              link
              type="danger"
              @click="handleRelease(row)"
            >
              释放
            </el-button>
            <span v-else class="text-muted">-</span>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :total="total"
          :page-sizes="[10, 20, 50, 100]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="handleSizeChange"
          @current-change="loadData"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh } from '@element-plus/icons-vue'
import { getDormBuildings, getDormAssignments, releaseDormAssignment } from '@/api/dorm'

const ASSIGN_STATUS_MAP = {
  0: { text: '有效', type: 'success' },
  1: { text: '已释放', type: 'info' },
  2: { text: '已作废', type: 'danger' }
}

const loading = ref(false)
const list = ref([])
const total = ref(0)
const buildings = ref([])

const query = reactive({
  page: 1,
  size: 10,
  keyword: '',
  buildingId: null,
  status: null
})

const loadBuildings = async () => {
  try {
    buildings.value = (await getDormBuildings()) || []
  } catch (e) {
    // 错误提示由拦截器统一处理
  }
}

const loadData = async () => {
  loading.value = true
  try {
    const params = {
      page: query.page,
      size: query.size,
      keyword: query.keyword.trim() || undefined,
      buildingId: query.buildingId || undefined,
      status:
        query.status === '' || query.status === null || query.status === undefined
          ? undefined
          : query.status
    }
    const res = await getDormAssignments(params)
    list.value = res?.records || []
    total.value = res?.total || 0
  } catch (e) {
    // 错误提示由拦截器统一处理
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  query.page = 1
  loadData()
}

const handleReset = () => {
  query.keyword = ''
  query.buildingId = null
  query.status = null
  query.page = 1
  loadData()
}

const handleSizeChange = () => {
  query.page = 1
  loadData()
}

const handleRelease = async (row) => {
  let reason = ''
  try {
    const { value } = await ElMessageBox.prompt(
      `确定释放学生「${row.realName}（${row.studentNo}）」的宿舍分配吗？请填写释放原因：`,
      '释放分配',
      {
        confirmButtonText: '确定释放',
        cancelButtonText: '取消',
        type: 'warning',
        inputType: 'textarea',
        inputPlaceholder: '请输入释放原因（必填，不超过 200 字）',
        closeOnClickModal: false,
        inputValidator: (val) => {
          const text = (val || '').trim()
          if (!text) return '请填写释放原因'
          if (text.length > 200) return '释放原因不能超过 200 个字符'
          return true
        }
      }
    )
    reason = (value || '').trim()
  } catch (e) {
    return
  }
  try {
    await releaseDormAssignment(row.id, reason)
    ElMessage.success('释放成功')
    if (list.value.length === 1 && query.page > 1) {
      query.page -= 1
    }
    loadData()
  } catch (e) {
    // 错误提示由拦截器统一处理
  }
}

onMounted(() => {
  loadBuildings()
  loadData()
})
</script>
