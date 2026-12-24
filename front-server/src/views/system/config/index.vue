<template>
  <div class="page">
    <div class="panel">
      <el-alert
        title="参数修改后立即生效，无需重启服务"
        type="success"
        :closable="false"
        show-icon
      />
    </div>

    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">参数配置</div>
        <div class="gap-8">
          <span class="text-muted">共 {{ list.length }} 项</span>
          <el-button :icon="Refresh" @click="loadData">刷新</el-button>
        </div>
      </div>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="configName" label="参数名称" min-width="160" />
        <el-table-column prop="configKey" label="参数键名" min-width="180" show-overflow-tooltip />
        <el-table-column prop="configValue" label="参数键值" min-width="200" show-overflow-tooltip />
        <el-table-column prop="remark" label="备注" min-width="200" show-overflow-tooltip />
        <el-table-column prop="updateTime" label="更新时间" width="170" />
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button
              v-permi="'system:config:edit'"
              link
              type="primary"
              :icon="Edit"
              @click="openDialog(row)"
            >
              修改
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialog.visible" title="修改参数" width="560px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="92px">
        <el-form-item label="参数名称">
          <span>{{ form.configName }}</span>
        </el-form-item>
        <el-form-item label="参数键名">
          <span>{{ form.configKey }}</span>
        </el-form-item>
        <el-form-item label="参数键值" prop="configValue">
          <el-input
            v-model="form.configValue"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
            placeholder="请输入参数键值"
          />
        </el-form-item>
        <el-form-item v-if="form.remark" label="备注">
          <span class="text-muted">{{ form.remark }}</span>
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
import { ElMessage } from 'element-plus'
import { Refresh, Edit } from '@element-plus/icons-vue'
import { getConfigList, updateConfig } from '@/api/system'

const loading = ref(false)
const list = ref([])

const formRef = ref(null)
const dialog = reactive({ visible: false, loading: false })
const createDefault = () => ({
  configName: '',
  configKey: '',
  configValue: '',
  remark: ''
})
const form = reactive(createDefault())

const rules = {
  configValue: [{ required: true, message: '请输入参数键值', trigger: 'blur' }]
}

const loadData = async () => {
  loading.value = true
  try {
    list.value = (await getConfigList()) || []
  } finally {
    loading.value = false
  }
}

const openDialog = (row) => {
  Object.assign(form, createDefault())
  Object.assign(form, {
    configName: row.configName || '',
    configKey: row.configKey || '',
    configValue: row.configValue || '',
    remark: row.remark || ''
  })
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
    await updateConfig({ configKey: form.configKey, configValue: form.configValue })
    ElMessage.success('修改成功，已立即生效')
    dialog.visible = false
    loadData()
  } finally {
    dialog.loading = false
  }
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.spacer {
  flex: 1;
}
</style>