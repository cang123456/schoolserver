<template>
  <div class="page">
    <div class="panel">
      <div class="filter-bar">
        <el-date-picker
          v-model="dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
          @change="handleSearch"
        />
        <el-select v-model="query.classId" placeholder="全部班级" clearable @change="handleSearch">
          <el-option v-for="c in classOptions" :key="c.id" :label="c.className" :value="c.id" />
        </el-select>
        <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
        <el-button :icon="Refresh" @click="handleReset">重置</el-button>
        <div class="spacer"></div>
        <el-button :icon="Download" :loading="exporting" @click="handleExportClass">导出班级汇总</el-button>
        <el-button type="primary" plain :icon="Download" :loading="exporting" @click="handleExportDetail">
          导出明细
        </el-button>
      </div>
    </div>

    <!-- 汇总卡 -->
    <el-row :gutter="16" class="mt16">
      <el-col v-for="item in summaryCards" :key="item.label" :xs="12" :sm="8" :md="4">
        <div class="summary-card">
          <div class="value" :style="{ color: item.color }">{{ item.value }}</div>
          <div class="label">{{ item.label }}</div>
        </div>
      </el-col>
    </el-row>

    <!-- 趋势组合图 -->
    <div class="panel mt16">
      <div class="panel-head">
        <div class="panel-title">考勤趋势（柱线组合）</div>
        <span class="text-muted">{{ query.startDate || '—' }} ~ {{ query.endDate || '—' }}</span>
      </div>
      <ChartBox :option="trendOption" :height="320" />
    </div>

    <!-- 按班级统计 -->
    <div class="panel mt16">
      <div class="panel-head">
        <div class="panel-title">按班级统计</div>
        <span class="text-muted">共 {{ byClass.length }} 个班级</span>
      </div>
      <el-table v-loading="loading" :data="byClass" stripe show-summary :summary-method="classSummary">
        <el-table-column prop="className" label="班级" min-width="140" />
        <el-table-column prop="total" label="总记录" width="100" align="center" />
        <el-table-column prop="normal" label="正常" width="90" align="center" />
        <el-table-column prop="late" label="迟到" width="90" align="center" />
        <el-table-column prop="early" label="早退" width="90" align="center" />
        <el-table-column prop="absent" label="缺勤" width="90" align="center" />
        <el-table-column label="出勤率" min-width="160">
          <template #default="{ row }">
            <el-progress
              :percentage="row.rate"
              :stroke-width="8"
              :color="row.rate >= 90 ? '#3AAC6E' : row.rate >= 80 ? '#F5A93C' : '#E4584F'"
            />
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 学生考勤明细 -->
    <div class="panel mt16">
      <div class="panel-head">
        <div class="panel-title">学生考勤明细</div>
        <span class="text-muted">共 {{ detailTotal }} 条</span>
      </div>
      <el-table v-loading="loading" :data="details" stripe>
        <el-table-column prop="studentNo" label="学号" width="130" />
        <el-table-column prop="studentName" label="姓名" width="100" />
        <el-table-column prop="className" label="班级" min-width="130" />
        <el-table-column prop="courseName" label="课程" min-width="150" show-overflow-tooltip />
        <el-table-column prop="attendDate" label="日期" width="120" />
        <el-table-column label="签到时间" width="110">
          <template #default="{ row }">{{ (row.checkTime || '').slice(11) || '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <dict-tag :options="attendanceStatusOptions" :value="row.status" />
          </template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          :total="detailTotal"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="loadStatistics"
          @current-change="loadStatistics"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Search, Refresh, Download } from '@element-plus/icons-vue'
import ChartBox from '@/components/ChartBox.vue'
import { getAttendanceStatistics } from '@/api/attendance'
import { getClassAll } from '@/api/class'
import DictTag from '@/components/DictTag.vue'
import { useDict } from '@/composables/useDict'
import { ATTENDANCE_STATUS_MAP, exportCsv, formatDate, lastDaysRange } from '@/utils'

// 考勤状态统一取字典表
const { options: attendanceStatusOptions } = useDict('attendance_status')

const loading = ref(false)
const exporting = ref(false)
const classOptions = ref([])
const summary = ref({ total: 0, normal: 0, late: 0, early: 0, absent: 0, leave: 0, rate: 0 })
const trend = ref([])
const byClass = ref([])
const details = ref([])
const detailTotal = ref(0)

const initialRange = lastDaysRange(7)
const dateRange = ref([...initialRange])

const query = reactive({
  startDate: initialRange[0],
  endDate: initialRange[1],
  classId: null,
  page: 1,
  size: 10
})

const summaryCards = computed(() => [
  { label: '总记录', value: summary.value.total, color: '#1F2D3D' },
  { label: '正常', value: summary.value.normal, color: '#3AAC6E' },
  { label: '迟到', value: summary.value.late, color: '#F5A93C' },
  { label: '早退', value: summary.value.early, color: '#3981ED' },
  { label: '缺勤', value: summary.value.absent, color: '#E4584F' },
  { label: '出勤率', value: `${summary.value.rate}%`, color: '#3AAC6E' }
])

