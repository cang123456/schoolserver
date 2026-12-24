<template>
  <div class="page">
    <div class="panel">
      <el-tabs v-model="activeTab">
        <!-- 教室列表 -->
        <el-tab-pane label="教室列表" name="list">
          <div class="filter-bar">
            <el-input
              v-model="query.keyword"
              placeholder="搜索教学楼 / 教室号"
              :prefix-icon="Search"
              clearable
              @keyup.enter="handleSearch"
              @clear="handleSearch"
            />
            <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
            <el-button :icon="Refresh" @click="handleReset">重置</el-button>
            <div class="spacer"></div>
            <el-button type="primary" :icon="Plus" @click="openDialog()">新增教室</el-button>
          </div>

          <el-table v-loading="loading" :data="list" stripe class="mt12">
            <el-table-column prop="building" label="教学楼" min-width="200" />
            <el-table-column prop="roomNo" label="教室号" width="110" />
            <el-table-column prop="capacity" label="容量（人）" width="110" align="center" />
            <el-table-column prop="roomType" label="教室类型" width="120" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 1 ? 'success' : 'warning'" effect="light">
                  {{ row.status === 1 ? '可用' : '维修中' }}
                </el-tag>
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
        </el-tab-pane>

        <!-- 空教室查询 -->
        <el-tab-pane label="空教室查询" name="free">
          <div class="filter-bar">
            <el-select v-model="freeQuery.weekday" placeholder="选择星期">
              <el-option v-for="w in weekdayOptions" :key="w.value" :label="w.label" :value="w.value" />
            </el-select>
            <el-select v-model="freeQuery.startSection" placeholder="开始节次">
              <el-option v-for="s in sectionOptions" :key="s.value" :label="s.label" :value="s.value" />
            </el-select>
            <el-select v-model="freeQuery.endSection" placeholder="结束节次">
              <el-option v-for="s in sectionOptions" :key="s.value" :label="s.label" :value="s.value" />
            </el-select>
            <el-select v-model="freeQuery.building" placeholder="全部教学楼" clearable>
              <el-option v-for="b in buildingOptions" :key="b" :label="b" :value="b" />
            </el-select>
            <el-button type="primary" :icon="Search" :loading="freeLoading" @click="handleFreeQuery">
              查询空闲教室
            </el-button>
            <span class="text-muted">共 {{ freeList.length }} 间空闲教室</span>
          </div>

          <el-table v-loading="freeLoading" :data="freeList" stripe class="mt12">
            <el-table-column prop="building" label="教学楼" min-width="200" />
            <el-table-column prop="roomNo" label="教室号" width="110" />
            <el-table-column prop="capacity" label="容量（人）" width="110" align="center" />
            <el-table-column prop="roomType" label="教室类型" width="120" />
            <el-table-column label="使用情况" width="120">
              <template #default="{ row }">
                <el-tag type="success" effect="light">{{ row.statusText || '空闲' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="devices" label="设备" min-width="200" show-overflow-tooltip />
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </div>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="520px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="教学楼" prop="building">
          <el-select v-model="form.building" placeholder="请选择教学楼" style="width: 100%" filterable allow-create>
            <el-option v-for="b in buildingOptions" :key="b" :label="b" :value="b" />
          </el-select>
        </el-form-item>
        <el-form-item label="教室号" prop="roomNo">
          <el-input v-model="form.roomNo" placeholder="如 201" />
        </el-form-item>
        <el-form-item label="容量" prop="capacity">
          <el-input-number v-model="form.capacity" :min="10" :max="500" :step="10" style="width: 100%" />
        </el-form-item>
        <el-form-item label="教室类型" prop="roomType">
          <el-select v-model="form.roomType" style="width: 100%">
            <el-option v-for="t in typeOptions" :key="t" :label="t" :value="t" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" style="width: 100%">
            <el-option label="可用" :value="1" />
            <el-option label="维修中" :value="0" />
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
import {
  getClassroomList,
  getFreeClassrooms,
  createClassroom,
  updateClassroom,
  deleteClassroom
} from '@/api/classroom'

const activeTab = ref('list')
const loading = ref(false)
const list = ref([])
const total = ref(0)

const weekdayOptions = [
  { value: 1, label: '周一' },
  { value: 2, label: '周二' },
  { value: 3, label: '周三' },
  { value: 4, label: '周四' },
  { value: 5, label: '周五' },
  { value: 6, label: '周六' },
  { value: 7, label: '周日' }
]
const sectionOptions = [
  { label: '第 1-2 节', value: 1, end: 2 },
  { label: '第 3-4 节', value: 3, end: 4 },
  { label: '第 5-6 节', value: 5, end: 6 },
  { label: '第 7-8 节', value: 7, end: 8 },
  { label: '第 9-10 节', value: 9, end: 10 }
]
const typeOptions = ['普通教室', '多媒体教室', '机房', '实验室']

const buildingOptions = ref(['龙子湖校区第一教学楼', '龙子湖校区第二教学楼', '文化路校区3号教学楼'])

const query = reactive({ keyword: '', page: 1, size: 10 })

const freeLoading = ref(false)
const freeList = ref([])
const freeQuery = reactive({
  weekday: 1,
  startSection: 1,
  endSection: 2,
  building: ''
})

const formRef = ref(null)
const dialog = reactive({ visible: false, title: '新增教室', loading: false })
const createDefault = () => ({
  id: null,
  building: '龙子湖校区第一教学楼',
  roomNo: '',
  capacity: 60,
  roomType: '多媒体教室',
  status: 1,
  devices: ''
})
const form = reactive(createDefault())

const rules = {
  building: [{ required: true, message: '请选择教学楼', trigger: 'change' }],
  roomNo: [{ required: true, message: '请输入教室号', trigger: 'blur' }],
  capacity: [{ required: true, message: '请输入容量', trigger: 'blur' }],
  roomType: [{ required: true, message: '请选择教室类型', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await getClassroomList({ ...query })
    list.value = res.records
    total.value = res.total
    const buildings = [...new Set(res.records.map((i) => i.building))]
    if (buildings.length) {
      buildingOptions.value = [...new Set([...buildingOptions.value, ...buildings])]
    }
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
  dialog.title = row ? '编辑教室' : '新增教室'
  if (row) Object.assign(form, row)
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
      building: form.building,
      roomNo: form.roomNo,
      capacity: form.capacity,
      roomType: form.roomType,
      status: form.status,
      devices: form.devices || ''
    }
    if (form.id) {
      await updateClassroom(form.id, payload)
      ElMessage.success('修改成功')
    } else {
      await createClassroom(payload)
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
    await ElMessageBox.confirm(`确定删除教室「${row.building} ${row.roomNo}」吗？`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await deleteClassroom(row.id)
  ElMessage.success('删除成功')
  if (list.value.length === 1 && query.page > 1) query.page -= 1
  loadData()
}

const handleFreeQuery = async () => {
  if (Number(freeQuery.startSection) > Number(freeQuery.endSection)) {
    ElMessage.warning('开始节次不能大于结束节次')
    return
  }
  freeLoading.value = true
  try {
    const { weekday, startSection, endSection, building } = freeQuery
    const end = sectionOptions.find((s) => s.value === endSection)?.end || 2
    freeList.value = await getFreeClassrooms({
      weekday,
      startSection,
      endSection: end,
      building: building || ''
    })
  } finally {
    freeLoading.value = false
  }
}

onMounted(() => {
  loadData()
  handleFreeQuery()
})
</script>

<style scoped lang="scss">
.spacer {
  flex: 1;
}

.mt12 {
  margin-top: 12px;
}
</style>