<template>
  <div class="page dashboard">
    <!-- 统计卡 -->
    <el-row :gutter="16">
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

    <!-- 趋势 + 分布 -->
    <el-row :gutter="16" class="mt16">
      <el-col :xs="24" :md="16">
        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">近 7 天出勤趋势</div>
            <el-radio-group v-model="trendDays" size="small" @change="loadTrend">
              <el-radio-button :value="7">7天</el-radio-button>
              <el-radio-button :value="14">14天</el-radio-button>
            </el-radio-group>
          </div>
          <ChartBox :option="trendOption" :height="300" />
        </div>
      </el-col>
      <el-col :xs="24" :md="8">
        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">考勤状态分布</div>
          </div>
          <ChartBox :option="distributionOption" :height="300" />
        </div>
      </el-col>
    </el-row>

    <!-- 待审批请假 + 学业预警 -->
    <el-row :gutter="16" class="mt16">
      <el-col :xs="24" :md="12">
        <div class="panel full-height">
          <div class="panel-head">
            <div class="panel-title">待审批请假</div>
            <el-button link type="primary" @click="router.push('/leave')">
              查看全部<el-icon class="el-icon--right"><ArrowRight /></el-icon>
            </el-button>
          </div>
          <div v-loading="loading.leave" class="list-wrap">
            <div v-if="!pendingLeaves.length" class="empty">暂无待审批的请假申请</div>
            <div v-for="item in pendingLeaves" :key="item.id" class="list-item" @click="router.push('/leave')">
              <el-avatar :size="34" class="list-avatar">{{ (item.studentName || '?').slice(0, 1) }}</el-avatar>
              <div class="list-main">
                <div class="list-title">
                  {{ item.studentName }}
                  <el-tag size="small" effect="plain" type="warning">{{ item.leaveType }}</el-tag>
                  <span class="days">{{ item.days }} 天</span>
                </div>
                <div class="list-desc">{{ (item.startTime || '').slice(0, 10) }} ~ {{ (item.endTime || '').slice(0, 10) }} · {{ item.className }}</div>
              </div>
              <span class="list-time">{{ (item.createTime || '').slice(5, 16) }}</span>
            </div>
          </div>
        </div>
      </el-col>
      <el-col :xs="24" :md="12">
        <div class="panel full-height">
          <div class="panel-head">
            <div class="panel-title">学业预警</div>
            <el-button link type="primary" @click="router.push('/warning')">
              查看全部<el-icon class="el-icon--right"><ArrowRight /></el-icon>
            </el-button>
          </div>
          <div v-loading="loading.warning" class="list-wrap">
            <div v-if="!pendingWarnings.length" class="empty">暂无待处理的学业预警</div>
            <div v-for="item in pendingWarnings" :key="item.id" class="list-item" @click="router.push('/warning')">
              <el-tag :type="WARNING_LEVEL_MAP[item.level]?.type || 'info'" effect="dark" class="level-tag">
                {{ WARNING_LEVEL_MAP[item.level]?.text || item.level }}
              </el-tag>
              <div class="list-main">
                <div class="list-title">
                  {{ item.studentName }}
                  <span class="class-name">{{ item.className }}</span>
                </div>
                <div class="list-desc">{{ item.content }}</div>
              </div>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 班级出勤率排行 -->
    <div class="panel mt16">
      <div class="panel-head">
        <div class="panel-title">各班级出勤率排行</div>
        <span class="text-muted">统计周期：近 7 天</span>
      </div>
      <div v-loading="loading.rank" class="rank-grid">
        <div v-for="(item, index) in classRank" :key="item.className" class="rank-item">
          <div class="rank-head">
            <span class="rank-no" :class="{ top: index < 3 }">{{ index + 1 }}</span>
            <span class="rank-name">{{ item.className }}</span>
            <span class="rank-rate">{{ item.rate }}%</span>
          </div>
          <el-progress
            :percentage="item.rate"
            :stroke-width="8"
            :show-text="false"
            :color="rankColor(item.rate)"
          />
          <div class="rank-foot">共 {{ item.total }} 条记录 · 正常 {{ item.normal }} · 迟到 {{ item.late }}</div>
        </div>
        <div v-if="!loading.rank && !classRank.length" class="empty">暂无统计数据</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, School, Avatar, Histogram, Tickets } from '@element-plus/icons-vue'
