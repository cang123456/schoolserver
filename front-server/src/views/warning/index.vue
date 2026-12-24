<template>
  <div class="page">
    <div class="panel">
      <div class="filter-bar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索学生姓名 / 学号"
          :prefix-icon="Search"
          clearable
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select v-model="query.level" placeholder="全部等级" clearable @change="handleSearch">
          <el-option label="高风险" value="HIGH" />
          <el-option label="中风险" value="MEDIUM" />
          <el-option label="低风险" value="LOW" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable @change="handleSearch">
          <el-option label="待处理" value="PENDING" />
          <el-option label="已处理" value="HANDLED" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        <div class="spacer"></div>
        <el-button
          v-permi="'warning:generate'"
          :icon="MagicStick"
          :loading="generating"
          @click="handleGenerate"
        >
          生成预警
        </el-button>
        <el-button :icon="Download" @click="handleExport">导出</el-button>
        <el-tag type="warning" effect="plain">待处理 {{ pendingCount }} 条</el-tag>
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">学业预警列表</div>
        <span class="text-muted">共 {{ total }} 条</span>
      </div>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="学生" min-width="140">
          <template #default="{ row }">
            <div class="stu-cell">
              <span class="stu-name">{{ row.studentName }}</span>
              <span class="stu-no">{{ row.studentNo }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="className" label="班级" min-width="130" />
        <el-table-column prop="warningType" label="预警类型" width="110" />
        <el-table-column label="预警等级" width="110">
          <template #default="{ row }">
            <dict-tag :options="warningLevelOptions" :value="row.level" />
          </template>
        </el-table-column>
        <el-table-column prop="content" label="预警原因" min-width="260" show-overflow-tooltip />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <dict-tag :options="warningStatusOptions" :value="row.status" />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="生成时间" width="150" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'PENDING'"
              v-permi="'warning:handle'"
              link
              type="primary"
              @click="openHandle(row)"
            >
              处理
            </el-button>
            <el-button v-else link type="primary" @click="openHandle(row)">查看</el-button>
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

    <el-dialog
      v-model="handle.visible"
      :title="handle.row?.status === 'PENDING' ? '处理学业预警' : '预警详情'"
      width="520px"
      destroy-on-close
    >
      <template v-if="handle.row">
        <el-descriptions :column="1" border class="desc">
          <el-descriptions-item label="学生">
            {{ handle.row.studentName }}（{{ handle.row.studentNo }}）
          </el-descriptions-item>
          <el-descriptions-item label="班级">{{ handle.row.className }}</el-descriptions-item>
          <el-descriptions-item label="预警等级">
            <el-tag :type="warningTagType(handle.row.level)" effect="light" size="small">
              {{ warningLabel(handle.row.level) }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="预警原因">{{ handle.row.content }}</el-descriptions-item>
          <el-descriptions-item label="生成时间">{{ handle.row.createTime }}</el-descriptions-item>
        </el-descriptions>

        <el-form
          v-if="handle.row.status === 'PENDING'"
          ref="handleFormRef"
          :model="handleForm"
          :rules="handleRules"
          label-width="88px"
          class="handle-form"
        >
          <el-form-item label="处理意见" prop="handleRemark">
            <el-input
              v-model="handleForm.handleRemark"
              type="textarea"
              :rows="4"
              maxlength="200"
              show-word-limit
              placeholder="请填写约谈情况、帮扶措施等处理意见"
            />
          </el-form-item>
        </el-form>
      </template>
      <template #footer>
        <el-button @click="handle.visible = false">关闭</el-button>
        <el-button
          v-if="handle.row?.status === 'PENDING'"
          type="primary"
          :loading="handle.loading"
          @click="submitHandle"
        >
          提交处理
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Refresh, MagicStick, Download } from '@element-plus/icons-vue'
import { getWarningList, handleWarning, generateWarning } from '@/api/warning'
import { exportWarnings } from '@/api/excel'
import DictTag from '@/components/DictTag.vue'
import { useDict } from '@/composables/useDict'
import { WARNING_LEVEL_MAP, WARNING_STATUS_MAP } from '@/utils'

// 预警等级与状态统一取字典表
const { options: warningLevelOptions, label: warningLabel, tagType: warningTagType } = useDict('warning_level')
const { options: warningStatusOptions } = useDict('warning_status')

const loading = ref(false)
const generating = ref(false)
const list = ref([])
const total = ref(0)
const pendingCount = ref(0)

const query = reactive({ keyword: '', level: '', status: '', page: 1, size: 10 })

const handle = reactive({ visible: false, row: null, loading: false })
const handleFormRef = ref(null)
const handleForm = reactive({ handleRemark: '' })
const handleRules = {
  handleRemark: [{ required: true, message: '请填写处理意见', trigger: 'blur' }]
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getWarningList({ ...query })
    list.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

const loadPendingCount = async () => {
  const res = await getWarningList({ status: 'PENDING', page: 1, size: 1 })
  pendingCount.value = res.total
}

const handleSearch = () => {
  query.page = 1
  loadData()
}

const handleReset = () => {
  query.keyword = ''
  query.level = ''
  query.status = ''
  query.page = 1
  loadData()
}

/** 按考勤与成绩规则即时生成预警（后端每日也会定时执行） */
const handleGenerate = async () => {
  generating.value = true
  try {
    const res = await generateWarning()
    ElMessage.success(`本次新增 ${res.total} 条预警（考勤 ${res.attendance} 条，成绩 ${res.grade} 条）`)
    query.page = 1
    await Promise.all([loadData(), loadPendingCount()])
  } finally {
    generating.value = false
  }
}

const openHandle = (row) => {
  handle.row = row
  handleForm.handleRemark = ''
  handle.visible = true
}

const submitHandle = async () => {
  try {
    await handleFormRef.value.validate()
  } catch (e) {
    return
  }
  handle.loading = true
  try {
    await handleWarning(handle.row.id, { handleRemark: handleForm.handleRemark })
    ElMessage.success('预警已处理')
    handle.visible = false
    await Promise.all([loadData(), loadPendingCount()])
  } finally {
    handle.loading = false
  }
}

const handleExport = () => {
  exportWarnings({ keyword: query.keyword, level: query.level, status: query.status })
}

onMounted(() => {
  loadData()
  loadPendingCount()
})
</script>

<style scoped lang="scss">
.spacer {
  flex: 1;
}

.stu-cell {
  display: flex;
  flex-direction: column;
  line-height: 1.5;
}

.stu-name {
  font-weight: 500;
}

.stu-no {
  font-size: 12px;
  color: var(--text-3);
}

.desc {
  margin-bottom: 18px;
}
</style>