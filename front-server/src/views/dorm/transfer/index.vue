<template>
  <div class="page">
    <!-- 操作说明 -->
    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">操作说明</div>
      </div>
      <ol class="guide-list">
        <li>点击「下载导入模板」，按模板表头（楼栋名称、楼栋性别、区域、楼层、房间号、床位编号、备注）填写宿舍资源数据，请勿修改表头。</li>
        <li>上传填写好的 .xlsx 文件（不超过 2MB、最多 10000 行）；如存在任意错误行，整批数据不会写入，请根据错误明细修正后重新上传。</li>
        <li>已存在的楼栋、房间、床位会按模板规则自动跳过，不会重复创建。</li>
        <li>在导出区域可按楼栋、床位状态筛选并导出床位资源与分配结果。</li>
      </ol>
    </div>

    <!-- 导入 -->
    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">资源导入</div>
        <el-button
          v-permi="'dorm:import'"
          type="primary"
          plain
          :icon="Download"
          :loading="templating"
          @click="handleDownloadTemplate"
        >
          下载导入模板
        </el-button>
      </div>

      <div v-permi="'dorm:import'" v-loading="importing" class="upload-wrap">
        <el-upload
          drag
          action="#"
          accept=".xlsx"
          :auto-upload="false"
          :show-file-list="false"
          :disabled="importing"
          :on-change="handleImportChange"
        >
          <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
          <div class="el-upload__text">将 .xlsx 文件拖到此处，或<em>点击上传</em></div>
          <template #tip>
            <div class="el-upload__tip">仅支持 .xlsx 文件，大小不超过 2MB，最多 10000 行</div>
          </template>
        </el-upload>
      </div>

      <!-- 导入结果 -->
      <div v-if="importResult" class="result-box" :class="{ 'has-error': importResult.failedRows > 0 }">
        <el-alert
          v-if="importResult.failedRows > 0"
          type="error"
          :closable="false"
          show-icon
          title="导入存在错误行，整批数据未写入数据库，请修正后重新导入"
          class="result-alert"
        />
        <el-alert
          v-else
          type="success"
          :closable="false"
          show-icon
          title="导入成功，数据已写入"
          class="result-alert"
        />

        <div class="result-grid">
          <div class="result-item">
            <div class="result-label">总行数</div>
            <div class="result-value">{{ importResult.total ?? 0 }}</div>
          </div>
          <div class="result-item">
            <div class="result-label">新建楼栋</div>
            <div class="result-value">{{ importResult.createdBuildings ?? 0 }}</div>
          </div>
          <div class="result-item">
            <div class="result-label">新建房间</div>
            <div class="result-value">{{ importResult.createdRooms ?? 0 }}</div>
          </div>
          <div class="result-item">
            <div class="result-label">新建床位</div>
            <div class="result-value">{{ importResult.createdBeds ?? 0 }}</div>
          </div>
          <div class="result-item">
            <div class="result-label">跳过床位</div>
            <div class="result-value">{{ importResult.skippedBeds ?? 0 }}</div>
          </div>
          <div class="result-item">
            <div class="result-label">失败行数</div>
            <div class="result-value" :class="{ 'is-error': importResult.failedRows > 0 }">
              {{ importResult.failedRows ?? 0 }}
            </div>
          </div>
        </div>

        <div v-if="importResult.errors && importResult.errors.length" class="error-list">
          <div class="error-title">
            错误明细（共 {{ importResult.errors.length }} 条，最多展示前 100 条）
          </div>
          <ul>
            <li v-for="(msg, index) in importResult.errors" :key="index">{{ msg }}</li>
          </ul>
        </div>
      </div>
    </div>

    <!-- 导出 -->
    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">资源导出</div>
        <span class="text-muted">未选择筛选条件时默认导出全部数据</span>
      </div>
      <div class="filter-bar">
        <el-select v-model="exportQuery.buildingId" placeholder="全部楼栋" filterable clearable>
          <el-option
            v-for="b in buildings"
            :key="b.id"
            :label="b.buildingName"
            :value="b.id"
          />
        </el-select>
        <el-select v-model="exportQuery.status" placeholder="全部床位状态" clearable>
          <el-option label="空闲" :value="0" />
          <el-option label="已分配" :value="1" />
          <el-option label="停用" :value="2" />
        </el-select>
        <el-button
          v-permi="'dorm:export'"
          type="primary"
          :icon="Download"
          :loading="exporting"
          @click="handleExport"
        >
          导出 Excel
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Download, UploadFilled } from '@element-plus/icons-vue'
import {
  getDormBuildings,
  downloadDormTemplate,
  importDormBeds,
  exportDormBeds
} from '@/api/dorm'

