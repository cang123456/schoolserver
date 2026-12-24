<template>
  <div class="login-page">
    <!-- 左侧品牌区 -->
    <div class="brand-side">
      <div class="deco deco-1"></div>
      <div class="deco deco-2"></div>
      <div class="deco deco-3"></div>
      <div class="brand-inner">
        <div class="logo-row">
          <div class="logo">农</div>
          <div>
            <div class="school">河南农业大学</div>
            <div class="school-en">HENAN AGRICULTURAL UNIVERSITY</div>
          </div>
        </div>
        <h1 class="title">智慧考勤与校园服务系统</h1>
        <p class="subtitle">
          基于 WiFi 定位与人脸识别的课堂考勤平台，覆盖学生管理、请假审批、学业预警与数据分析全流程。
        </p>
        <ul class="feature-list">
          <li><span class="dot"></span>一秒无感签到，出勤数据实时同步</li>
          <li><span class="dot"></span>请假审批线上流转，全程留痕</li>
          <li><span class="dot"></span>学业预警智能识别，帮扶及时介入</li>
        </ul>
        <div class="brand-footer">河南省郑州市郑东新区龙子湖高校园区 · 河南农业大学</div>
      </div>
    </div>

    <!-- 右侧登录表单 -->
    <div class="form-side">
      <div class="form-box">
        <h2 class="form-title">管理员登录</h2>
        <p class="form-sub">欢迎回来，请使用您的账号登录管理后台</p>

        <el-form ref="formRef" :model="form" :rules="rules" size="large" @keyup.enter="handleLogin">
          <el-form-item prop="username">
            <el-input v-model="form.username" placeholder="请输入用户名" :prefix-icon="User" clearable />
          </el-form-item>
          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="请输入密码"
              :prefix-icon="Lock"
              show-password
            />
          </el-form-item>
          <div class="form-options">
            <el-checkbox v-model="form.remember">记住我</el-checkbox>
            <span class="link">忘记密码？请联系信息中心</span>
          </div>
          <el-button type="primary" class="login-btn" :loading="loading" @click="handleLogin">
            登 录
          </el-button>
        </el-form>

        <div class="account-tip">
          <div class="tip-title">演示账号（密码均为 123456）</div>
          <div class="tip-list">
            <el-tag
              v-for="item in demoAccounts"
              :key="item.username"
              class="tip-item"
              effect="plain"
              @click="fillAccount(item.username)"
            >
              {{ item.label }}：{{ item.username }} / 123456
            </el-tag>
          </div>
        </div>
      </div>
      <div class="copyright">© 2025 河南农业大学 · 智慧考勤与校园服务系统</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref(null)
const loading = ref(false)
const form = reactive({
  username: '',
  password: '',
  remember: true
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度不少于 6 位', trigger: 'blur' }
  ]
}

const demoAccounts = [
  { label: '管理员', username: 'admin' },
  { label: '教师', username: 'teacher' },
  { label: '学生', username: 'student' }
]

const fillAccount = (username) => {
  form.username = username
  form.password = '123456'
}

onMounted(() => {
  const remembered = localStorage.getItem('rememberUsername')
  if (remembered) {
    form.username = remembered
    form.remember = true
  }
})

const handleLogin = async () => {
  if (!formRef.value) return
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  loading.value = true
  try {
    await userStore.login({ username: form.username.trim(), password: form.password })
    if (form.remember) {
      localStorage.setItem('rememberUsername', form.username.trim())
    } else {
      localStorage.removeItem('rememberUsername')
    }
    ElMessage.success('登录成功，欢迎回来')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/dashboard'
    router.replace(redirect)
  } catch (e) {
    // 错误提示已由请求拦截器统一处理
  } finally {
    loading.value = false
  }
}
</script>

<style scoped lang="scss">
.login-page {
  min-height: 100vh;
  display: flex;
  background: #fff;
}

