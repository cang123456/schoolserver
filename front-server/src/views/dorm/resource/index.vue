<template>
  <div class="page">
    <!-- 顶部筛选：选择楼栋 -->
    <div class="panel">
      <div class="filter-bar">
        <el-select
          v-model="selectedBuildingId"
          placeholder="请选择楼栋"
          filterable
          clearable
          style="width: 240px"
          @change="handleBuildingChange"
        >
          <el-option v-for="b in buildings" :key="b.id" :label="b.buildingName" :value="b.id" />
        </el-select>
        <el-button type="primary" :icon="Refresh" @click="handleRefresh">刷新</el-button>
        <span class="text-muted">
          {{
            selectedBuildingId
              ? `当前楼栋：${selectedBuildingName}${selectedRoom ? ` / ${selectedRoom.roomNo}` : ''}`
              : '选择楼栋后依次管理其房间与床位'
          }}
        </span>
      </div>
    </div>

    <!-- 楼栋管理 -->
    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">楼栋管理</div>
        <div class="gap-8">
          <span class="text-muted">共 {{ buildings.length }} 栋</span>
          <el-button type="primary" :icon="Plus" @click="openBuildingDialog()">新增楼栋</el-button>
        </div>
      </div>
      <el-table
        v-loading="buildingLoading"
        :data="buildings"
        row-key="id"
        stripe
        highlight-current-row
        :row-class-name="buildingRowClass"
        @row-click="handleBuildingRowClick"
      >
        <el-table-column prop="buildingName" label="楼栋名称" min-width="150" />
        <el-table-column label="性别" width="80" align="center">
          <template #default="{ row }">{{ genderLabel(row.gender) }}</template>
        </el-table-column>
        <el-table-column prop="area" label="区域" min-width="110" />
        <el-table-column prop="floors" label="楼层数" width="90" align="center" />
        <el-table-column prop="roomCount" label="房间数" width="90" align="center" />
        <el-table-column prop="bedCount" label="床位数" width="90" align="center" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="light">
              {{ row.status === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="140" show-overflow-tooltip />
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <div @click.stop>
              <el-button link type="primary" :icon="Edit" @click="openBuildingDialog(row)">编辑</el-button>
              <el-button
                link
                :type="row.status === 1 ? 'warning' : 'success'"
                @click="handleToggleBuildingStatus(row)"
              >
                {{ row.status === 1 ? '停用' : '启用' }}
              </el-button>
              <el-button link type="danger" :icon="Delete" @click="handleDeleteBuilding(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 房间管理 -->
    <div v-if="selectedBuildingId" class="panel">
      <div class="panel-head">
        <div class="panel-title">房间管理 · {{ selectedBuildingName }}</div>
        <div class="gap-8">
          <span class="text-muted">共 {{ rooms.length }} 间，点击房间行管理床位</span>
          <el-button type="primary" :icon="Plus" @click="openRoomDialog()">新增房间</el-button>
        </div>
      </div>
      <el-table
        v-loading="roomLoading"
        :data="rooms"
        row-key="id"
        stripe
        highlight-current-row
        :row-class-name="roomRowClass"
        @row-click="handleRoomRowClick"
      >
        <el-table-column prop="floorNo" label="楼层" width="80" align="center" />
        <el-table-column prop="roomNo" label="房间号" min-width="120" />
        <el-table-column prop="roomType" label="房型" min-width="120" />
        <el-table-column prop="bedCount" label="床位数" width="90" align="center" />
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="light">
              {{ row.status === 1 ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <div @click.stop>
              <el-button link type="primary" :icon="Edit" @click="openRoomDialog(row)">编辑</el-button>
              <el-button link type="danger" :icon="Delete" @click="handleDeleteRoom(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 床位管理 -->
    <div v-if="selectedRoomId" class="panel">
      <div class="panel-head">
        <div class="panel-title">
          床位管理 · {{ selectedBuildingName }} / {{ selectedRoom?.roomNo || '' }}
        </div>
        <div class="gap-8">
          <span class="text-muted">共 {{ beds.length }} 张床位</span>
          <el-button type="primary" :icon="Plus" @click="openBedDialog()">新增床位</el-button>
        </div>
      </div>
      <el-table v-loading="bedLoading" :data="beds" row-key="id" stripe>
        <el-table-column prop="bedNo" label="床位编号" width="110" />
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="BED_STATUS_MAP[row.status]?.type || 'info'" effect="light">
              {{ BED_STATUS_MAP[row.status]?.text || '-' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="占用人" min-width="110">
          <template #default="{ row }">{{ row.occupantName || '-' }}</template>
        </el-table-column>
        <el-table-column label="占用学号" min-width="130">
          <template #default="{ row }">{{ row.occupantNo || '-' }}</template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :icon="Edit" @click="openBedDialog(row)">编辑</el-button>
            <el-tooltip
              v-if="row.status === 1"
              content="已分配床位需先释放分配后才能停用"
              placement="top"
            >
              <span class="btn-wrap">
                <el-button v-permi="'dorm:bed:disable'" link type="warning" :icon="Lock" disabled>
                  停用
                </el-button>
              </span>
            </el-tooltip>
            <el-button
              v-else
              v-permi="'dorm:bed:disable'"
              link
              :type="row.status === 2 ? 'success' : 'warning'"
              :icon="row.status === 2 ? Unlock : Lock"
              @click="handleToggleBedStatus(row)"
            >
              {{ row.status === 2 ? '启用' : '停用' }}
            </el-button>
            <el-button link type="danger" :icon="Delete" @click="handleDeleteBed(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 楼栋新增 / 编辑 -->
    <el-dialog v-model="buildingDialog.visible" :title="buildingDialog.title" width="560px" destroy-on-close>
      <el-form ref="buildingFormRef" :model="buildingForm" :rules="buildingRules" label-width="88px">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="楼栋名称" prop="buildingName">
              <el-input v-model="buildingForm.buildingName" maxlength="50" placeholder="请输入楼栋名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="楼栋性别" prop="gender">
              <el-select v-model="buildingForm.gender" style="width: 100%">
                <el-option label="男" value="M" />
                <el-option label="女" value="F" />
                <el-option label="混" value="MIX" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="区域" prop="area">
              <el-input v-model="buildingForm.area" maxlength="50" placeholder="如 东区" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="楼层数" prop="floors">
              <el-input-number v-model="buildingForm.floors" :min="1" :max="99" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-radio-group v-model="buildingForm.status">
                <el-radio :value="1">启用</el-radio>
                <el-radio :value="0">停用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注" prop="remark">
              <el-input
                v-model="buildingForm.remark"
                type="textarea"
                :rows="3"
                maxlength="200"
                show-word-limit
                placeholder="请输入备注"
              />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="buildingDialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="buildingDialog.loading" @click="handleBuildingSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 房间新增 / 编辑 -->
    <el-dialog v-model="roomDialog.visible" :title="roomDialog.title" width="520px" destroy-on-close>
      <el-form ref="roomFormRef" :model="roomForm" :rules="roomRules" label-width="88px">
        <el-form-item label="所属楼栋">
          <el-input :model-value="selectedBuildingName" disabled />
        </el-form-item>
        <el-form-item label="楼层" prop="floorNo">
          <el-input-number v-model="roomForm.floorNo" :min="1" :max="99" style="width: 100%" />
        </el-form-item>
        <el-form-item label="房间号" prop="roomNo">
          <el-input v-model="roomForm.roomNo" maxlength="20" placeholder="如 301" />
        </el-form-item>
        <el-form-item label="房型" prop="roomType">
          <el-input v-model="roomForm.roomType" maxlength="20" placeholder="默认 STANDARD" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="roomForm.status">
            <el-radio :value="1">启用</el-radio>
            <el-radio :value="0">停用</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="roomDialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="roomDialog.loading" @click="handleRoomSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 床位新增 / 编辑 -->
    <el-dialog v-model="bedDialog.visible" :title="bedDialog.title" width="480px" destroy-on-close>
      <el-form ref="bedFormRef" :model="bedForm" :rules="bedRules" label-width="88px">
        <el-form-item label="所属房间">
          <el-input :model-value="selectedRoomLabel" disabled />
        </el-form-item>
        <el-form-item label="床位编号" prop="bedNo">
          <el-input v-model="bedForm.bedNo" maxlength="20" placeholder="如 1" />
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="bedForm.remark" maxlength="100" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="bedDialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="bedDialog.loading" @click="handleBedSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Plus, Edit, Delete, Lock, Unlock } from '@element-plus/icons-vue'
import {
  getDormBuildings,
  createDormBuilding,
  updateDormBuilding,
  deleteDormBuilding,
  getDormRooms,
  createDormRoom,
  updateDormRoom,
  deleteDormRoom,
  getDormBeds,
  createDormBed,
  updateDormBed,
  deleteDormBed,
  updateDormBedStatus
} from '@/api/dorm'

const BED_STATUS_MAP = {
  0: { text: '空闲', type: 'success' },
  1: { text: '已分配', type: 'warning' },
  2: { text: '停用', type: 'info' }
}

const GENDER_MAP = {
  M: '男',
  F: '女',
  MIX: '混'
}

const genderLabel = (gender) => GENDER_MAP[gender] || gender || '-'

// ------------------------------ 列表数据与三级选择 ------------------------------
const buildingLoading = ref(false)
const roomLoading = ref(false)
const bedLoading = ref(false)
const buildings = ref([])
const rooms = ref([])
const beds = ref([])
const selectedBuildingId = ref(null)
const selectedRoomId = ref(null)

const selectedBuildingName = computed(
  () => buildings.value.find((b) => b.id === selectedBuildingId.value)?.buildingName || ''
)
const selectedRoom = computed(() => rooms.value.find((r) => r.id === selectedRoomId.value) || null)
const selectedRoomLabel = computed(
  () => `${selectedBuildingName.value} / ${selectedRoom.value?.roomNo || ''}`.trim()
)

const buildingRowClass = ({ row }) => (row.id === selectedBuildingId.value ? 'selected-row' : '')
const roomRowClass = ({ row }) => (row.id === selectedRoomId.value ? 'selected-row' : '')

const loadBuildings = async () => {
  buildingLoading.value = true
  try {
    buildings.value = (await getDormBuildings()) || []
    if (selectedBuildingId.value && !buildings.value.some((b) => b.id === selectedBuildingId.value)) {
      handleBuildingChange(null)
    }
  } catch (e) {
    // 错误提示由拦截器统一处理
  } finally {
    buildingLoading.value = false
  }
}

const loadRooms = async (buildingId) => {
  if (!buildingId) {
    rooms.value = []
    return
  }
  roomLoading.value = true
  try {
    const list = (await getDormRooms(buildingId)) || []
    if (selectedBuildingId.value !== buildingId) return
    rooms.value = list
    if (selectedRoomId.value && !list.some((r) => r.id === selectedRoomId.value)) {
      selectedRoomId.value = null
      beds.value = []
    }
  } catch (e) {
    if (selectedBuildingId.value === buildingId) rooms.value = []
  } finally {
    roomLoading.value = false
  }
}

const loadBeds = async (roomId) => {
  if (!roomId) {
    beds.value = []
    return
  }
  bedLoading.value = true
  try {
    const list = (await getDormBeds(roomId)) || []
    if (selectedRoomId.value !== roomId) return
    beds.value = list
  } catch (e) {
    if (selectedRoomId.value === roomId) beds.value = []
  } finally {
    bedLoading.value = false
  }
}

const handleBuildingChange = (val) => {
  selectedBuildingId.value = val || null
  selectedRoomId.value = null
  rooms.value = []
  beds.value = []
  if (selectedBuildingId.value) {
    loadRooms(selectedBuildingId.value)
  }
}

const handleBuildingRowClick = (row) => {
  if (row.id !== selectedBuildingId.value) {
    handleBuildingChange(row.id)
  }
}

const handleRoomRowClick = (row) => {
  if (row.id !== selectedRoomId.value) {
    selectedRoomId.value = row.id
    beds.value = []
    loadBeds(row.id)
  }
}

const handleRefresh = () => {
  loadBuildings()
  if (selectedBuildingId.value) loadRooms(selectedBuildingId.value)
  if (selectedRoomId.value) loadBeds(selectedRoomId.value)
}

// ------------------------------ 楼栋增删改 ------------------------------
const buildingFormRef = ref(null)
const buildingDialog = reactive({ visible: false, title: '新增楼栋', loading: false })
const createBuildingDefault = () => ({
  id: null,
  buildingName: '',
  gender: 'M',
  area: '',
  floors: 1,
  status: 1,
  remark: ''
})
const buildingForm = reactive(createBuildingDefault())

const buildingRules = {
  buildingName: [
    { required: true, message: '请输入楼栋名称', trigger: 'blur' },
    { max: 50, message: '楼栋名称不能超过 50 个字符', trigger: 'blur' }
  ],
  gender: [{ required: true, message: '请选择楼栋性别', trigger: 'change' }],
  area: [{ max: 50, message: '区域不能超过 50 个字符', trigger: 'blur' }],
  floors: [{ required: true, message: '请输入楼层数', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }],
  remark: [{ max: 200, message: '备注不能超过 200 个字符', trigger: 'blur' }]
}

const openBuildingDialog = (row) => {
  Object.assign(buildingForm, createBuildingDefault())
  buildingDialog.title = row ? '编辑楼栋' : '新增楼栋'
  if (row) {
    Object.assign(buildingForm, {
      id: row.id,
      buildingName: row.buildingName || '',
      gender: row.gender || 'M',
      area: row.area || '',
      floors: row.floors ?? 1,
      status: row.status ?? 1,
      remark: row.remark || ''
    })
  }
  buildingDialog.visible = true
}

const buildBuildingPayload = () => ({
  buildingName: buildingForm.buildingName,
  gender: buildingForm.gender,
  area: buildingForm.area,
  floors: buildingForm.floors,
  remark: buildingForm.remark,
  status: buildingForm.status
})

const handleBuildingSubmit = async () => {
  try {
    await buildingFormRef.value.validate()
  } catch (e) {
    return
  }
  buildingDialog.loading = true
  try {
    if (buildingForm.id) {
      await updateDormBuilding(buildingForm.id, buildBuildingPayload())
      ElMessage.success('修改成功')
    } else {
      await createDormBuilding(buildBuildingPayload())
      ElMessage.success('新增成功')
    }
    buildingDialog.visible = false
    await loadBuildings()
    if (selectedBuildingId.value) loadRooms(selectedBuildingId.value)
  } catch (e) {
    // 错误提示由拦截器统一处理
  } finally {
    buildingDialog.loading = false
  }
}

const handleToggleBuildingStatus = async (row) => {
  const next = row.status === 1 ? 0 : 1
  const action = next === 1 ? '启用' : '停用'
  try {
    await ElMessageBox.confirm(`确定${action}楼栋「${row.buildingName}」吗？`, `${action}确认`, {
      type: 'warning',
      confirmButtonText: action,
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  try {
    await updateDormBuilding(row.id, {
      buildingName: row.buildingName,
      gender: row.gender,
      area: row.area,
      floors: row.floors,
      remark: row.remark,
      status: next
    })
    ElMessage.success(`${action}成功`)
    loadBuildings()
  } catch (e) {
    // 错误提示由拦截器统一处理
  }
}

const handleDeleteBuilding = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除楼栋「${row.buildingName}」吗？该操作不可恢复。`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  try {
    await deleteDormBuilding(row.id)
    ElMessage.success('删除成功')
    if (selectedBuildingId.value === row.id) {
      handleBuildingChange(null)
    }
    loadBuildings()
  } catch (e) {
    // 错误提示由拦截器统一处理
  }
}

// ------------------------------ 房间增删改 ------------------------------
const roomFormRef = ref(null)
const roomDialog = reactive({ visible: false, title: '新增房间', loading: false })
const createRoomDefault = () => ({
  id: null,
  floorNo: 1,
  roomNo: '',
  roomType: 'STANDARD',
  status: 1
})
const roomForm = reactive(createRoomDefault())

const roomRules = {
  floorNo: [{ required: true, message: '请输入楼层', trigger: 'change' }],
  roomNo: [
    { required: true, message: '请输入房间号', trigger: 'blur' },
    { max: 20, message: '房间号不能超过 20 个字符', trigger: 'blur' }
  ],
  roomType: [{ max: 20, message: '房型不能超过 20 个字符', trigger: 'blur' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

const openRoomDialog = (row) => {
  if (!selectedBuildingId.value) return
  Object.assign(roomForm, createRoomDefault())
  roomDialog.title = row ? '编辑房间' : '新增房间'
  if (row) {
    Object.assign(roomForm, {
      id: row.id,
      floorNo: row.floorNo ?? 1,
      roomNo: row.roomNo || '',
      roomType: row.roomType || 'STANDARD',
      status: row.status ?? 1
    })
  }
  roomDialog.visible = true
}

const handleRoomSubmit = async () => {
  try {
    await roomFormRef.value.validate()
  } catch (e) {
    return
  }
  roomDialog.loading = true
  try {
    const base = {
      floorNo: roomForm.floorNo,
      roomNo: roomForm.roomNo,
      roomType: roomForm.roomType || 'STANDARD',
      status: roomForm.status
    }
    if (roomForm.id) {
      await updateDormRoom(roomForm.id, base)
      ElMessage.success('修改成功')
    } else {
      await createDormRoom({ ...base, buildingId: selectedBuildingId.value })
      ElMessage.success('新增成功')
    }
    roomDialog.visible = false
    await loadRooms(selectedBuildingId.value)
    if (selectedRoomId.value) loadBeds(selectedRoomId.value)
    loadBuildings()
  } catch (e) {
    // 错误提示由拦截器统一处理
  } finally {
    roomDialog.loading = false
  }
}

const handleDeleteRoom = async (row) => {
  try {
    await ElMessageBox.confirm(
      `确定删除房间「${selectedBuildingName.value} / ${row.roomNo}」吗？该操作不可恢复。`,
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
    await deleteDormRoom(row.id)
    ElMessage.success('删除成功')
    if (selectedRoomId.value === row.id) {
      selectedRoomId.value = null
      beds.value = []
    }
    loadRooms(selectedBuildingId.value)
    loadBuildings()
  } catch (e) {
    // 错误提示由拦截器统一处理
  }
}

// ------------------------------ 床位增删改与停用 ------------------------------
const bedFormRef = ref(null)
const bedDialog = reactive({ visible: false, title: '新增床位', loading: false })
const createBedDefault = () => ({
  id: null,
  bedNo: '',
  remark: ''
})
const bedForm = reactive(createBedDefault())

const bedRules = {
  bedNo: [
    { required: true, message: '请输入床位编号', trigger: 'blur' },
    { max: 20, message: '床位编号不能超过 20 个字符', trigger: 'blur' }
  ],
  remark: [{ max: 100, message: '备注不能超过 100 个字符', trigger: 'blur' }]
}

const openBedDialog = (row) => {
  if (!selectedRoomId.value) return
  Object.assign(bedForm, createBedDefault())
  bedDialog.title = row ? '编辑床位' : '新增床位'
  if (row) {
    Object.assign(bedForm, {
      id: row.id,
      bedNo: row.bedNo || '',
      remark: row.remark || ''
    })
  }
  bedDialog.visible = true
}

const handleBedSubmit = async () => {
  try {
    await bedFormRef.value.validate()
  } catch (e) {
    return
  }
  bedDialog.loading = true
  try {
    const base = {
      bedNo: bedForm.bedNo,
      remark: bedForm.remark
    }
    if (bedForm.id) {
      await updateDormBed(bedForm.id, base)
      ElMessage.success('修改成功')
    } else {
      await createDormBed({ ...base, roomId: selectedRoomId.value })
      ElMessage.success('新增成功')
    }
    bedDialog.visible = false
    loadBeds(selectedRoomId.value)
    loadRooms(selectedBuildingId.value)
    loadBuildings()
  } catch (e) {
    // 错误提示由拦截器统一处理
  } finally {
    bedDialog.loading = false
  }
}

const handleToggleBedStatus = async (row) => {
  const next = row.status === 2 ? 0 : 2
  const action = next === 2 ? '停用' : '启用'
  try {
    await ElMessageBox.confirm(`确定${action}床位「${row.bedNo}」吗？`, `${action}确认`, {
      type: 'warning',
      confirmButtonText: action,
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  try {
    await updateDormBedStatus(row.id, next)
    ElMessage.success(`${action}成功`)
    loadBeds(selectedRoomId.value)
  } catch (e) {
    // 错误提示由拦截器统一处理
  }
}

const handleDeleteBed = async (row) => {
  try {
    await ElMessageBox.confirm(`确定删除床位「${row.bedNo}」吗？该操作不可恢复。`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  try {
    await deleteDormBed(row.id)
    ElMessage.success('删除成功')
    loadBeds(selectedRoomId.value)
    loadRooms(selectedBuildingId.value)
    loadBuildings()
  } catch (e) {
    // 错误提示由拦截器统一处理
  }
}

onMounted(() => {
  loadBuildings()
})
</script>

<style scoped lang="scss">
.btn-wrap {
  display: inline-flex;
  margin-left: 12px;
}

:deep(.el-table__body tr.selected-row > td.el-table__cell) {
  background: var(--brand-light) !important;
}

:deep(.el-table__body tr) {
  cursor: pointer;
}
</style>
