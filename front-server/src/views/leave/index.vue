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
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        <div class="spacer"></div>
        <el-tag type="warning" effect="plain">待审批 {{ pendingCount }} 条</el-tag>
      </div>
    </div>

    <div class="panel">
      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="待审批" name="PENDING" />
        <el-tab-pane label="已通过" name="APPROVED" />
        <el-tab-pane label="已拒绝" name="REJECTED" />
        <el-tab-pane label="已撤销" name="CANCELLED" />
        <el-tab-pane label="全部" name="ALL" />
      </el-tabs>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="学生" min-width="140">
          <template #default="{ row }">
            <div class="stu-cell">
              <span class="stu-name">{{ row.studentName }}</span>
              <span class="stu-no">{{ row.studentNo }} · {{ row.className }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="leaveType" label="类型" width="90" />
        <el-table-column label="请假时间" min-width="200">
          <template #default="{ row }">{{ (row.startTime || '').slice(0, 16) }} ~ {{ (row.endTime || '').slice(0, 16) }}</template>
        </el-table-column>
        <el-table-column prop="days" label="天数" width="80" align="center" />
        <el-table-column prop="reason" label="原因" min-width="220" show-overflow-tooltip />
        <el-table-column label="附件" width="90" align="center">
          <template #default="{ row }">
            <el-link v-if="row.attachment" type="primary" :href="fileUrl(row.attachment)" target="_blank">
              查看
            </el-link>
            <span v-else class="text-muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <dict-tag :options="leaveStatusOptions" :value="row.status" />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="申请时间" width="150" />
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            <el-button
              v-if="row.status === 'PENDING'"
              v-permi="'attendance:leave:approve'"
              link
              type="success"
              @click="openApprove(row)"
            >
              审批
            </el-button>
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

    <!-- 详情抽屉 -->
    <el-drawer v-model="detail.visible" title="请假申请详情" size="480px">
      <template v-if="detail.row">
        <div class="detail-head">
          <el-avatar :size="46" class="detail-avatar">{{ detail.row.studentName.slice(0, 1) }}</el-avatar>
          <div>
            <div class="detail-name">{{ detail.row.studentName }}</div>
            <div class="detail-sub">{{ detail.row.studentNo }} · {{ detail.row.className }}</div>
          </div>
          <dict-tag
            class="detail-status"
            :options="leaveStatusOptions"
            :value="detail.row.status"
          />
        </div>

        <el-descriptions :column="1" border class="detail-desc">
          <el-descriptions-item label="请假类型">{{ detail.row.leaveType }}</el-descriptions-item>
          <el-descriptions-item label="开始时间">{{ detail.row.startTime }}</el-descriptions-item>
          <el-descriptions-item label="结束时间">{{ detail.row.endTime }}</el-descriptions-item>
          <el-descriptions-item label="请假天数">{{ detail.row.days }} 天</el-descriptions-item>
          <el-descriptions-item label="申请时间">{{ detail.row.createTime }}</el-descriptions-item>
          <el-descriptions-item label="请假原因">{{ detail.row.reason }}</el-descriptions-item>
          <el-descriptions-item label="佐证材料">
            <el-link v-if="detail.row.attachment" type="primary" :href="fileUrl(detail.row.attachment)" target="_blank">
              查看附件
            </el-link>
            <span v-else class="text-muted">未上传</span>
          </el-descriptions-item>
          <el-descriptions-item v-if="detail.row.approveRemark" label="审批/撤销意见">
            {{ detail.row.approveRemark }}
          </el-descriptions-item>
        </el-descriptions>

        <div v-if="detail.row.status === 'PENDING'" class="drawer-footer">
          <el-button v-permi="'attendance:leave:approve'" type="primary" @click="openApprove(detail.row)">
            前往审批
          </el-button>
        </div>
      </template>
    </el-drawer>

    <!-- 审批对话框 -->
    <el-dialog v-model="approve.visible" title="请假审批" width="480px" destroy-on-close>
      <div v-if="approve.row" class="approve-tip">
        学生：{{ approve.row.studentName }} · {{ approve.row.leaveType }} · {{ approve.row.days }} 天（{{
          (approve.row.startTime || '').slice(0, 16)
        }} ~ {{ (approve.row.endTime || '').slice(0, 16) }}）
      </div>
      <el-form ref="approveFormRef" :model="approveForm" :rules="approveRules" label-width="88px">
        <el-form-item label="审批结果" prop="status">
          <el-radio-group v-model="approveForm.status">
            <el-radio value="APPROVED">通过</el-radio>
            <el-radio value="REJECTED">驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审批意见" prop="approveRemark">
          <el-input
            v-model="approveForm.approveRemark"
            type="textarea"
            :rows="4"
            maxlength="200"
            show-word-limit
            placeholder="请填写审批意见"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="approve.visible = false">取消</el-button>
        <el-button type="primary" :loading="approve.loading" @click="handleApprove">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Refresh } from '@element-plus/icons-vue'
