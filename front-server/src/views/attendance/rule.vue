<template>
  <div class="page">
    <div class="panel">
      <div class="panel-head">
        <div class="panel-title">考勤规则设置</div>
        <div class="gap-8">
          <span class="text-muted">当前编辑：</span>
          <el-radio-group v-model="currentId" size="small" @change="handleRuleChange">
            <el-radio-button v-for="r in rules" :key="r.id" :value="r.id">{{ r.ruleName }}</el-radio-button>
          </el-radio-group>
        </div>
      </div>

      <el-form
        v-if="rule"
        v-loading="loading"
        :model="form"
        label-width="120px"
        class="rule-form"
      >
        <el-row :gutter="24">
          <el-col :xs="24" :md="12">
            <el-form-item label="规则名称">
              <el-input v-model="form.ruleName" placeholder="请输入规则名称" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="是否启用">
              <el-switch v-model="form.enable" :active-value="1" :inactive-value="0" active-text="启用" inactive-text="停用" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="签到开始时间">
              <el-time-select
                v-model="form.workStart"
                start="06:00"
                step="00:05"
                end="22:00"
                placeholder="选择时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="签到结束时间">
              <el-time-select
                v-model="form.workEnd"
                start="06:00"
                step="00:05"
                end="22:00"
                placeholder="选择时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="迟到阈值">
              <el-input-number v-model="form.lateMinutes" :min="0" :max="60" :step="1" />
              <span class="unit">分钟（超过签到开始时间 N 分钟判为迟到）</span>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="早退阈值">
              <el-input-number v-model="form.earlyMinutes" :min="0" :max="60" :step="1" />
              <span class="unit">分钟（早于下课 N 分钟离开判为早退）</span>
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="WiFi 名称">
              <el-input v-model="form.wifiName" placeholder="如 HNAU-Campus" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="12">
            <el-form-item label="有效半径">
              <el-input-number v-model="form.radius" :min="10" :max="2000" :step="10" />
              <span class="unit">米</span>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="打卡地点">
              <el-input v-model="form.address" placeholder="如 龙子湖校区第一教学楼" />
            </el-form-item>
          </el-col>
        </el-row>

        <div class="form-footer">
          <el-button type="primary" :loading="saving" @click="handleSave">保存规则</el-button>
          <el-button @click="handleRuleChange">恢复</el-button>
        </div>
      </el-form>
    </div>

    <div class="panel tips">
      <div class="panel-title">规则说明</div>
      <ul>
        <li>签到窗口内且处于有效半径范围内方可成功打卡，超时视为迟到。</li>
        <li>学生需连接指定 WiFi 并处于有效半径范围内方可成功打卡。</li>
        <li>考勤规则修改后立即生效，已产生的历史考勤记录不会重新计算。</li>
      </ul>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getAttendanceRules, updateAttendanceRule } from '@/api/attendance'

const loading = ref(false)
const saving = ref(false)
const rules = ref([])
const currentId = ref(null)

const form = reactive({
  id: null,
  ruleName: '',
  workStart: '07:30',
  workEnd: '08:10',
  lateMinutes: 10,
  earlyMinutes: 15,
  wifiName: '',
  address: '',
  radius: 200,
  enable: 1
})

const rule = computed(() => rules.value.find((r) => r.id === currentId.value))

const handleRuleChange = () => {
  const target = rule.value
  if (!target) return
  Object.assign(form, target)
}

const loadData = async () => {
  loading.value = true
  try {
    rules.value = await getAttendanceRules()
    if (rules.value.length) {
      currentId.value = rules.value[0].id
      handleRuleChange()
    }
  } finally {
    loading.value = false
  }
}

const handleSave = async () => {
  saving.value = true
  try {
    const payload = {
      ruleName: form.ruleName,
      workStart: form.workStart,
      workEnd: form.workEnd,
      lateMinutes: form.lateMinutes,
      earlyMinutes: form.earlyMinutes,
      wifiName: form.wifiName,
      address: form.address,
      radius: form.radius,
      enable: form.enable
    }
    await updateAttendanceRule(form.id, payload)
    const index = rules.value.findIndex((r) => r.id === form.id)
    if (index >= 0) rules.value[index] = { ...rules.value[index], ...payload }
    ElMessage.success('考勤规则已保存')
  } finally {
    saving.value = false
  }
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.rule-form {
  max-width: 1080px;
}

.unit {
  margin-left: 10px;
  font-size: 12px;
  color: var(--text-3);
}

.form-footer {
  padding-left: 120px;
  margin-top: 8px;
}

.tips {
  ul {
    margin: 12px 0 0;
    padding-left: 20px;
    color: var(--text-2);
    font-size: 13px;
    line-height: 2;
  }
}
</style>