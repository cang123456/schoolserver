<template>
  <div class="page">
    <div class="panel">
      <div class="filter-bar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索姓名 / 学号 / 课程"
          :prefix-icon="Search"
          clearable
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select v-model="query.semester" placeholder="全部学期" clearable @change="handleSearch">
          <el-option v-for="s in semesterOptions" :key="s" :label="s" :value="s" />
        </el-select>
        <el-select v-model="query.courseId" placeholder="全部课程" clearable @change="handleSearch">
          <el-option v-for="c in courseOptions" :key="c.id" :label="c.courseName" :value="c.id" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        <div class="spacer"></div>
        <el-button type="primary" :icon="Plus" @click="openDialog()">录入成绩</el-button>
        <el-button :icon="Download" @click="handleExport">导出</el-button>
        <el-button :icon="Upload" @click="triggerImport">导入</el-button>
        <el-button link type="primary" @click="downloadTemplate">下载模板</el-button>
        <input ref="fileInput" type="file" accept=".xlsx,.xls" hidden @change="handleImport" />
      </div>
    </div>

    <el-row :gutter="16" class="mt16">
      <el-col :xs="24" :lg="10">
        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">成绩分布</div>
            <span class="text-muted">全部成绩</span>
          </div>
          <ChartBox :option="distributionOption" :height="300" />
        </div>
      </el-col>
      <el-col :xs="24" :lg="14">
        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">成绩列表</div>
            <span class="text-muted">共 {{ total }} 条</span>
          </div>
          <el-table v-loading="loading" :data="list" stripe max-height="330">
            <el-table-column prop="studentNo" label="学号" width="120" />
            <el-table-column prop="studentName" label="姓名" width="90" />
            <el-table-column prop="courseName" label="课程" min-width="140" show-overflow-tooltip />
            <el-table-column label="成绩" width="80" align="center">
              <template #default="{ row }">
                <span :style="{ color: scoreColor(row.score), fontWeight: 600 }">{{ row.score }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="gpa" label="绩点" width="70" align="center" />
            <el-table-column prop="examType" label="考试类型" width="90" />
            <el-table-column prop="semester" label="学期" width="120" />
            <el-table-column label="操作" width="130" fixed="right">
              <template #default="{ row }">
                <el-button v-permi="'system:grade:edit'" link type="primary" :icon="Edit" @click="openDialog(row)">编辑</el-button>
                <el-button v-permi="'system:grade:remove'" link type="danger" :icon="Delete" @click="handleDelete(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
    </el-row>

    <div class="pager panel-pager">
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
            <el-form-item label="成绩" prop="score">
              <el-input-number v-model="form.score" :min="0" :max="100" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="考试类型" prop="examType">
              <el-select v-model="form.examType" style="width: 100%">
                <el-option label="期末" value="期末" />
                <el-option label="期中" value="期中" />
                <el-option label="补考" value="补考" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="学期" prop="semester">
              <el-select v-model="form.semester" style="width: 100%">
                <el-option v-for="s in semesterOptions" :key="s" :label="s" :value="s" />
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
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus, Edit, Delete, Download, Upload } from '@element-plus/icons-vue'
import ChartBox from '@/components/ChartBox.vue'
import {
  getGradeList,
  getGradeDistribution,
  createGrade,
  updateGrade,
  deleteGrade
} from '@/api/grade'
import { exportGrades, downloadGradeTemplate, importGrades } from '@/api/excel'
import { getCourseList } from '@/api/course'
import { getStudentList } from '@/api/student'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const distribution = ref([])
const courseOptions = ref([])
const studentOptions = ref([])
const fileInput = ref(null)

const semesterOptions = ['2024-2025-1', '2024-2025-2', '2025-2026-1']

const query = reactive({ keyword: '', semester: '', courseId: null, page: 1, size: 10 })

const formRef = ref(null)
const dialog = reactive({ visible: false, title: '录入成绩', loading: false })
const createDefault = () => ({
  id: null,
  studentId: null,
  courseId: null,
  score: 80,
  examType: '期末',
  semester: '2024-2025-2'
})
const form = reactive(createDefault())

