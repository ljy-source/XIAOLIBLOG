<template>
  <div class="page">
    <div class="page-card profile-card">
      <h2 class="title">个人中心</h2>
      <p class="subtitle">管理你的个人信息 · {{ userStore.nickname }}</p>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="100px"
        v-loading="loading"
        style="max-width: 520px; margin-top: 16px"
      >
        <el-form-item label="头像">
          <el-upload
            class="avatar-uploader"
            :action="uploadUrl"
            :headers="uploadHeaders"
            name="file"
            :show-file-list="false"
            :on-success="onUploadSuccess"
            :on-error="onUploadError"
            accept="image/*"
          >
            <el-avatar :size="72" :src="form.avatar" shape="circle">
              {{ userStore.nickname?.slice(0, 1) }}
            </el-avatar>
          </el-upload>
          <div class="avatar-tip">点击头像更换</div>
        </el-form-item>
        <el-form-item label="用户名">
          <el-input :model-value="form.username" disabled />
        </el-form-item>
        <el-form-item label="昵称" prop="nickname">
          <el-input v-model="form.nickname" placeholder="昵称" maxlength="32" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" placeholder="可选" />
        </el-form-item>
        <el-form-item label="个人简介" prop="bio">
          <el-input v-model="form.bio" type="textarea" :rows="3" placeholder="一句话介绍自己" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="saving" @click="onSubmit">保存修改</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { updateProfile } from '@/api/user'
import { getToken } from '@/utils/auth'

const userStore = useUserStore()
const formRef = ref(null)
const loading = ref(false)
const saving = ref(false)

const form = reactive({
  username: '',
  nickname: '',
  email: '',
  bio: '',
  avatar: ''
})

const rules = {
  nickname: [{ max: 32, message: '昵称最长 32 字', trigger: 'blur' }],
  email: [
    {
      validator: (_r, v, cb) => {
        if (!v) return cb()
        if (/^[\w.+-]+@[\w-]+(\.[\w-]+)+$/.test(v)) cb()
        else cb(new Error('请输入合法邮箱'))
      },
      trigger: 'blur'
    }
  ]
}

const uploadUrl = '/api/v1/upload/image'
const uploadHeaders = computed(() => ({ Authorization: 'Bearer ' + getToken() }))

function onUploadSuccess(res) {
  if (res?.code === 200) {
    form.avatar = res.data?.url
    ElMessage.success('上传成功')
  } else {
    ElMessage.error(res?.message || '上传失败')
  }
}
function onUploadError() {
  ElMessage.error('上传失败')
}

function fillForm() {
  const u = userStore.userInfo || {}
  Object.assign(form, {
    username: u.username || '',
    nickname: u.nickname || '',
    email: u.email || '',
    bio: u.bio || '',
    avatar: u.avatar || ''
  })
}

async function onSubmit() {
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  saving.value = true
  try {
    await updateProfile({
      nickname: form.nickname,
      email: form.email,
      bio: form.bio,
      avatar: form.avatar
    })
    await userStore.refreshProfile()
    ElMessage.success('保存成功')
    fillForm()
  } catch (e) {
    /* ignore */
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  loading.value = true
  await userStore.refreshProfile()
  fillForm()
  loading.value = false
})
</script>

<style lang="scss" scoped>
.profile-card {
  .title {
    margin: 0 0 4px;
    font-size: 18px;
    color: #0f172a;
  }
  .subtitle {
    margin: 0;
    color: #64748b;
    font-size: 13px;
  }
  :deep(.avatar-uploader .el-upload) {
    border: 1px dashed #cbd5e1;
    border-radius: 50%;
    padding: 4px;
    cursor: pointer;
    &:hover {
      border-color: #409eff;
    }
  }
  .avatar-tip {
    font-size: 12px;
    color: #94a3b8;
    margin-top: 4px;
  }
}
</style>