import { getLeaveList, approveLeave } from '@/api/leave'
import DictTag from '@/components/DictTag.vue'
import { useDict } from '@/composables/useDict'
import { LEAVE_STATUS_MAP } from '@/utils'

// 请假状态取字典表，避免与后端枚举不一致
const { options: leaveStatusOptions } = useDict('leave_status')

/** 附件相对地址 + 接口前缀，拼成可直接打开的地址 */
const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api'
const fileUrl = (path) => (path ? `${API_BASE}${path}` : '')

const loading = ref(false)
const list = ref([])
const total = ref(0)
const pendingCount = ref(0)
const activeTab = ref('PENDING')

const query = reactive({ keyword: '', page: 1, size: 10 })

const detail = reactive({ visible: false, row: null })
const approve = reactive({ visible: false, row: null, loading: false })
const approveFormRef = ref(null)
const approveForm = reactive({ status: 'APPROVED', approveRemark: '' })

const approveRules = {
  status: [{ required: true, message: '请选择审批结果', trigger: 'change' }],
  approveRemark: [
    {
      validator: (rule, value, callback) => {
        if (approveForm.status === 'REJECTED' && !String(value || '').trim()) {
          callback(new Error('驳回时必须填写审批意见'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getLeaveList({
      keyword: query.keyword,
      status: activeTab.value === 'ALL' ? '' : activeTab.value,
      page: query.page,
      size: query.size
    })
    list.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

const loadPendingCount = async () => {
  const res = await getLeaveList({ status: 'PENDING', page: 1, size: 1 })
  pendingCount.value = res.total
}

const handleSearch = () => {
  query.page = 1
  loadData()
}

const handleReset = () => {
  query.keyword = ''
  query.page = 1
  loadData()
}

const handleTabChange = () => {
  query.page = 1
  loadData()
}

const openDetail = (row) => {
  detail.row = row
  detail.visible = true
}

const openApprove = (row) => {
  approve.row = row
  approveForm.status = 'APPROVED'
  approveForm.approveRemark = '情况属实，同意请假'
  approve.visible = true
  detail.visible = false
}

const handleApprove = async () => {
  try {
    await approveFormRef.value.validate()
  } catch (e) {
    return
  }
  approve.loading = true
  try {
    await approveLeave(approve.row.id, {
      status: approveForm.status,
      approveRemark: approveForm.approveRemark
    })
    ElMessage.success(approveForm.status === 'APPROVED' ? '已通过该请假申请' : '已驳回该请假申请')
    approve.visible = false
    await Promise.all([loadData(), loadPendingCount()])
  } finally {
    approve.loading = false
  }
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

.detail-head {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-bottom: 18px;
  border-bottom: 1px solid var(--line);
  margin-bottom: 18px;
}

.detail-avatar {
  background: linear-gradient(135deg, #3aac6e, #63c48f);
  color: #fff;
}

.detail-name {
  font-size: 16px;
  font-weight: 600;
}

.detail-sub {
  font-size: 12px;
  color: var(--text-3);
  margin-top: 4px;
}

.detail-status {
  margin-left: auto;
}

.detail-desc {
  margin-bottom: 20px;
}

.drawer-footer {
  margin-top: 24px;
  text-align: right;
}

.approve-tip {
  background: var(--brand-light);
  color: var(--text-2);
  font-size: 13px;
  padding: 10px 12px;
  border-radius: 8px;
  margin-bottom: 18px;
  line-height: 1.6;
}
</style>