<template>
  <div class="page">
    <div class="page-card">
      <div class="page-toolbar">
        <div class="left">
          <el-input
            v-model="query.keyword"
            placeholder="搜索用户名/昵称/邮箱"
            style="width: 240px"
            clearable
            :prefix-icon="Search"
            @keyup.enter="loadData(1)"
          />
          <el-select
            v-model="query.role"
            placeholder="角色"
            clearable
            style="width: 140px"
            @change="loadData(1)"
          >
            <el-option label="管理员" :value="'ADMIN'" />
            <el-option label="普通用户" :value="'USER'" />
          </el-select>
          <el-select
            v-model="query.status"
            placeholder="状态"
            clearable
            style="width: 140px"
            @change="loadData(1)"
          >
            <el-option label="启用" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
          <el-button :icon="Search" type="primary" @click="loadData(1)">搜索</el-button>
          <el-button :icon="RefreshLeft" @click="resetQuery">重置</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="list" border stripe>
        <el-table-column type="index" label="#" width="60" />
        <el-table-column prop="username" label="用户名" min-width="120" />
        <el-table-column prop="nickname" label="昵称" min-width="120" />
        <el-table-column prop="email" label="邮箱" min-width="180" />
        <el-table-column prop="role" label="角色" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="roleOf(row.role).type" size="small">
              {{ roleOf(row.role).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="statusOf(row.status).type" size="small">
              {{ statusOf(row.status).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="注册时间" width="170">
          <template #default="{ row }">
            {{ formatDate(row.createTime) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button
              link
              :type="row.status === 1 ? 'warning' : 'success'"
              @click="onToggleStatus(row)"
            >
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
            <el-button link type="primary" @click="onResetPwd(row)">重置密码</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无用户" />
        </template>
      </el-table>

      <div class="page-pagination">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          background
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="loadData(1)"
          @current-change="loadData()"
        />
      </div>
    </div>

    <el-dialog v-model="pwdDialog" title="重置密码" width="420px">
      <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="100px">
        <el-form-item label="用户">
          <el-input :model-value="pwdTarget?.username" disabled />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="pwdForm.newPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirm">
          <el-input v-model="pwdForm.confirm" type="password" show-password />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdDialog = false">取消</el-button>
        <el-button type="primary" :loading="pwdSaving" @click="onSubmitPwd">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, RefreshLeft } from '@element-plus/icons-vue'
import { listUsers, updateUserStatus, resetUserPassword } from '@/api/user'
import { formatDate, roleText, userStatusText } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)

const query = reactive({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  role: undefined,
  status: undefined
})

const roleOf = (r) => roleText(r)
const statusOf = (s) => userStatusText(s)

async function loadData(page) {
  if (typeof page === 'number') query.pageNum = page
  loading.value = true
  try {
    const params = { ...query }
    Object.keys(params).forEach((k) => {
      if (params[k] === '' || params[k] === undefined || params[k] === null) delete params[k]
    })
    const res = await listUsers(params)
    list.value = res?.list || []
    total.value = res?.total || 0
  } catch (e) {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function resetQuery() {
  Object.assign(query, { pageNum: 1, pageSize: 10, keyword: '', role: undefined, status: undefined })
  loadData(1)
}

async function onToggleStatus(row) {
  const next = row.status === 1 ? 0 : 1
  try {
    await ElMessageBox.confirm(
      `确定${next === 1 ? '启用' : '禁用'}用户「${row.username}」？`,
      '提示',
      { type: 'warning' }
    )
  } catch (e) {
    return
  }
  try {
    await updateUserStatus(row.id, next)
    ElMessage.success('操作成功')
    loadData()
  } catch (e) { /* ignore */ }
}

const pwdDialog = ref(false)
const pwdFormRef = ref(null)
const pwdSaving = ref(false)
const pwdTarget = ref(null)
const pwdForm = reactive({ newPassword: '', confirm: '' })
const pwdRules = {
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '密码至少 6 位', trigger: 'blur' }
  ],
  confirm: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    {
      validator: (_r, v, cb) => {
        if (v !== pwdForm.newPassword) cb(new Error('两次输入不一致'))
        else cb()
      },
      trigger: 'blur'
    }
  ]
}

function onResetPwd(row) {
  pwdTarget.value = row
  pwdForm.newPassword = ''
  pwdForm.confirm = ''
  pwdDialog.value = true
}

async function onSubmitPwd() {
  try {
    await pwdFormRef.value.validate()
  } catch (e) {
    return
  }
  pwdSaving.value = true
  try {
    await resetUserPassword(pwdTarget.value.id, pwdForm.newPassword)
    ElMessage.success('密码已重置')
    pwdDialog.value = false
  } catch (e) { /* ignore */ } finally {
    pwdSaving.value = false
  }
}

onMounted(() => loadData(1))
</script>
