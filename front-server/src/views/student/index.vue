<template>
  <div class="page">
    <div class="panel">
      <div class="filter-bar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索姓名 / 学号"
          :prefix-icon="Search"
          clearable
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-select v-model="query.classId" placeholder="全部班级" clearable @change="handleSearch">
          <el-option v-for="c in classOptions" :key="c.id" :label="c.className" :value="c.id" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        <div class="spacer"></div>
        <el-button type="primary" :icon="Plus" @click="openDialog()">新增学生</el-button>
        <el-button :icon="Download" @click="handleExport">导出</el-button>
        <el-button v-permi="'system:student:add'" :icon="Upload" @click="triggerImport">导入</el-button>
        <el-button v-permi="'system:student:add'" link type="primary" @click="downloadTemplate">下载模板</el-button>
        <input ref="fileInput" type="file" accept=".xlsx,.xls" hidden @change="handleImport" />
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">学生列表</div>
        <span class="text-muted">共 {{ total }} 名学生</span>
      </div>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="studentNo" label="学号" width="130" />
        <el-table-column prop="realName" label="姓名" width="100" />
        <el-table-column prop="gender" label="性别" width="70" />
        <el-table-column prop="className" label="班级" min-width="130" />
        <el-table-column prop="major" label="专业" min-width="160" show-overflow-tooltip />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="light">
              {{ row.status === 1 ? '在读' : '休学' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button v-permi="'system:student:edit'" link type="primary" :icon="Edit" @click="openDialog(row)">编辑</el-button>
            <el-button v-permi="'system:student:remove'" link type="danger" :icon="Delete" @click="handleDelete(row)">删除</el-button>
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

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="580px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="登录账号" prop="username">
              <el-input v-model="form.username" placeholder="请输入登录账号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学号" prop="studentNo">
              <el-input v-model="form.studentNo" placeholder="如 2021030101" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="姓名" prop="realName">
              <el-input v-model="form.realName" placeholder="请输入姓名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="性别" prop="gender">
              <el-radio-group v-model="form.gender">
                <el-radio value="男">男</el-radio>
                <el-radio value="女">女</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="班级" prop="classId">
              <el-select v-model="form.classId" placeholder="请选择班级" style="width: 100%">
                <el-option v-for="c in classOptions" :key="c.id" :label="c.className" :value="c.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="form.phone" placeholder="请输入手机号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-select v-model="form.status" style="width: 100%">
                <el-option label="在读" :value="1" />
                <el-option label="休学" :value="0" />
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
import { Search, Refresh, Plus, Edit, Delete, Download, Upload } from '@element-plus/icons-vue'
import { getStudentList, createStudent, updateStudent, deleteStudent } from '@/api/student'
import { exportStudents, downloadStudentTemplate, importStudents } from '@/api/excel'
import { getClassAll } from '@/api/class'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const classOptions = ref([])
const fileInput = ref(null)

const query = reactive({
  keyword: '',
  classId: null,
  page: 1,
  size: 10
})

const formRef = ref(null)
const dialog = reactive({ visible: false, title: '新增学生', loading: false })
const createDefault = () => ({
  id: null,
  username: '',
  studentNo: '',
  realName: '',
  gender: '男',
  classId: null,
  phone: '',
  status: 1
})
const form = reactive(createDefault())

const rules = {
  username: [{ required: true, message: '请输入登录账号', trigger: 'blur' }],
  studentNo: [
    { required: true, message: '请输入学号', trigger: 'blur' },
    { pattern: /^\d{8,12}$/, message: '学号为 8-12 位数字', trigger: 'blur' }
  ],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  gender: [{ required: true, message: '请选择性别', trigger: 'change' }],
  classId: [{ required: true, message: '请选择班级', trigger: 'change' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getStudentList({ ...query })
    list.value = res.records
    total.value = res.total
  } finally {
    loading.value = false
  }
}

const loadClasses = async () => {
  classOptions.value = await getClassAll()
}

const handleSearch = () => {
  query.page = 1
  loadData()
}

const handleReset = () => {
  query.keyword = ''
  query.classId = null
  query.page = 1
  loadData()
}

const openDialog = (row) => {
  Object.assign(form, createDefault())
  dialog.title = row ? '编辑学生' : '新增学生'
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
      username: form.username,
      studentNo: form.studentNo,
      realName: form.realName,
      gender: form.gender,
      classId: form.classId,
      phone: form.phone,
      status: form.status
    }
    if (form.id) {
      await updateStudent(form.id, payload)
      ElMessage.success('修改成功')
    } else {
      await createStudent(payload)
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
    await ElMessageBox.confirm(`确定删除学生「${row.realName}」吗？该操作不可恢复。`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await deleteStudent(row.id)
  ElMessage.success('删除成功')
  if (list.value.length === 1 && query.page > 1) query.page -= 1
  loadData()
}

const handleExport = () => {
  exportStudents({ keyword: query.keyword, classId: query.classId })
}

const downloadTemplate = () => {
  downloadStudentTemplate()
}

const triggerImport = () => {
  fileInput.value && fileInput.value.click()
}

const handleImport = async (event) => {
  const file = event.target.files && event.target.files[0]
  event.target.value = ''
  if (!file) return
  const res = await importStudents(file)
  if (res.fail > 0) {
    ElMessageBox.alert(`${res.errors.join('\n')}`, `导入完成：成功 ${res.success} 条，失败 ${res.fail} 条`, {
      type: 'warning'
    })
  } else {
    ElMessage.success(`导入成功 ${res.success} 条`)
  }
  loadData()
  loadClasses()
}

onMounted(() => {
  loadClasses()
  loadData()
})
</script>

<style scoped lang="scss">
.spacer {
  flex: 1;
}
</style>