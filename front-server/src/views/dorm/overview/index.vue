<template>
  <div class="page">
    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">宿舍概览</div>
        <el-button :icon="Refresh" :loading="loading" @click="loadData">刷新</el-button>
      </div>
      <el-row v-loading="loading" :gutter="16" class="stat-row">
        <el-col v-for="item in statCards" :key="item.label" :xs="12" :sm="12" :md="6">
          <div class="stat-card">
            <div class="stat-icon" :style="{ background: item.color }">
              <el-icon><component :is="item.icon" /></el-icon>
            </div>
            <div>
              <div class="stat-label">{{ item.label }}</div>
              <div class="stat-value">{{ item.value }}</div>
              <div class="stat-extra">{{ item.extra }}</div>
            </div>
          </div>
        </el-col>
      </el-row>
    </div>

    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">当前批次</div>
        <span v-if="session.serverTime" class="text-muted">服务器时间：{{ session.serverTime }}</span>
      </div>
      <div v-loading="loading" class="session-card">
        <div class="session-main">
          <div>
            <div class="session-label">批次名称</div>
            <div class="session-name">{{ session.sessionName || '暂无批次' }}</div>
          </div>
          <el-tag :type="sessionStatus.type" effect="light" size="large">
            {{ sessionStatus.text }}
          </el-tag>
        </div>
        <div v-if="session.startTime || session.endTime" class="session-time">
          <div>
            <span class="session-label">开始时间</span>
            <span class="session-time-value">{{ session.startTime || '-' }}</span>
          </div>
          <div>
            <span class="session-label">结束时间</span>
            <span class="session-time-value">{{ session.endTime || '-' }}</span>
          </div>
        </div>
        <div v-else class="session-empty text-muted">
          当前没有可展示的选房批次，请前往「开放时段」配置并启用批次。
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { Refresh, OfficeBuilding, House, Tickets, CircleCheck, User, Remove, Finished, UserFilled } from '@element-plus/icons-vue'
import { getDormOverview } from '@/api/dorm'

const SESSION_STATUS_MAP = {
  OPEN: { text: '进行中', type: 'success' },
  UPCOMING: { text: '未开始', type: 'warning' },
  CLOSED: { text: '已结束', type: 'info' },
  DISABLED: { text: '已停用', type: 'danger' },
  NONE: { text: '暂无批次', type: 'info' }
}

const loading = ref(false)
const overview = ref({})
const session = ref({ status: 'NONE' })

const sessionStatus = computed(
  () => SESSION_STATUS_MAP[session.value.status] || SESSION_STATUS_MAP.NONE
)

const statCards = computed(() => [
  {
    label: '楼栋数',
    value: overview.value.buildingCount ?? '-',
    extra: '全部宿舍楼栋',
    icon: OfficeBuilding,
    color: 'linear-gradient(135deg,#3AAC6E,#63C48F)'
  },
  {
    label: '房间数',
    value: overview.value.roomCount ?? '-',
    extra: '全部宿舍房间',
    icon: House,
    color: 'linear-gradient(135deg,#3981ED,#6BA4F5)'
  },
  {
    label: '床位数',
    value: overview.value.bedCount ?? '-',
    extra: '全部床位资源',
    icon: Tickets,
    color: 'linear-gradient(135deg,#7B61FF,#A18CFF)'
  },
  {
    label: '空闲床位',
    value: overview.value.freeBeds ?? '-',
    extra: '当前可分配床位',
    icon: CircleCheck,
    color: 'linear-gradient(135deg,#22B07D,#5BD3A6)'
  },
  {
    label: '已分配床位',
    value: overview.value.assignedBeds ?? '-',
    extra: '已被学生占用',
    icon: User,
    color: 'linear-gradient(135deg,#F5A93C,#F8C077)'
  },
  {
    label: '停用床位',
    value: overview.value.disabledBeds ?? '-',
    extra: '暂不可分配',
    icon: Remove,
    color: 'linear-gradient(135deg,#8B9AAB,#B3BFCC)'
  },
  {
    label: '有效分配',
    value: overview.value.activeAssignments ?? '-',
    extra: '当前有效分配记录',
    icon: Finished,
    color: 'linear-gradient(135deg,#E4584F,#F08379)'
  },
  {
    label: '已参与学生',
    value: overview.value.participatedStudents ?? '-',
    extra: '已成功选房学生数',
    icon: UserFilled,
    color: 'linear-gradient(135deg,#2F8C59,#4EB77F)'
  }
])

const loadData = async () => {
  loading.value = true
  try {
    const res = await getDormOverview()
    overview.value = res || {}
    session.value = res?.session || { status: 'NONE' }
  } catch (e) {
    // 错误提示由拦截器统一处理
  } finally {
    loading.value = false
  }
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.stat-row {
  row-gap: 16px;
}

.session-card {
  padding: 18px 20px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #fbfdfc;
}

.session-main {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.session-label {
  font-size: 12px;
  color: var(--text-3);
  margin-right: 8px;
}

.session-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-1);
  margin-top: 6px;
}

.session-time {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 40px;
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px dashed var(--line);
  font-size: 13px;
  color: var(--text-2);
}

.session-time-value {
  color: var(--text-1);
}

.session-empty {
  margin-top: 14px;
  font-size: 13px;
}
</style>
