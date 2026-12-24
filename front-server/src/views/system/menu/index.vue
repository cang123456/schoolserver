<template>
  <div class="page">
    <div class="panel">
      <div class="filter-bar">
        <span class="text-muted">菜单为树形结构，支持目录（M）、菜单（C）、按钮（F）三级维护</span>
        <div class="spacer"></div>
        <el-button :icon="Refresh" @click="loadData">刷新</el-button>
        <el-button v-permi="'system:menu:add'" type="primary" :icon="Plus" @click="openDialog()">
          新增菜单
        </el-button>
      </div>
    </div>

    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">菜单列表</div>
        <span class="text-muted">共 {{ list.length }} 个顶级节点</span>
      </div>
      <el-table
        v-loading="loading"
        :data="list"
        row-key="id"
        :tree-props="{ children: 'children' }"
        default-expand-all
      >
        <el-table-column prop="menuName" label="菜单名称" min-width="180" />
        <el-table-column label="类型" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="typeTag(row.menuType)" effect="light">
              {{ typeText(row.menuType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="path" label="路由路径" min-width="150" show-overflow-tooltip />
        <el-table-column prop="component" label="组件路径" min-width="200" show-overflow-tooltip />
        <el-table-column prop="perms" label="权限标识" min-width="180" show-overflow-tooltip />
        <el-table-column prop="sort" label="排序" width="80" align="center" />
        <el-table-column label="显示" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.visible === 1 ? 'success' : 'info'" effect="plain">
              {{ row.visible === 1 ? '显示' : '隐藏' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.menuType !== 'F'"
              v-permi="'system:menu:add'"
              link
              type="primary"
              @click="openDialog(null, row)"
            >
              新增下级
            </el-button>
            <el-button
              v-permi="'system:menu:edit'"
              link
              type="primary"
              :icon="Edit"
              @click="openDialog(row)"
            >
              编辑
            </el-button>
            <el-button
              v-permi="'system:menu:remove'"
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

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="660px" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="92px">
        <el-row :gutter="12">
          <el-col :span="24">
            <el-form-item label="上级菜单" prop="parentId">
              <el-tree-select
                v-model="form.parentId"
                :data="parentOptions"
                :props="{ label: 'menuName', children: 'children' }"
                node-key="id"
                check-strictly
                default-expand-all
                placeholder="请选择上级菜单"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="菜单名称" prop="menuName">
              <el-input v-model="form.menuName" placeholder="请输入菜单名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="菜单类型" prop="menuType">
              <el-radio-group v-model="form.menuType">
                <el-radio value="M">目录</el-radio>
                <el-radio value="C">菜单</el-radio>
                <el-radio value="F">按钮</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="路由路径" prop="path">
              <el-input v-model="form.path" placeholder="如 /system/role" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="组件路径" prop="component">
              <el-input v-model="form.component" placeholder="如 system/role/index" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="权限标识" prop="perms">
              <el-input v-model="form.perms" placeholder="如 system:role:list" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="图标" prop="icon">
              <el-input v-model="form.icon" placeholder="如 Setting" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="排序" prop="sort">
              <el-input-number v-model="form.sort" :min="0" :max="999" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="显示状态" prop="visible">
              <el-radio-group v-model="form.visible">
                <el-radio :value="1">显示</el-radio>
                <el-radio :value="0">隐藏</el-radio>
              </el-radio-group>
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
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Plus, Edit, Delete } from '@element-plus/icons-vue'
import { getMenuTree, createMenu, updateMenu, deleteMenu } from '@/api/system'

const loading = ref(false)
const list = ref([])

/** 上级菜单选项：顶级菜单（0）+ 全量菜单树 */
const parentOptions = computed(() => [{ id: 0, menuName: '顶级菜单' }, ...list.value])

const typeTag = (menuType) => (menuType === 'M' ? 'warning' : menuType === 'C' ? 'primary' : 'info')
const typeText = (menuType) => (menuType === 'M' ? '目录' : menuType === 'C' ? '菜单' : '按钮')

const formRef = ref(null)
const dialog = reactive({ visible: false, title: '新增菜单', loading: false })
const createDefault = () => ({
  id: null,
  parentId: 0,
  menuName: '',
  menuType: 'C',
  path: '',
  component: '',
  perms: '',
  icon: '',
  sort: 0,
  visible: 1,
  status: 1
})
const form = reactive(createDefault())

const rules = {
  menuName: [{ required: true, message: '请输入菜单名称', trigger: 'blur' }],
  menuType: [{ required: true, message: '请选择菜单类型', trigger: 'change' }]
}

const loadData = async () => {
  loading.value = true
  try {
    list.value = await getMenuTree()
  } finally {
    loading.value = false
  }
}

/**
 * 打开弹窗
 * @param {object|null} row 编辑时传入的行数据
 * @param {object|null} parent 传入时作为「新增下级」的上级菜单
 */
const openDialog = (row, parent) => {
  Object.assign(form, createDefault())
  if (row) {
    dialog.title = '编辑菜单'
    Object.assign(form, {
      id: row.id,
      parentId: row.parentId ?? 0,
      menuName: row.menuName || '',
      menuType: row.menuType || 'C',
      path: row.path || '',
      component: row.component || '',
      perms: row.perms || '',
      icon: row.icon || '',
      sort: row.sort ?? 0,
      visible: row.visible ?? 1,
      status: row.status ?? 1
    })
  } else {
    dialog.title = parent ? `新增「${parent.menuName}」下级` : '新增菜单'
    form.parentId = parent ? parent.id : 0
    // 新增下级时按上级类型预置默认类型
    if (parent && parent.menuType === 'M') form.menuType = 'C'
    if (parent && parent.menuType === 'C') form.menuType = 'F'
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
      parentId: form.parentId ?? 0,
      menuName: form.menuName,
      menuType: form.menuType,
      path: form.path,
      component: form.component,
      perms: form.perms,
      icon: form.icon,
      sort: form.sort,
      visible: form.visible,
      status: form.status
    }
    if (form.id) {
      await updateMenu(form.id, payload)
      ElMessage.success('修改成功')
    } else {
      await createMenu(payload)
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
    await ElMessageBox.confirm(`确定删除菜单「${row.menuName}」吗？该操作不可恢复。`, '删除确认', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await deleteMenu(row.id)
  ElMessage.success('删除成功')
  loadData()
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.spacer {
  flex: 1;
}
</style>