import ChartBox from '@/components/ChartBox.vue'
import { getOverview, getTrend, getDistribution } from '@/api/dashboard'
import { getLeaveList } from '@/api/leave'
import { getWarningList } from '@/api/warning'
import { getAttendanceStatistics } from '@/api/attendance'
import { lastDaysRange, WARNING_LEVEL_MAP } from '@/utils'

const router = useRouter()

const overview = ref({})
const trend = ref([])
const distribution = ref([])
const pendingLeaves = ref([])
const pendingWarnings = ref([])
const classRank = ref([])
const trendDays = ref(7)

const loading = reactive({ leave: false, warning: false, rank: false })

const statCards = computed(() => [
  {
    label: '学生总数',
    value: overview.value.studentCount ?? '-',
    extra: `覆盖 ${overview.value.classCount ?? 0} 个班级`,
    icon: School,
    color: 'linear-gradient(135deg,#3AAC6E,#63C48F)'
  },
  {
    label: '教师总数',
    value: overview.value.teacherCount ?? '-',
    extra: `今日考勤 ${overview.value.todayCheckCount ?? 0} 条`,
    icon: Avatar,
    color: 'linear-gradient(135deg,#3981ED,#6BA4F5)'
  },
  {
    label: '今日出勤率',
    value: `${overview.value.attendanceRate ?? 0}%`,
    extra: '正常签到占比',
    icon: Histogram,
    color: 'linear-gradient(135deg,#F5A93C,#F8C077)'
  },
  {
    label: '待审批请假',
    value: overview.value.leavePending ?? '-',
    extra: `待处理预警 ${overview.value.warningCount ?? 0} 条`,
    icon: Tickets,
    color: 'linear-gradient(135deg,#E4584F,#F08379)'
  }
])

const trendOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  legend: { data: ['正常', '迟到', '缺勤'], right: 0, top: 0, icon: 'circle', itemWidth: 8, itemHeight: 8 },
  grid: { left: 6, right: 16, top: 48, bottom: 0, containLabel: true },
  xAxis: {
    type: 'category',
    boundaryGap: false,
    data: trend.value.map((i) => i.date.slice(5)),
    axisLine: { lineStyle: { color: '#E8F0EA' } },
    axisTick: { show: false },
    axisLabel: { color: '#93A1B0' }
  },
  yAxis: {
    type: 'value',
    splitLine: { lineStyle: { color: '#F0F6F2' } },
    axisLabel: { color: '#93A1B0' }
  },
  series: [
    {
      name: '正常',
      type: 'line',
      smooth: true,
      symbolSize: 6,
      itemStyle: { color: '#3AAC6E' },
      areaStyle: { color: 'rgba(58,172,110,.12)' },
      data: trend.value.map((i) => i.normal)
    },
    {
      name: '迟到',
      type: 'line',
      smooth: true,
      symbolSize: 6,
      itemStyle: { color: '#F5A93C' },
      areaStyle: { color: 'rgba(245,169,60,.10)' },
      data: trend.value.map((i) => i.late)
    },
    {
      name: '缺勤',
      type: 'line',
      smooth: true,
      symbolSize: 6,
      itemStyle: { color: '#E4584F' },
      areaStyle: { color: 'rgba(228,88,79,.08)' },
      data: trend.value.map((i) => i.absent)
    }
  ]
}))

