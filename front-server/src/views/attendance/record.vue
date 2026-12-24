<template>
  <div class="page">
    <div class="panel">
      <div class="filter-bar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索学生 / 学号 / 课程"
          :prefix-icon="Search"
          clearable
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select v-model="query.status" placeholder="全部状态" clearable @change="handleSearch">
          <el-option v-for="(item, key) in ATTENDANCE_STATUS_MAP" :key="key" :label="item.text" :value="key" />
        </el-select>
        <el-select v-model="query.courseId" placeholder="全部课程" clearable @change="handleSearch">
          <el-option v-for="c in courseOptions" :key="c.id" :label="c.courseName" :value="c.id" />
        </el-select>
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
          @change="handleSearch"
        />
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
      </div>
      <div class="toolbar">
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增记录</el-button>
        <el-button :icon="Download" :loading="exporting" @click="handleExport">导出 Excel</el-button>
        <span class="text-muted">共 {{ total }} 条考勤记录</span>
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">考勤记录</div>
      </div>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="学生" min-width="150">
          <template #default="{ row }">
            <div class="stu-cell">
              <span class="stu-name">{{ row.studentName }}</span>
              <span class="stu-no">{{ row.studentNo }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="courseName" label="课程" min-width="150" show-overflow-tooltip />
        <el-table-column prop="attendDate" label="日期" width="120" />
        <el-table-column label="签到时间" width="110">
          <template #default="{ row }">{{ (row.checkTime || '').slice(11) || '—' }}</template>
        </el-table-column>
        <el-table-column label="类型" width="110">
          <template #default="{ row }">{{ checkTypeLabel(row.checkType) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <dict-tag :options="attendanceStatusOptions" :value="row.status" />
          </template>
        </el-table-column>
        <el-table-column prop="location" label="打卡地点" min-width="200" show-overflow-tooltip />
        <el-table-column label="人脸照片" width="100" align="center">
          <template #default="{ row }">
            <el-image
              v-if="row.photoUrl"
              :src="fileUrl(row.photoUrl)"
              :preview-src-list="[fileUrl(row.photoUrl)]"
              preview-teleported
              fit="cover"
              class="face-thumb"
            />
            <span v-else class="text-muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="人脸分数" width="100" align="center">
          <template #default="{ row }">
            <span v-if="row.faceScore !== null && row.faceScore !== undefined" class="face-score" :class="scoreClass(row.faceScore)">
              {{ Number(row.faceScore).toFixed(1) }}
            </span>
            <span v-else class="text-muted">—</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="Edit" @click="openDialog(row)">编辑</el-button>
            <el-button link type="danger" :icon="Delete" @click="handleDelete(row)">删除</el-button>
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

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px">
        <el-form-item label="学生" prop="studentId">
          <el-select v-model="form.studentId" placeholder="请选择学生" style="width: 100%" filterable>
            <el-option
              v-for="s in studentOptions"
              :key="s.id"
              :label="`${s.realName}（${s.studentNo}）`"
              :value="s.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="课程" prop="courseId">
          <el-select v-model="form.courseId" placeholder="请选择课程" style="width: 100%" filterable>
            <el-option v-for="c in courseOptions" :key="c.id" :label="c.courseName" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="日期" prop="attendDate">
              <el-date-picker
                v-model="form.attendDate"
                type="date"
                value-format="YYYY-MM-DD"
                placeholder="选择日期"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="签到时间" prop="checkTime">
              <el-time-select
                v-model="form.checkTime"
                start="07:00"
                step="00:05"
                end="21:00"
                placeholder="选择时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="打卡类型" prop="checkType">
              <el-select v-model="form.checkType" style="width: 100%">
                <el-option v-for="(text, key) in CHECK_TYPE_MAP" :key="key" :label="text" :value="key" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-select v-model="form.status" style="width: 100%">
                <el-option
                  v-for="(item, key) in ATTENDANCE_STATUS_MAP"
                  :key="key"
                  :label="item.text"
                  :value="key"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="dialog.loading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus, Edit, Delete, Download } from '@element-plus/icons-vue'
import {
  getAttendanceRecords,
  createAttendanceRecord,
  updateAttendanceRecord,
  deleteAttendanceRecord
} from '@/api/attendance'
import { getCourseList } from '@/api/course'
import { getStudentList } from '@/api/student'
import { exportAttendance } from '@/api/excel'
import DictTag from '@/components/DictTag.vue'
import { useDict } from '@/composables/useDict'
import { ATTENDANCE_STATUS_MAP, CHECK_TYPE_MAP, formatDate } from '@/utils'

// 字典驱动的考勤状态与打卡类型，替代前端手写映射
const { options: attendanceStatusOptions } = useDict('attendance_status')
const { label: checkTypeLabel } = useDict('check_type')

const loading = ref(false)
const exporting = ref(false)

// 上传文件通过后端 /files/** 暴露，需拼上服务地址才能被 <el-image> 直接访问
const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api'
const fileUrl = (path) => (path ? `${API_BASE}${path}` : '')
// 相似度百分制着色：>=85 绿 / 70-85 橙 / <70 红
const scoreClass = (score) => (score >= 85 ? 'is-good' : score >= 70 ? 'is-mid' : 'is-low')
const list = ref([])
const total = ref(0)
const courseOptions = ref([])
const studentOptions = ref([])
const dateRange = ref([])

const query = reactive({
  keyword: '',
  status: '',
  courseId: null,
  startDate: '',
  endDate: '',
  page: 1,
  size: 10
})

const formRef = ref(null)
const dialog = reactive({ visible: false, title: '新增考勤记录', loading: false })
const createDefault = () => ({
  id: null,
  studentId: null,
  courseId: null,
  attendDate: formatDate(new Date()),
  checkTime: '08:00',
  checkType: 'IN',
  status: 'NORMAL',
  location: '',
  device: '',
  remark: ''
})
const form = reactive(createDefault())

const rules = {
  studentId: [{ required: true, message: '请选择学生', trigger: 'change' }],
  courseId: [{ required: true, message: '请选择课程', trigger: 'change' }],
  attendDate: [{ required: true, message: '请选择日期', trigger: 'change' }],
  checkType: [{ required: true, message: '请选择打卡类型', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

const buildParams = () => ({
  keyword: query.keyword,
  status: query.status,
  courseId: query.courseId,
  startDate: dateRange.value?.[0] || '',
  endDate: dateRange.value?.[1] || ''
})

const loadData = async () => {
  loading.value = true
  try {
    const res = await getAttendanceRecords({ ...buildParams(), page: query.page, size: query.size })
    list.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

const loadOptions = async () => {
  const [courses, students] = await Promise.all([
    getCourseList({ page: 1, size: 100 }),
    getStudentList({ page: 1, size: 100 })
  ])
  courseOptions.value = courses.records
  studentOptions.value = students.records
}

const handleSearch = () => {
  query.page = 1
  loadData()
}

const handleReset = () => {
  query.keyword = ''
  query.status = ''
  query.courseId = null
  dateRange.value = []
  query.page = 1
  loadData()
}

const openDialog = (row) => {
  Object.assign(form, createDefault())
  dialog.title = row ? '编辑考勤记录' : '新增考勤记录'
  if (row) {
    Object.assign(form, {
      id: row.id,
      studentId: row.studentId,
      courseId: row.courseId,
      attendDate: row.attendDate,
      checkTime: (row.checkTime || '').slice(11, 16) || '08:00',
      checkType: row.checkType,
      status: row.status,
      location: row.location || '',
      device: row.device || '',
      remark: row.remark || ''
    })
  }
  dialog.visible = true
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  dialog.loading = true
  try {
    const checkTime = String(form.checkTime || '').includes(' ')
      ? form.checkTime
      : `${form.attendDate} ${form.checkTime || '00:00'}:00`
    const payload = {
      studentId: form.studentId,
      courseId: form.courseId,
      attendDate: form.attendDate,
      checkTime,
      checkType: form.checkType,
      status: form.status,
      location: form.location || '',
      device: form.device || '',
      remark: form.remark || ''
    }
    if (form.id) {
      await updateAttendanceRecord(form.id, payload)
      ElMessage.success('修改成功')
    } else {
      await createAttendanceRecord(payload)
      ElMessage.success('新增成功')
    }
    dialog.visible = false
    loadData()
  } finally {
    dialog.loading = false
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除「${row.studentName}」的这条考勤记录吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await deleteAttendanceRecord(row.id)
  ElMessage.success('删除成功')
  if (list.value.length === 1 && query.page > 1) query.page -= 1
  loadData()
}

const handleExport = async () => {
  exporting.value = true
  try {
    await exportAttendance(buildParams())
    ElMessage.success('导出成功')
  } finally {
    exporting.value = false
  }
}

onMounted(() => {
  loadOptions()
  loadData()
})
</script>

<style scoped lang="scss">
.toolbar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 14px;
  padding-top: 14px;
  border-top: 1px dashed var(--line);
}

.stu-cell {
  display: flex;
  flex-direction: column;
  line-height: 1.5;
}

.stu-name {
  color: var(--text-1);
  font-weight: 500;
}

.stu-no {
  font-size: 12px;
  color: var(--text-3);
}

.face-thumb {
  width: 44px;
  height: 44px;
  border-radius: 6px;
  border: 1px solid var(--line);
}

.face-score {
  font-weight: 600;

  &.is-good {
    color: #3aac6e;
  }

  &.is-mid {
    color: #f5a93c;
  }

  &.is-low {
    color: #f56c6c;
  }
}
</style>