const trendOption = computed(() => ({
  tooltip: { trigger: 'axis' },
  legend: { right: 0, top: 0, icon: 'circle', itemWidth: 8, itemHeight: 8 },
  grid: { left: 6, right: 12, top: 48, bottom: 0, containLabel: true },
  xAxis: [
    {
      type: 'category',
      data: trend.value.map((i) => i.date.slice(5)),
      axisLine: { lineStyle: { color: '#E8F0EA' } },
      axisTick: { show: false },
      axisLabel: { color: '#93A1B0' }
    }
  ],
  yAxis: [
    {
      type: 'value',
      name: '人次',
      nameTextStyle: { color: '#93A1B0', fontSize: 12 },
      splitLine: { lineStyle: { color: '#F0F6F2' } },
      axisLabel: { color: '#93A1B0' }
    },
    {
      type: 'value',
      name: '出勤率',
      max: 100,
      min: 0,
      axisLabel: { color: '#93A1B0', formatter: '{value}%' },
      nameTextStyle: { color: '#93A1B0', fontSize: 12 },
      splitLine: { show: false }
    }
  ],
  series: [
    { name: '正常', type: 'bar', barWidth: 14, itemStyle: { color: '#3AAC6E', borderRadius: [4, 4, 0, 0] }, data: trend.value.map((i) => i.normal) },
    { name: '迟到', type: 'bar', barWidth: 14, itemStyle: { color: '#F5A93C', borderRadius: [4, 4, 0, 0] }, data: trend.value.map((i) => i.late) },
    { name: '缺勤', type: 'bar', barWidth: 14, itemStyle: { color: '#E4584F', borderRadius: [4, 4, 0, 0] }, data: trend.value.map((i) => i.absent) },
    {
      name: '出勤率',
      type: 'line',
      yAxisIndex: 1,
      smooth: true,
      symbolSize: 7,
      itemStyle: { color: '#3981ED' },
      lineStyle: { width: 2 },
      data: trend.value.map((i) => {
        const total = i.total ?? i.normal + i.late + i.absent
        return total ? Number(((i.normal / total) * 100).toFixed(1)) : 0
      })
    }
  ]
}))

const classSummary = ({ columns, data }) => {
  return columns.map((column, index) => {
    if (index === 0) return '合计'
    if (['total', 'normal', 'late', 'early', 'absent'].includes(column.property)) {
      return data.reduce((sum, item) => sum + Number(item[column.property] || 0), 0)
    }
    // 合计出勤率与顶部汇总口径保持一致：(正常+迟到+早退)/总记录
    if (column.label === '出勤率') {
      const total = data.reduce((sum, item) => sum + item.total, 0)
      const attended = data.reduce((sum, item) => sum + item.normal + item.late + item.early, 0)
      return total ? `${((attended / total) * 100).toFixed(1)}%` : '0%'
    }
    return ''
  })
}

const loadStatistics = async () => {
  loading.value = true
  try {
    const res = await getAttendanceStatistics({
      startDate: query.startDate,
      endDate: query.endDate,
      classId: query.classId,
      page: query.page,
      size: query.size
    })
    summary.value = res.summary
    trend.value = res.trend
    byClass.value = res.byClass
    details.value = res.details.records
    detailTotal.value = res.details.total
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  query.startDate = dateRange.value?.[0] || ''
  query.endDate = dateRange.value?.[1] || ''
  query.page = 1
  loadStatistics()
}

const handleReset = () => {
  dateRange.value = [...initialRange]
  query.classId = null
  handleSearch()
}

const handleExportClass = async () => {
  exporting.value = true
  try {
    const res = await getAttendanceStatistics({
      startDate: query.startDate,
      endDate: query.endDate,
      classId: query.classId
    })
    exportCsv(
      `考勤班级汇总_${formatDate(new Date())}`,
      [
        { label: '班级', prop: 'className' },
        { label: '总记录', prop: 'total' },
        { label: '正常', prop: 'normal' },
        { label: '迟到', prop: 'late' },
        { label: '早退', prop: 'early' },
        { label: '缺勤', prop: 'absent' },
        { label: '出勤率(%)', prop: 'rate' }
      ],
      res.byClass
    )
    ElMessage.success('班级汇总已导出')
  } finally {
    exporting.value = false
  }
}

const handleExportDetail = async () => {
  exporting.value = true
  try {
    const res = await getAttendanceStatistics({
      startDate: query.startDate,
      endDate: query.endDate,
      classId: query.classId,
      page: 1,
      size: 9999
    })
    exportCsv(
      `考勤明细_${formatDate(new Date())}`,
      [
        { label: '学号', prop: 'studentNo' },
        { label: '姓名', prop: 'studentName' },
        { label: '班级', prop: 'className' },
        { label: '课程', prop: 'courseName' },
        { label: '日期', prop: 'attendDate' },
        { label: '签到时间', value: (row) => row.checkTime || '' },
        { label: '状态', value: (row) => ATTENDANCE_STATUS_MAP[row.status]?.text || row.status }
      ],
      res.details.records
    )
    ElMessage.success(`已导出 ${res.details.total} 条明细`)
  } finally {
    exporting.value = false
  }
}

onMounted(async () => {
  classOptions.value = await getClassAll()
  loadStatistics()
})
</script>

<style scoped lang="scss">
.mt16 {
  margin-top: 16px;
}

.spacer {
  flex: 1;
}

.summary-card {
  background: #fff;
  border-radius: var(--radius-card);
  box-shadow: var(--shadow-card);
  padding: 18px 20px;
  text-align: center;

  .value {
    font-size: 26px;
    font-weight: 700;
    line-height: 1.1;
  }

  .label {
    font-size: 13px;
    color: var(--text-3);
    margin-top: 8px;
  }
}
</style>