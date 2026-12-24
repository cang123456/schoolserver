<template>
  <div class="page">
    <div class="panel">
      <div class="filter-bar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索班级 / 学院 / 专业"
          :prefix-icon="Search"
          clearable
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        <div class="spacer"></div>
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增班级</el-button>
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">班级列表</div>
        <span class="text-muted">共 {{ total }} 个班级</span>
      </div>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="className" label="班级名称" min-width="140" />
        <el-table-column prop="college" label="学院" min-width="180" show-overflow-tooltip />
        <el-table-column prop="major" label="专业" min-width="170" show-overflow-tooltip />
        <el-table-column prop="gradeYear" label="年级" width="90" align="center" />
        <el-table-column prop="headTeacherName" label="班主任" width="110" />
        <el-table-column prop="studentCount" label="学生数" width="90" align="center" />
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

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="540px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px">
        <el-form-item label="班级名称" prop="className">
          <el-input v-model="form.className" placeholder="如 计科2021-1班" />
        </el-form-item>
        <el-form-item label="学院" prop="college">
          <el-select v-model="form.college" placeholder="请选择学院" style="width: 100%" filterable allow-create>
            <el-option v-for="c in collegeOptions" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="专业" prop="major">
          <el-input v-model="form.major" placeholder="请输入专业名称" />
        </el-form-item>
        <el-form-item label="年级" prop="gradeYear">
          <el-select v-model="form.gradeYear" style="width: 100%">
            <el-option v-for="g in gradeOptions" :key="g" :label="`${g} 级`" :value="g" />
          </el-select>
        </el-form-item>
        <el-form-item label="班主任" prop="headTeacherId">
          <el-select v-model="form.headTeacherId" placeholder="请选择班主任" style="width: 100%" filterable>
            <el-option v-for="t in teacherOptions" :key="t.id" :label="t.realName" :value="t.id" />
          </el-select>
        </el-form-item>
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
import { getClassList, createClass, updateClass, deleteClass } from '@/api/class'
import { getTeacherList } from '@/api/teacher'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const teacherOptions = ref([])

const collegeOptions = [
  '信息与管理科学学院',
  '农学院',
  '动物医学院',
  '机电工程学院',
  '食品科学技术学院',
  '林学院'
]
const gradeOptions = [2021, 2022, 2023, 2024, 2025]

const query = reactive({ keyword: '', page: 1, size: 10 })

const formRef = ref(null)
const dialog = reactive({ visible: false, title: '新增班级', loading: false })
const createDefault = () => ({
  id: null,
  className: '',
  college: '',
  major: '',
  gradeYear: 2022,
  headTeacherId: null,
  studentCount: 0
})
const form = reactive(createDefault())

const rules = {
  className: [{ required: true, message: '请输入班级名称', trigger: 'blur' }],
  college: [{ required: true, message: '请选择学院', trigger: 'change' }],
  major: [{ required: true, message: '请输入专业', trigger: 'blur' }],
  gradeYear: [{ required: true, message: '请选择年级', trigger: 'change' }],
  headTeacherId: [{ required: true, message: '请选择班主任', trigger: 'change' }]
}

const loadTeachers = async () => {
  const res = await getTeacherList({ page: 1, size: 200 })
  teacherOptions.value = res.records
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getClassList({ ...query })
    list.value = res.records
    total.value = res.total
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
  query.page = 1
  loadData()
}

const openDialog = (row) => {
  Object.assign(form, createDefault())
  dialog.title = row ? '编辑班级' : '新增班级'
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
      className: form.className,
      college: form.college,
      major: form.major,
      gradeYear: form.gradeYear,
      headTeacherId: form.headTeacherId,
      studentCount: form.studentCount
    }
    if (form.id) {
      await updateClass(form.id, payload)
      ElMessage.success('修改成功')
    } else {
      await createClass(payload)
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
    await ElMessageBox.confirm(`确定删除班级「${row.className}」吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await deleteClass(row.id)
  ElMessage.success('删除成功')
  if (list.value.length === 1 && query.page > 1) query.page -= 1
  loadData()
}

onMounted(() => {
  loadTeachers()
  loadData()
})
</script>

<style scoped lang="scss">
.spacer {
  flex: 1;
}
</style>