const MAX_SIZE = 2 * 1024 * 1024

// ------------------------------ 楼栋选项 ------------------------------
const buildings = ref([])

const loadBuildings = async () => {
  try {
    buildings.value = (await getDormBuildings()) || []
  } catch (e) {
    // 错误提示由拦截器统一处理
  }
}

// ------------------------------ 模板下载 ------------------------------
const templating = ref(false)

const handleDownloadTemplate = async () => {
  templating.value = true
  try {
    await downloadDormTemplate()
    ElMessage.success('模板下载成功')
  } catch (e) {
    // 错误提示由拦截器统一处理
  } finally {
    templating.value = false
  }
}

// ------------------------------ 导入 ------------------------------
const importing = ref(false)
const importResult = ref(null)

const handleImportChange = async (uploadFile) => {
  const file = uploadFile?.raw
  if (!file) return
  if (!/\.xlsx$/i.test(file.name)) {
    ElMessage.warning('仅支持 .xlsx 格式文件')
    return
  }
  if (file.size > MAX_SIZE) {
    ElMessage.warning('文件大小不能超过 2MB')
    return
  }
  importing.value = true
  importResult.value = null
  try {
    const res = await importDormBeds(file)
    importResult.value = res || {}
    if ((res?.failedRows ?? 0) > 0) {
      ElMessage.error(`导入失败：共 ${res.failedRows} 行存在错误，整批未写入`)
    } else {
      ElMessage.success(`导入成功：共处理 ${res?.total ?? 0} 行`)
    }
  } catch (e) {
    // 错误提示由拦截器统一处理
  } finally {
    importing.value = false
  }
}

// ------------------------------ 导出 ------------------------------
const exporting = ref(false)
const exportQuery = reactive({
  buildingId: null,
  status: null
})

const handleExport = async () => {
  const params = {}
  if (exportQuery.buildingId) params.buildingId = exportQuery.buildingId
  if (exportQuery.status !== '' && exportQuery.status !== null && exportQuery.status !== undefined) {
    params.status = exportQuery.status
  }
  exporting.value = true
  try {
    await exportDormBeds(params)
    ElMessage.success('导出成功')
  } catch (e) {
    // 错误提示由拦截器统一处理
  } finally {
    exporting.value = false
  }
}

onMounted(loadBuildings)
</script>

<style scoped lang="scss">
.guide-list {
  margin: 0;
  padding-left: 18px;
  color: var(--text-2);
  font-size: 13px;
  line-height: 2;

  li + li {
    margin-top: 2px;
  }
}

.upload-wrap {
  :deep(.el-upload) {
    width: 100%;
  }

  :deep(.el-upload-dragger) {
    width: 100%;
    padding: 28px 16px;
  }
}

.result-box {
  margin-top: 18px;
  padding: 16px 18px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #fbfdfc;

  &.has-error {
    border-color: #f5c2c0;
    background: #fff6f5;
  }
}

.result-alert {
  margin-bottom: 14px;
}

.result-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(90px, 1fr));
  gap: 12px;
}

.result-item {
  padding: 12px 10px;
  border: 1px solid var(--line);
  border-radius: 8px;
  background: #fff;
  text-align: center;
}

.result-label {
  font-size: 12px;
  color: var(--text-3);
  margin-bottom: 8px;
}

.result-value {
  font-size: 20px;
  font-weight: 700;
  color: var(--text-1);
  line-height: 1;

  &.is-error {
    color: #e4584f;
  }
}

.error-list {
  margin-top: 14px;
  padding: 12px 14px;
  border-radius: 8px;
  background: #fff;
  border: 1px solid #f5c2c0;
  max-height: 260px;
  overflow-y: auto;

  .error-title {
    font-size: 13px;
    font-weight: 600;
    color: #e4584f;
    margin-bottom: 8px;
  }

  ul {
    margin: 0;
    padding-left: 18px;
    color: #c0392b;
    font-size: 13px;
    line-height: 1.9;
    word-break: break-all;
  }
}

@media (max-width: 1200px) {
  .result-grid {
    grid-template-columns: repeat(3, minmax(90px, 1fr));
  }
}
</style>
