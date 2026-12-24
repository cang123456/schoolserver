<template>
  <div class="page">
    <div class="panel">
      <div class="filter-bar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索课程编号 / 名称 / 教师"
          :prefix-icon="Search"
          clearable
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select v-model="query.semester" placeholder="全部学期" clearable @change="handleSearch">
          <el-option v-for="s in semesterOptions" :key="s" :label="s" :value="s" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        <div class="spacer"></div>
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增课程</el-button>
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">课程列表</div>
        <span class="text-muted">共 {{ total }} 门课程</span>
      </div>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="courseCode" label="课程编号" width="110" />
        <el-table-column prop="courseName" label="课程名称" min-width="160" show-overflow-tooltip />
        <el-table-column prop="teacherName" label="任课教师" width="110" />
        <el-table-column prop="className" label="授课班级" min-width="130" />
        <el-table-column prop="credit" label="学分" width="80" align="center" />
        <el-table-column prop="semester" label="学期" width="120" />
        <el-table-column label="上课时间" width="150">
          <template #default="{ row }">周{{ row.weekday }} {{ row.startSection }}-{{ row.endSection }}节</template>
        </el-table-column>
        <el-table-column prop="classroom" label="上课地点" min-width="200" show-overflow-tooltip />
        <el-table-column label="操作" width="150" fixed="right">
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

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="620px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="课程编号" prop="courseCode">
              <el-input v-model="form.courseCode" placeholder="如 C0201" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="课程名称" prop="courseName">
              <el-input v-model="form.courseName" placeholder="请输入课程名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="任课教师" prop="teacherId">
              <el-select v-model="form.teacherId" placeholder="请选择教师" style="width: 100%" filterable>
                <el-option
                  v-for="t in teacherOptions"
                  :key="t.id"
                  :label="`${t.realName}（${t.title}）`"
                  :value="t.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="授课班级" prop="classId">
              <el-select v-model="form.classId" placeholder="请选择班级" style="width: 100%">
                <el-option v-for="c in classOptions" :key="c.id" :label="c.className" :value="c.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学分" prop="credit">
              <el-input-number v-model="form.credit" :min="0.5" :max="10" :step="0.5" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学期" prop="semester">
              <el-select v-model="form.semester" style="width: 100%">
                <el-option v-for="s in semesterOptions" :key="s" :label="s" :value="s" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="星期" prop="weekday">
              <el-select v-model="form.weekday" style="width: 100%">
                <el-option v-for="w in weekdayOptions" :key="w.value" :label="w.label" :value="w.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="开始节次" prop="startSection">
              <el-select v-model="form.startSection" style="width: 100%">
                <el-option v-for="s in sectionOptions" :key="s" :label="`第 ${s} 节`" :value="s" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束节次" prop="endSection">
              <el-select v-model="form.endSection" style="width: 100%">
                <el-option v-for="s in sectionOptions" :key="s" :label="`第 ${s} 节`" :value="s" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="上课地点" prop="classroom">
              <el-input v-model="form.classroom" placeholder="如 龙子湖校区第一教学楼201" />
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
import { Search, Refresh, Plus, Edit, Delete } from '@element-plus/icons-vue'
import { getCourseList, createCourse, updateCourse, deleteCourse } from '@/api/course'
import { getTeacherList } from '@/api/teacher'
import { getClassAll } from '@/api/class'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const teacherOptions = ref([])
const classOptions = ref([])

const semesterOptions = ['2024-2025-1', '2024-2025-2', '2025-2026-1']
const weekdayOptions = [
  { value: 1, label: '周一' },
  { value: 2, label: '周二' },
  { value: 3, label: '周三' },
  { value: 4, label: '周四' },
  { value: 5, label: '周五' },
  { value: 6, label: '周六' },
  { value: 7, label: '周日' }
]
const sectionOptions = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10]

const query = reactive({ keyword: '', semester: '', page: 1, size: 10 })

const formRef = ref(null)
const dialog = reactive({ visible: false, title: '新增课程', loading: false })
const createDefault = () => ({
  id: null,
  courseCode: '',
  courseName: '',
  teacherId: null,
  classId: null,
  credit: 3,
  semester: '2024-2025-2',
  weekday: 1,
  startSection: 1,
  endSection: 2,
  classroom: ''
})
const form = reactive(createDefault())

const rules = {
  courseCode: [{ required: true, message: '请输入课程编号', trigger: 'blur' }],
  courseName: [{ required: true, message: '请输入课程名称', trigger: 'blur' }],
  teacherId: [{ required: true, message: '请选择任课教师', trigger: 'change' }],
  classId: [{ required: true, message: '请选择授课班级', trigger: 'change' }],
  credit: [{ required: true, message: '请输入学分', trigger: 'blur' }],
  semester: [{ required: true, message: '请选择学期', trigger: 'change' }],
  weekday: [{ required: true, message: '请选择星期', trigger: 'change' }],
  startSection: [{ required: true, message: '请选择开始节次', trigger: 'change' }],
  endSection: [{ required: true, message: '请选择结束节次', trigger: 'change' }],
  classroom: [{ required: true, message: '请输入上课地点', trigger: 'blur' }]
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getCourseList({ ...query })
    list.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

const loadOptions = async () => {
  const [teachers, classes] = await Promise.all([
    getTeacherList({ page: 1, size: 200 }),
    getClassAll()
  ])
  teacherOptions.value = teachers.records
  classOptions.value = classes
}

const handleSearch = () => {
  query.page = 1
  loadData()
}

const handleReset = () => {
  query.keyword = ''
  query.semester = ''
  query.page = 1
  loadData()
}

const openDialog = (row) => {
  Object.assign(form, createDefault())
  dialog.title = row ? '编辑课程' : '新增课程'
  if (row) {
    Object.assign(form, row)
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
    const payload = {
      courseCode: form.courseCode,
      courseName: form.courseName,
      teacherId: form.teacherId,
      classId: form.classId,
      credit: form.credit,
      semester: form.semester,
      weekday: form.weekday,
      startSection: form.startSection,
      endSection: form.endSection,
      classroom: form.classroom
    }
    if (form.id) {
      await updateCourse(form.id, payload)
      ElMessage.success('修改成功')
    } else {
      await createCourse(payload)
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
    await ElMessageBox.confirm(`确定删除课程「${row.courseName}」吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await deleteCourse(row.id)
  ElMessage.success('删除成功')
  if (list.value.length === 1 && query.page > 1) query.page -= 1
  loadData()
}

onMounted(() => {
  loadOptions()
  loadData()
})
</script>

<style scoped lang="scss">
.spacer {
  flex: 1;
}
</style>