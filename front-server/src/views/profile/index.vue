<template>
  <div class="page">
    <el-row :gutter="16">
      <el-col :xs="24" :md="9">
        <div class="panel user-panel">
          <div class="avatar-box">
            <el-avatar :size="76" class="avatar">{{ avatarText }}</el-avatar>
            <div class="name">{{ userStore.displayName }}</div>
            <el-tag size="small" effect="light" class="role">{{ userStore.roleName }}</el-tag>
          </div>
          <el-descriptions :column="1" border class="info-desc">
            <el-descriptions-item label="账号">{{ userStore.userInfo?.username || '—' }}</el-descriptions-item>
            <el-descriptions-item label="姓名">{{ userStore.displayName }}</el-descriptions-item>
            <el-descriptions-item label="角色">{{ userStore.roleName }}</el-descriptions-item>
            <el-descriptions-item label="所属部门">
              {{ userStore.userInfo?.dept || '—' }}
            </el-descriptions-item>
            <el-descriptions-item label="联系电话">
              {{ userStore.userInfo?.phone || '—' }}
            </el-descriptions-item>
          </el-descriptions>
          <div class="login-tip">
            <el-icon><InfoFilled /></el-icon>
            当前登录凭证已保存在本地，退出登录后需重新验证身份。
          </div>
        </div>
      </el-col>

      <el-col :xs="24" :md="15">
        <div class="panel">
          <div class="panel-head">
            <div class="panel-title">修改密码</div>
            <span class="text-muted">密码长度 6-20 位，建议包含字母与数字</span>
          </div>
          <el-form
            ref="formRef"
            :model="form"
            :rules="rules"
            label-width="100px"
            class="pwd-form"
          >
            <el-form-item label="原密码" prop="oldPassword">
              <el-input v-model="form.oldPassword" type="password" show-password placeholder="请输入原密码" />
            </el-form-item>
            <el-form-item label="新密码" prop="newPassword">
              <el-input v-model="form.newPassword" type="password" show-password placeholder="请输入新密码" />
            </el-form-item>
            <el-form-item label="确认新密码" prop="confirmPassword">
              <el-input
                v-model="form.confirmPassword"
                type="password"
                show-password
                placeholder="请再次输入新密码"
              />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="submitting" @click="handleSubmit">保存修改</el-button>
              <el-button @click="handleReset">重置</el-button>
            </el-form-item>
          </el-form>
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { InfoFilled } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'

const userStore = useUserStore()
const avatarText = computed(() => (userStore.displayName || '管').slice(0, 1))

const formRef = ref(null)
const submitting = ref(false)
const form = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

const rules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度为 6-20 位', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value && value === form.oldPassword) {
          callback(new Error('新密码不能与原密码相同'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入新密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== form.newPassword) {
          callback(new Error('两次输入的密码不一致'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

const handleSubmit = async () => {
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  submitting.value = true
  setTimeout(() => {
    submitting.value = false
    ElMessage.success('密码修改成功，请牢记新密码')
    formRef.value.resetFields()
  }, 500)
}

const handleReset = () => {
  formRef.value.resetFields()
}
</script>

<style scoped lang="scss">
.user-panel {
  height: 100%;
}

.avatar-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 12px 0 22px;
  border-bottom: 1px dashed var(--line);
  margin-bottom: 18px;
}

.avatar {
  background: linear-gradient(135deg, #3aac6e, #63c48f);
  font-size: 30px;
  font-weight: 600;
}

.name {
  font-size: 17px;
  font-weight: 600;
  margin-top: 12px;
}

.role {
  margin-top: 8px;
  color: var(--brand);
  background: var(--brand-light);
  border-color: #cfe8da;
}

.login-tip {
  display: flex;
  gap: 8px;
  margin-top: 18px;
  font-size: 12px;
  color: var(--text-3);
  background: #f6fbf7;
  padding: 12px;
  border-radius: 10px;
  line-height: 1.7;

  .el-icon {
    color: var(--brand);
    flex-shrink: 0;
    margin-top: 2px;
  }
}

.pwd-form {
  max-width: 440px;
  margin-top: 8px;
}
</style>