const distributionOption = computed(() => {
  const total = distribution.value.reduce((sum, i) => sum + i.value, 0)
  return {
    tooltip: { trigger: 'item', formatter: '{b}：{c} 条（{d}%）' },
    legend: { bottom: 0, icon: 'circle', itemWidth: 8, itemHeight: 8 },
    title: {
      text: String(total),
      subtext: '考勤记录',
      left: 'center',
      top: '35%',
      textStyle: { fontSize: 22, color: '#1F2D3D', fontWeight: 700 },
      subtextStyle: { fontSize: 12, color: '#93A1B0' }
    },
    series: [
      {
        type: 'pie',
        radius: ['54%', '74%'],
        center: ['50%', '45%'],
        avoidLabelOverlap: true,
        itemStyle: { borderColor: '#fff', borderWidth: 3, borderRadius: 6 },
        label: { show: false },
        labelLine: { show: false },
        data: distribution.value
      }
    ]
  }
})

const rankColor = (rate) => (rate >= 92 ? '#3AAC6E' : rate >= 85 ? '#F5A93C' : '#E4584F')

const loadTrend = async () => {
  trend.value = await getTrend({ days: trendDays.value })
}

const loadRank = async () => {
  loading.rank = true
  try {
    const [startDate, endDate] = lastDaysRange(7)
    const res = await getAttendanceStatistics({ startDate, endDate })
    classRank.value = [...(res.byClass || [])].sort((a, b) => b.rate - a.rate)
  } finally {
    loading.rank = false
  }
}

const loadLeaves = async () => {
  loading.leave = true
  try {
    const res = await getLeaveList({ page: 1, size: 5, status: 'PENDING' })
    pendingLeaves.value = res.records
  } finally {
    loading.leave = false
  }
}

const loadWarnings = async () => {
  loading.warning = true
  try {
    const res = await getWarningList({ page: 1, size: 5, status: 'PENDING' })
    pendingWarnings.value = res.records
  } finally {
    loading.warning = false
  }
}

onMounted(async () => {
  try {
    const [ov, dist] = await Promise.all([getOverview(), getDistribution()])
    overview.value = ov
    distribution.value = dist
    await Promise.all([loadTrend(), loadLeaves(), loadWarnings(), loadRank()])
  } catch (e) {
    // 错误提示由拦截器统一处理
  }
})
</script>

<style scoped lang="scss">
.mt16 {
  margin-top: 16px;
}

.full-height {
  height: 100%;
}

.list-wrap {
  min-height: 250px;
}

.list-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 8px;
  border-radius: 10px;
  cursor: pointer;
  transition: background 0.2s;

  &:hover {
    background: #f6fbf7;
  }
}

.list-avatar {
  background: var(--brand-light);
  color: var(--brand);
  font-size: 13px;
  flex-shrink: 0;
}

.level-tag {
  width: 28px;
  flex-shrink: 0;
  justify-content: center;
}

.list-main {
  flex: 1;
  min-width: 0;
}

.list-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: var(--text-1);
  font-weight: 500;
}

.days {
  font-size: 12px;
  color: var(--orange);
}

.class-name {
  font-size: 12px;
  color: var(--text-3);
  font-weight: 400;
}

.list-desc {
  font-size: 12px;
  color: var(--text-3);
  margin-top: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.list-time {
  font-size: 12px;
  color: var(--text-3);
  flex-shrink: 0;
}

.empty {
  text-align: center;
  color: var(--text-3);
  font-size: 13px;
  padding: 60px 0;
}

.rank-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 18px 28px;
}

.rank-item {
  padding: 4px 0;
}

.rank-head {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.rank-no {
  width: 20px;
  height: 20px;
  border-radius: 6px;
  background: #f0f4f1;
  color: var(--text-3);
  font-size: 12px;
  display: flex;
  align-items: center;
  justify-content: center;

  &.top {
    background: var(--brand-light);
    color: var(--brand);
    font-weight: 700;
  }
}

.rank-name {
  flex: 1;
  font-size: 13px;
  color: var(--text-1);
}

.rank-rate {
  font-size: 13px;
  font-weight: 600;
  color: var(--brand);
}

.rank-foot {
  font-size: 12px;
  color: var(--text-3);
  margin-top: 6px;
}
</style>