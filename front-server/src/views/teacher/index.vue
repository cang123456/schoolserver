<template>
  <div class="page">
    <div class="panel">
      <div class="filter-bar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索姓名 / 工号 / 学院"
          :prefix-icon="Search"
          clearable
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        <div class="spacer"></div>
        <el-button v-permi="'system:teacher:add'" type="primary" :icon="Plus" @click="openDialog()">新增教师</el-button>
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">教师列表</div>
        <span class="text-muted">共 {{ total }} 名教师</span>
      </div>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="teacherNo" label="工号" width="110" />
        <el-table-column prop="realName" label="姓名" width="100" />
        <el-table-column prop="college" label="所属学院" min-width="180" show-overflow-tooltip />
        <el-table-column prop="title" label="职称" width="100" />
        <el-table-column prop="phone" label="手机号" width="130" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="light">{{ row.status === 1 ? '在职' : '离职' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button v-permi="'system:teacher:edit'" link type="primary" :icon="Edit" @click="openDialog(row)">编辑</el-button>
            <el-button v-permi="'system:teacher:remove'" link type="danger" :icon="Delete" @click="handleDelete(row)">删除</el-button>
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
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="登录账号" prop="username">
              <el-input v-model="form.username" placeholder="请输入登录账号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="工号" prop="studentNo">
              <el-input v-model="form.studentNo" placeholder="如 T1001" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="姓名" prop="realName">
              <el-input v-model="form.realName" placeholder="请输入姓名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="职称" prop="title">
              <el-select v-model="form.title" style="width: 100%">
                <el-option label="教授" value="教授" />
                <el-option label="副教授" value="副教授" />
                <el-option label="讲师" value="讲师" />
                <el-option label="助教" value="助教" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="所属学院" prop="college">
              <el-select v-model="form.college" placeholder="请选择学院" style="width: 100%" filterable allow-create>
                <el-option v-for="c in collegeOptions" :key="c" :label="c" :value="c" />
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
                <el-option label="在职" :value="1" />
                <el-option label="离职" :value="0" />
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
import { Search, Refresh, Plus, Edit, Delete } from '@element-plus/icons-vue'
import { getTeacherList, createTeacher, updateTeacher, deleteTeacher } from '@/api/teacher'

const loading = ref(false)
const list = ref([])
const total = ref(0)

const collegeOptions = [
  '信息与管理科学学院',
  '农学院',
  '动物医学院',
  '机电工程学院',
  '食品科学技术学院',
  '林学院',
  '外国语学院',
  '马克思主义学院',
  '体育学院'
]

const query = reactive({ keyword: '', page: 1, size: 10 })

const formRef = ref(null)
const dialog = reactive({ visible: false, title: '新增教师', loading: false })
const createDefault = () => ({
  id: null,
  username: '',
  studentNo: '',
  realName: '',
  college: '',
  title: '讲师',
  phone: '',
  status: 1
})
const form = reactive(createDefault())

const rules = {
  username: [{ required: true, message: '请输入登录账号', trigger: 'blur' }],
  studentNo: [{ required: true, message: '请输入工号', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  college: [{ required: true, message: '请选择所属学院', trigger: 'change' }],
  title: [{ required: true, message: '请选择职称', trigger: 'change' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getTeacherList({ ...query })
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
  dialog.title = row ? '编辑教师' : '新增教师'
  if (row) {
    Object.assign(form, row)
    form.studentNo = row.studentNo || row.teacherNo || ''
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
      college: form.college,
      title: form.title,
      phone: form.phone,
      status: form.status
    }
    if (form.id) {
      await updateTeacher(form.id, payload)
      ElMessage.success('修改成功')
    } else {
      await createTeacher(payload)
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
    await ElMessageBox.confirm(`确定删除教师「${row.realName}」吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await deleteTeacher(row.id)
  ElMessage.success('删除成功')
  if (list.value.length === 1 && query.page > 1) query.page -= 1
  loadData()
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.spacer {
  flex: 1;
}
</style>