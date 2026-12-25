<template>
  <div class="page">
    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">开放时段管理</div>
        <div class="gap-8">
          <span class="text-muted">同一时间仅允许一个启用的批次，启用时会校验时间重叠</span>
          <el-button :icon="Refresh" :loading="loading" @click="loadData">刷新</el-button>
          <el-button type="primary" :icon="Plus" @click="openDialog()">新增批次</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="list" row-key="id" stripe>
        <el-table-column prop="sessionName" label="批次名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="startTime" label="开始时间" width="170" />
        <el-table-column prop="endTime" label="结束时间" width="170" />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="SESSION_STATUS_MAP[row.status]?.type || 'info'" effect="light">
              {{ SESSION_STATUS_MAP[row.status]?.text || '-' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="启用" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.enabled === 1 ? 'success' : 'info'" effect="plain">
              {{ row.enabled === 1 ? '已启用' : '未启用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="Edit" @click="openDialog(row)">编辑</el-button>
            <el-button
              v-permi="'dorm:session:enable'"
              link
              :type="row.enabled === 1 ? 'warning' : 'success'"
              :icon="row.enabled === 1 ? SwitchButton : CircleCheck"
              @click="handleToggleStatus(row)"
            >
              {{ row.enabled === 1 ? '停用' : '启用' }}
            </el-button>
            <el-button link type="danger" :icon="Delete" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 新增 / 编辑批次 -->
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="批次名称" prop="sessionName">
          <el-input v-model="form.sessionName" maxlength="50" show-word-limit placeholder="请输入批次名称" />
        </el-form-item>
        <el-form-item label="开始时间" prop="startTime">
          <el-date-picker
            v-model="form.startTime"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            format="YYYY-MM-DD HH:mm:ss"
            placeholder="请选择开始时间"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="结束时间" prop="endTime">
          <el-date-picker
            v-model="form.endTime"
            type="datetime"
            value-format="YYYY-MM-DD HH:mm:ss"
            format="YYYY-MM-DD HH:mm:ss"
            placeholder="请选择结束时间"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="是否启用" prop="enabled">
          <el-switch v-model="form.enabled" :active-value="1" :inactive-value="0" />
          <span class="form-tip">启用后将立即对学生在开放时段内生效</span>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input
            v-model="form.remark"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="请输入备注"
          />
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
import { Refresh, Plus, Edit, Delete, CircleCheck, SwitchButton } from '@element-plus/icons-vue'
import {
  getDormSessions,
  createDormSession,
  updateDormSession,
  deleteDormSession,
  updateDormSessionStatus
} from '@/api/dorm'

const SESSION_STATUS_MAP = {
  OPEN: { text: '进行中', type: 'success' },
  UPCOMING: { text: '未开始', type: 'warning' },
  CLOSED: { text: '已结束', type: 'info' },
  DISABLED: { text: '已停用', type: 'danger' }
}

const loading = ref(false)
const list = ref([])

const loadData = async () => {
  loading.value = true
  try {
    list.value = (await getDormSessions()) || []
  } catch (e) {
    // 错误提示由拦截器统一处理
  } finally {
    loading.value = false
  }
}

// ------------------------------ 新增 / 编辑 ------------------------------
const formRef = ref(null)
const dialog = reactive({ visible: false, title: '新增批次', loading: false })
const createDefault = () => ({
  id: null,
  sessionName: '',
  startTime: '',
  endTime: '',
  enabled: 0,
  remark: ''
})
const form = reactive(createDefault())

const rules = {
  sessionName: [
    { required: true, message: '请输入批次名称', trigger: 'blur' },
    { max: 50, message: '批次名称不能超过 50 个字符', trigger: 'blur' }
  ],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  endTime: [{ required: true, message: '请选择结束时间', trigger: 'change' }],
  enabled: [{ required: true, message: '请选择是否启用', trigger: 'change' }],
  remark: [{ max: 200, message: '备注不能超过 200 个字符', trigger: 'blur' }]
}

const openDialog = (row) => {
  Object.assign(form, createDefault())
  dialog.title = row ? '编辑批次' : '新增批次'
  if (row) {
    Object.assign(form, {
      id: row.id,
      sessionName: row.sessionName || '',
      startTime: row.startTime || '',
      endTime: row.endTime || '',
      enabled: row.enabled ?? 0,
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
  if (form.endTime <= form.startTime) {
    ElMessage.warning('结束时间必须晚于开始时间')
    return
  }
  dialog.loading = true
  try {
    const payload = {
      sessionName: form.sessionName,
      startTime: form.startTime,
      endTime: form.endTime,
      enabled: form.enabled,
      remark: form.remark
    }
    if (form.id) {
      await updateDormSession(form.id, payload)
      ElMessage.success('修改成功')
    } else {
      await createDormSession(payload)
      ElMessage.success('新增成功')
    }
    dialog.visible = false
    loadData()
  } catch (e) {
    // 错误提示由拦截器统一处理
  } finally {
    dialog.loading = false
  }
}

// ------------------------------ 启用 / 停用 ------------------------------
const handleToggleStatus = async (row) => {
  const next = row.enabled === 1 ? 0 : 1
  const action = next === 1 ? '启用' : '停用'
  const tip =
    next === 1
      ? `确定启用批次「${row.sessionName}」吗？启用后将校验与其他已启用批次的时间是否重叠。`
      : `确定停用批次「${row.sessionName}」吗？停用后学生将无法在该时段内选房。`
  try {
    await ElMessageBox.confirm(tip, `${action}确认`, {
      type: 'warning',
      confirmButtonText: action,
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  try {
    await updateDormSessionStatus(row.id, next)
    ElMessage.success(`${action}成功`)
    loadData()
  } catch (e) {
    // 错误提示由拦截器统一处理
  }
}

// ------------------------------ 删除 ------------------------------
const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定删除批次「${row.sessionName}」吗？该操作不可恢复。`,
      '删除确认',
      {
        type: 'warning',
        confirmButtonText: '删除',
        cancelButtonText: '取消'
      }
    )
  } catch (e) {
    return
  }
  try {
    await deleteDormSession(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (e) {
    // 错误提示由拦截器统一处理
  }
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.form-tip {
  margin-left: 12px;
  font-size: 12px;
  color: var(--text-3);
}
</style>
