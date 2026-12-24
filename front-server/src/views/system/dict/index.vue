<template>
  <div class="page">
    <div class="panel">
      <div class="filter-bar">
        <el-input
          v-model="keyword"
          placeholder="搜索字典名称 / 字典类型"
          :prefix-icon="Search"
          clearable
        />
        <el-button type="primary" :icon="Refresh" @click="loadTypes">刷新</el-button>
        <div class="spacer"></div>
        <el-tag type="info" effect="plain">共 {{ filteredTypes.length }} 个字典类型</el-tag>
      </div>
    </div>

    <div class="panel">
      <div class="dict-layout">
        <!-- 左侧：字典类型 -->
        <div class="dict-side">
          <div class="side-title">字典类型</div>
          <div v-loading="typeLoading" class="type-list">
            <div
              v-for="item in filteredTypes"
              :key="item.dictType"
              class="type-item"
              :class="{ active: item.dictType === activeType }"
              @click="handleSelect(item)"
            >
              <div class="type-name">{{ item.dictName }}</div>
              <div class="type-code">{{ item.dictType }}</div>
            </div>
            <el-empty v-if="!filteredTypes.length" description="暂无字典类型" :image-size="60" />
          </div>
        </div>

        <!-- 右侧：字典数据 -->
        <div class="dict-main">
          <div class="panel-head">
            <div class="panel-title">{{ activeDict?.dictName || '字典数据' }}</div>
            <span class="text-muted">{{ activeType || '请选择左侧字典类型' }}</span>
          </div>
          <el-table v-loading="dataLoading" :data="dataList" stripe>
            <el-table-column prop="dictLabel" label="字典标签" min-width="180" />
            <el-table-column prop="dictValue" label="字典键值" min-width="150" />
            <el-table-column label="标签样式" min-width="150">
              <template #default="{ row }">
                <el-tag :type="row.tagType || 'info'" effect="light">{{ row.tagType || 'info' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="sort" label="排序" width="90" align="center" />
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag :type="row.status === 1 ? 'success' : 'info'" effect="plain">
                  {{ row.status === 1 ? '正常' : '停用' }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { Search, Refresh } from '@element-plus/icons-vue'
import { getDictTypes, getDictData } from '@/api/system'

const typeLoading = ref(false)
const dataLoading = ref(false)
const types = ref([])
const dataList = ref([])
const keyword = ref('')
const activeType = ref('')

/** 当前选中的字典类型对象 */
const activeDict = computed(() => types.value.find((item) => item.dictType === activeType.value))

/** 关键字过滤字典类型 */
const filteredTypes = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  if (!kw) return types.value
  return types.value.filter(
    (item) =>
      String(item.dictName || '').toLowerCase().includes(kw) ||
      String(item.dictType || '').toLowerCase().includes(kw)
  )
})

const loadData = async (dictType) => {
  if (!dictType) {
    dataList.value = []
    return
  }
  dataLoading.value = true
  try {
    dataList.value = (await getDictData(dictType)) || []
  } finally {
    dataLoading.value = false
  }
}

const loadTypes = async () => {
  typeLoading.value = true
  try {
    types.value = (await getDictTypes()) || []
    // 默认选中第一个类型；原选中项已被过滤掉时同样回退到第一个
    if (!types.value.some((item) => item.dictType === activeType.value)) {
      activeType.value = types.value[0]?.dictType || ''
    }
    await loadData(activeType.value)
  } finally {
    typeLoading.value = false
  }
}

const handleSelect = (item) => {
  if (item.dictType === activeType.value) return
  activeType.value = item.dictType
  loadData(item.dictType)
}

onMounted(loadTypes)
</script>

<style scoped lang="scss">
.spacer {
  flex: 1;
}

.dict-layout {
  display: flex;
  align-items: flex-start;
  gap: 16px;
}

.dict-side {
  width: 240px;
  flex-shrink: 0;
  border-right: 1px solid var(--line);
  padding-right: 16px;
}

.side-title {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-2);
  margin-bottom: 10px;
}

.type-list {
  max-height: 560px;
  overflow: auto;
}

.type-item {
  padding: 10px 12px;
  border-radius: 8px;
  cursor: pointer;
  transition: all 0.18s ease;

  &:hover {
    background: var(--brand-light);
  }

  &.active {
    background: var(--brand-light);
    box-shadow: inset 3px 0 0 var(--brand);
  }
}

.type-name {
  font-size: 14px;
  color: var(--text-1);
  margin-bottom: 4px;
}

.type-code {
  font-size: 12px;
  color: var(--text-3);
}

.dict-main {
  flex: 1;
  min-width: 0;
}
</style>