const rules = {
  studentId: [{ required: true, message: '请选择学生', trigger: 'change' }],
  courseId: [{ required: true, message: '请选择课程', trigger: 'change' }],
  score: [{ required: true, message: '请输入成绩', trigger: 'blur' }],
  examType: [{ required: true, message: '请选择考试类型', trigger: 'change' }],
  semester: [{ required: true, message: '请选择学期', trigger: 'change' }]
}

const distributionOption = computed(() => ({
  tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
  grid: { left: 6, right: 16, top: 24, bottom: 0, containLabel: true },
  xAxis: {
    type: 'category',
    data: distribution.value.map((i) => i.name),
    axisLine: { lineStyle: { color: '#E8F0EA' } },
    axisTick: { show: false },
    axisLabel: { color: '#93A1B0' }
  },
  yAxis: {
    type: 'value',
    splitLine: { lineStyle: { color: '#F0F6F2' } },
    axisLabel: { color: '#93A1B0' }
  },
  series: [
    {
      type: 'bar',
      barWidth: 26,
      data: distribution.value.map((item) => ({
        value: item.value,
        itemStyle: {
          borderRadius: [6, 6, 0, 0],
          color:
            item.name === '90-100'
              ? '#3AAC6E'
              : item.name === '80-89'
                ? '#3981ED'
                : item.name === '70-79'
                  ? '#6BA4F5'
                  : item.name === '60-69'
                    ? '#F5A93C'
                    : '#E4584F'
        }
      })),
      label: { show: true, position: 'top', color: '#5B6B7B', fontSize: 12 }
    }
  ]
}))

const scoreColor = (score) => (score >= 90 ? '#3AAC6E' : score >= 60 ? '#1F2D3D' : '#E4584F')

const loadData = async () => {
  loading.value = true
  try {
    const res = await getGradeList({ ...query })
    list.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

const loadDistribution = async () => {
  distribution.value = await getGradeDistribution()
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
  query.semester = ''
  query.courseId = null
  query.page = 1
  loadData()
}

const openDialog = (row) => {
  Object.assign(form, createDefault())
  dialog.title = row ? '编辑成绩' : '录入成绩'
  if (row) {
    Object.assign(form, {
      id: row.id,
      studentId: row.studentId,
      courseId: row.courseId,
      score: row.score,
      examType: row.examType,
      semester: row.semester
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
  const payload = {
    studentId: form.studentId,
    courseId: form.courseId,
    score: form.score,
    gpa: Math.max(0, (form.score - 50) / 10).toFixed(1),
    examType: form.examType,
    semester: form.semester
  }
  dialog.loading = true
  try {
    if (form.id) {
      await updateGrade(form.id, payload)
      ElMessage.success('修改成功')
    } else {
      await createGrade(payload)
      ElMessage.success('录入成功')
    }
    dialog.visible = false
    loadData()
    loadDistribution()
  } finally {
    dialog.loading = false
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除「${row.studentName}」的「${row.courseName}」成绩吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await deleteGrade(row.id)
  ElMessage.success('删除成功')
  loadData()
  loadDistribution()
}

const handleExport = () => {
  exportGrades({
    keyword: query.keyword,
    semester: query.semester,
    courseId: query.courseId
  })
}

const downloadTemplate = () => {
  downloadGradeTemplate()
}

const triggerImport = () => {
  fileInput.value && fileInput.value.click()
}

const handleImport = async (event) => {
  const file = event.target.files && event.target.files[0]
  event.target.value = ''
  if (!file) return
  const res = await importGrades(file)
  if (res.fail > 0) {
    ElMessageBox.alert(res.errors.join('\n'), `导入完成：成功 ${res.success} 条，失败 ${res.fail} 条`, {
      type: 'warning'
    })
  } else {
    ElMessage.success(`导入成功 ${res.success} 条`)
  }
  loadData()
  loadDistribution()
}

onMounted(() => {
  loadOptions()
  loadData()
  loadDistribution()
})
</script>

<style scoped lang="scss">
.mt16 {
  margin-top: 16px;
}

.spacer {
  flex: 1;
}

.panel-pager {
  display: flex;
  justify-content: flex-end;
}
</style>