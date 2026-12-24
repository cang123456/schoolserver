<template>
  <div class="page">
    <div class="panel">
      <div class="filter-bar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索公告标题 / 类型"
          :prefix-icon="Search"
          clearable
          @keyup.enter="handleSearch"
          @clear="handleSearch"
        />
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        <div class="spacer"></div>
        <el-button type="primary" :icon="Plus" @click="openDialog()">发布公告</el-button>
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">通知公告列表</div>
        <span class="text-muted">共 {{ total }} 条</span>
      </div>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="title" label="标题" min-width="280" show-overflow-tooltip />
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag :type="typeColor(row.type)" effect="light">{{ row.type }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="publisher" label="发布人" width="120" />
        <el-table-column prop="publishTime" label="发布时间" width="160" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain">
              {{ row.status === 1 ? '已发布' : '草稿' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openPreview(row)">预览</el-button>
            <el-button v-permi="'notice:edit'" link type="primary" :icon="Edit" @click="openDialog(row)">编辑</el-button>
            <el-button v-permi="'notice:remove'" link type="danger" :icon="Delete" @click="handleDelete(row)">删除</el-button>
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

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="640px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入公告标题" maxlength="60" show-word-limit />
        </el-form-item>
        <el-form-item label="类型" prop="type">
          <el-radio-group v-model="form.type">
            <el-radio-button value="通知">通知</el-radio-button>
            <el-radio-button value="公告">公告</el-radio-button>
            <el-radio-button value="制度">制度</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">立即发布</el-radio>
            <el-radio :value="0">存为草稿</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="内容" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="7"
            maxlength="1000"
            show-word-limit
            placeholder="请输入公告正文内容"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="dialog.loading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="preview.visible" :title="preview.row?.title" width="560px">
      <template v-if="preview.row">
        <div class="preview-meta">
          <el-tag :type="typeColor(preview.row.type)" effect="light" size="small">{{ preview.row.type }}</el-tag>
          <span>{{ preview.row.publisher }}</span>
          <span>{{ preview.row.publishTime }}</span>
        </div>
        <div class="preview-content">{{ preview.row.content }}</div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus, Edit, Delete } from '@element-plus/icons-vue'
import { getNoticeList, createNotice, updateNotice, deleteNotice } from '@/api/notice'

const loading = ref(false)
const list = ref([])
const total = ref(0)

const query = reactive({ keyword: '', page: 1, size: 10 })

const formRef = ref(null)
const dialog = reactive({ visible: false, title: '发布公告', loading: false })
const preview = reactive({ visible: false, row: null })

const createDefault = () => ({
  id: null,
  title: '',
  type: '通知',
  status: 1,
  content: ''
})
const form = reactive(createDefault())

const rules = {
  title: [
    { required: true, message: '请输入标题', trigger: 'blur' },
    { min: 4, message: '标题不少于 4 个字', trigger: 'blur' }
  ],
  type: [{ required: true, message: '请选择类型', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }],
  content: [
    { required: true, message: '请输入公告内容', trigger: 'blur' },
    { min: 10, message: '内容不少于 10 个字', trigger: 'blur' }
  ]
}

const typeColor = (type) => (type === '通知' ? 'warning' : type === '公告' ? 'primary' : 'success')

const loadData = async () => {
  loading.value = true
  try {
    const res = await getNoticeList({ ...query })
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
  dialog.title = row ? '编辑公告' : '发布公告'
  if (row) {
    Object.assign(form, {
      id: row.id,
      title: row.title,
      type: row.type,
      status: row.status,
      content: row.content
    })
  }
  dialog.visible = true
}

const openPreview = (row) => {
  preview.row = row
  preview.visible = true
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
      title: form.title,
      type: form.type,
      status: form.status,
      content: form.content
    }
    if (form.id) {
      await updateNotice(form.id, payload)
      ElMessage.success('修改成功')
    } else {
      await createNotice(payload)
      ElMessage.success('发布成功')
    }
    dialog.visible = false
    loadData()
  } finally {
    dialog.loading = false
  }
}

const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除公告「${row.title}」吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await deleteNotice(row.id)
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

.preview-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 12px;
  color: var(--text-3);
  padding-bottom: 14px;
  border-bottom: 1px dashed var(--line);
  margin-bottom: 14px;
}

.preview-content {
  font-size: 14px;
  line-height: 2;
  color: var(--text-1);
  white-space: pre-wrap;
}
</style>