/* ---------- 左侧品牌 ---------- */
.brand-side {
  position: relative;
  flex: 1.05;
  min-width: 0;
  background: linear-gradient(150deg, #2f8c59 0%, #3aac6e 48%, #5cc389 100%);
  color: #fff;
  overflow: hidden;
  display: flex;
  align-items: center;
}

.deco {
  position: absolute;
  border-radius: 50%;
  border: 1px solid rgba(255, 255, 255, 0.22);
}

.deco-1 {
  width: 520px;
  height: 520px;
  right: -180px;
  top: -160px;
  background: rgba(255, 255, 255, 0.06);
}

.deco-2 {
  width: 300px;
  height: 300px;
  left: -110px;
  bottom: -90px;
  background: rgba(255, 255, 255, 0.08);
}

.deco-3 {
  width: 160px;
  height: 160px;
  right: 14%;
  bottom: 12%;
  border-radius: 36px;
  transform: rotate(18deg);
  background: rgba(255, 255, 255, 0.07);
}

.brand-inner {
  position: relative;
  z-index: 2;
  padding: 0 clamp(40px, 6vw, 88px);
  max-width: 640px;
}

.logo-row {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 46px;
}

.logo {
  width: 46px;
  height: 46px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.18);
  border: 1px solid rgba(255, 255, 255, 0.35);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  font-weight: 700;
}

.school {
  font-size: 17px;
  font-weight: 600;
  letter-spacing: 1px;
}

.school-en {
  font-size: 10px;
  letter-spacing: 0.6px;
  opacity: 0.7;
  margin-top: 3px;
}

.title {
  font-size: clamp(26px, 3vw, 38px);
  line-height: 1.35;
  margin: 0 0 18px;
  font-weight: 700;
  letter-spacing: 1px;
}

.subtitle {
  font-size: 14px;
  line-height: 1.9;
  opacity: 0.88;
  margin: 0 0 32px;
  max-width: 460px;
}

.feature-list {
  list-style: none;
  padding: 0;
  margin: 0 0 56px;

  li {
    display: flex;
    align-items: center;
    gap: 10px;
    font-size: 14px;
    opacity: 0.94;
    margin-bottom: 14px;
  }

  .dot {
    width: 7px;
    height: 7px;
    border-radius: 50%;
    background: #fff;
    box-shadow: 0 0 0 4px rgba(255, 255, 255, 0.18);
    flex-shrink: 0;
  }
}

.brand-footer {
  font-size: 12px;
  opacity: 0.7;
  letter-spacing: 0.4px;
}

/* ---------- 右侧表单 ---------- */
.form-side {
  flex: 0 0 460px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px;
  background: #fff;
}

.form-box {
  width: 100%;
  max-width: 340px;
}

.form-title {
  font-size: 24px;
  margin: 0 0 8px;
  color: var(--text-1);
  font-weight: 700;
}

.form-sub {
  font-size: 13px;
  color: var(--text-3);
  margin: 0 0 30px;
}

.form-options {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: -4px 0 22px;
  font-size: 12px;
}

.link {
  color: var(--text-3);
}

.login-btn {
  width: 100%;
  height: 44px;
  font-size: 15px;
  letter-spacing: 4px;
  border-radius: 10px;
  background: linear-gradient(135deg, #3aac6e, #55bd85);
  border: none;
  box-shadow: 0 8px 18px rgba(58, 172, 110, 0.28);
}

.account-tip {
  margin-top: 34px;
  padding: 14px 16px;
  border-radius: 10px;
  background: #f6fbf7;
  border: 1px dashed #cfe8da;
}

.tip-title {
  font-size: 12px;
  color: var(--text-3);
  margin-bottom: 10px;
}

.tip-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tip-item {
  cursor: pointer;
  font-size: 12px;
  background: #fff;
  color: var(--brand);
  border-color: #cfe8da;

  &:hover {
    background: var(--brand-light);
  }
}

.copyright {
  margin-top: 40px;
  font-size: 12px;
  color: var(--text-3);
}

:deep(.el-form-item) {
  margin-bottom: 18px;
}

:deep(.el-input__wrapper) {
  border-radius: 10px;
  box-shadow: 0 0 0 1px var(--line) inset;
  padding: 2px 12px;

  &:hover {
    box-shadow: 0 0 0 1px #c1e7d1 inset;
  }
}

:deep(.el-input__inner) {
  height: 40px;
}

@media (max-width: 960px) {
  .brand-side {
    display: none;
  }

  .form-side {
    flex: 1;
  }
}
</style>