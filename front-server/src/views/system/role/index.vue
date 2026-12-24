<template>
  <div class="page">
    <div class="panel">
      <div class="filter-bar">
        <el-input
          v-model="keyword"
          placeholder="搜索角色名称 / 角色标识"
          :prefix-icon="Search"
          clearable
        />
        <el-button type="primary" :icon="Refresh" @click="loadData">刷新</el-button>
        <div class="spacer"></div>
        <el-button v-permi="'system:role:add'" type="primary" :icon="Plus" @click="openDialog()">
          新增角色
        </el-button>
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">角色列表</div>
        <span class="text-muted">共 {{ filteredList.length }} 个角色</span>
      </div>
      <el-table v-loading="loading" :data="filteredList" stripe>
        <el-table-column prop="roleName" label="角色名称" min-width="140" />
        <el-table-column prop="roleKey" label="角色标识" min-width="140" />
        <el-table-column prop="sort" label="排序" width="80" align="center" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="light">
              {{ row.status === 1 ? '正常' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="remark" label="备注" min-width="200" show-overflow-tooltip />
        <el-table-column prop="createTime" label="创建时间" width="170" />
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button
              v-permi="'system:role:edit'"
              link
              type="primary"
              :icon="Edit"
              @click="openDialog(row)"
            >
              编辑
            </el-button>
            <el-button
              v-permi="'system:role:permi'"
              link
              type="primary"
              :icon="Setting"
              @click="openPermi(row)"
            >
              分配权限
            </el-button>
            <el-button
              v-permi="'system:role:remove'"
              link
              type="danger"
              :icon="Delete"
              @click="handleDelete(row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 新增 / 编辑角色 -->
    <el-dialog v-model="dialog.visible" :title="dialog.title" width="580px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="88px">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="角色名称" prop="roleName">
              <el-input v-model="form.roleName" placeholder="请输入角色名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="角色标识" prop="roleKey">
              <el-input v-model="form.roleKey" placeholder="如 teacher" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序" prop="sort">
              <el-input-number v-model="form.sort" :min="0" :max="999" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-radio-group v-model="form.status">
                <el-radio :value="1">正常</el-radio>
                <el-radio :value="0">停用</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="24">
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
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="dialog.loading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 分配菜单权限 -->
    <el-dialog
      v-model="permi.visible"
      title="分配权限"
      width="480px"
      destroy-on-close
      @opened="applyCheckedKeys"
    >
      <div class="permi-tip text-muted">角色：{{ permi.roleName }}</div>
      <el-tree
        ref="treeRef"
        v-loading="permi.loading"
        :data="menuTree"
        node-key="id"
        show-checkbox
        default-expand-all
        :props="{ label: 'menuName', children: 'children' }"
        class="permi-tree"
      />
      <template #footer>
        <el-button @click="permi.visible = false">取消</el-button>
        <el-button type="primary" :loading="permi.loading" @click="handlePermiSubmit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh, Plus, Edit, Delete, Setting } from '@element-plus/icons-vue'
import {
  getRoleList,
  createRole,
  updateRole,
  deleteRole,
  getRoleMenus,
  assignRoleMenus,
  getMenuTree
} from '@/api/system'

const loading = ref(false)
const list = ref([])
const keyword = ref('')
const menuTree = ref([])

/** 关键字过滤角色名称 / 标识 */
const filteredList = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  if (!kw) return list.value
  return list.value.filter(
    (role) =>
      String(role.roleName || '').toLowerCase().includes(kw) ||
      String(role.roleKey || '').toLowerCase().includes(kw)
  )
})

const formRef = ref(null)
const dialog = reactive({ visible: false, title: '新增角色', loading: false })
const createDefault = () => ({
  id: null,
  roleName: '',
  roleKey: '',
  sort: 0,
  status: 1,
  remark: ''
})
const form = reactive(createDefault())

const rules = {
  roleName: [{ required: true, message: '请输入角色名称', trigger: 'blur' }],
  roleKey: [
    { required: true, message: '请输入角色标识', trigger: 'blur' },
    { pattern: /^[a-zA-Z][\w:-]*$/, message: '以字母开头，可含字母、数字、下划线', trigger: 'blur' }
  ],
  sort: [{ required: true, message: '请输入排序', trigger: 'change' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

const treeRef = ref(null)
const permi = reactive({ visible: false, loading: false, roleId: null, roleName: '', checkedIds: [] })

const loadData = async () => {
  loading.value = true
  try {
    list.value = await getRoleList()
  } finally {
    loading.value = false
  }
}

const loadMenuTree = async () => {
  menuTree.value = await getMenuTree()
}

const openDialog = (row) => {
  Object.assign(form, createDefault())
  dialog.title = row ? '编辑角色' : '新增角色'
  if (row) {
    Object.assign(form, {
      id: row.id,
      roleName: row.roleName,
      roleKey: row.roleKey,
      sort: row.sort ?? 0,
      status: row.status ?? 1,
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
  dialog.loading = true
  try {
    const payload = {
      roleName: form.roleName,
      roleKey: form.roleKey,
      sort: form.sort,
      status: form.status,
      remark: form.remark
    }
    if (form.id) {
      await updateRole(form.id, payload)
      ElMessage.success('修改成功')
    } else {
      await createRole(payload)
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
    await ElMessageBox.confirm(`确定删除角色「${row.roleName}」吗？该操作不可恢复。`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await deleteRole(row.id)
  ElMessage.success('删除成功')
  loadData()
}

/** 弹窗展开后再回填勾选，避免 tree 未渲染 */
const applyCheckedKeys = async () => {
  await nextTick()
  treeRef.value?.setCheckedKeys(permi.checkedIds)
}

/** 打开权限弹窗，先取回该角色已授权的菜单 id */
const openPermi = async (row) => {
  permi.roleId = row.id
  permi.roleName = row.roleName
  permi.checkedIds = []
  permi.visible = true
  permi.loading = true
  try {
    const ids = await getRoleMenus(row.id)
    permi.checkedIds = Array.isArray(ids) ? ids : []
  } finally {
    permi.loading = false
  }
  await applyCheckedKeys()
}

const handlePermiSubmit = async () => {
  if (!treeRef.value) return
  const menuIds = treeRef.value.getCheckedKeys().concat(treeRef.value.getHalfCheckedKeys())
  permi.loading = true
  try {
    await assignRoleMenus(permi.roleId, menuIds)
    ElMessage.success('权限分配成功')
    permi.visible = false
  } finally {
    permi.loading = false
  }
}

onMounted(() => {
  loadData()
  loadMenuTree()
})
</script>

<style scoped lang="scss">
.spacer {
  flex: 1;
}

.permi-tip {
  margin-bottom: 12px;
  font-size: 13px;
}

.permi-tree {
  max-height: 420px;
  overflow: auto;
  padding: 6px 4px;
  border: 1px solid var(--line);
  border-radius: 8px;
}
</style>