<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import PageHeader from '@/components/PageHeader.vue'
import DeleteConfirmDialog from '@/components/DeleteConfirmDialog.vue'
import { createUser, deleteUser, listUsers, resetPassword, updateUser } from '@/api/users'
import type { AdminUser } from '@/types'
import { formatDateTime } from '@/utils/format'
import { tableHeaderStyle } from '@/utils/table'

const loading = ref(false)
const users = ref<AdminUser[]>([])
const createVisible = ref(false)
const resetVisible = ref(false)
const createFormRef = ref<FormInstance>()
const resetFormRef = ref<FormInstance>()
const resettingUser = ref<AdminUser | null>(null)
const deleteDialogVisible = ref(false)
const deleteTarget = ref<AdminUser | null>(null)
const deleteLoading = ref(false)

const createForm = reactive({
  username: '',
  password: '',
  enabled: true,
})

const resetForm = reactive({
  newPassword: '',
})

const createRules: FormRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 32, message: '长度 3-32 个字符', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 64, message: '长度 6-64 个字符', trigger: 'blur' },
  ],
}

const resetRules: FormRules = {
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, max: 64, message: '长度 6-64 个字符', trigger: 'blur' },
  ],
}

async function loadUsers() {
  loading.value = true
  try {
    users.value = await listUsers()
  } finally {
    loading.value = false
  }
}

async function handleCreate() {
  const valid = await createFormRef.value?.validate().catch(() => false)
  if (!valid) return
  await createUser(createForm.username, createForm.password, createForm.enabled)
  ElMessage.success('用户已创建')
  createVisible.value = false
  createForm.username = ''
  createForm.password = ''
  createForm.enabled = true
  await loadUsers()
}

async function handleToggle(user: AdminUser) {
  if (user.initialAdmin && user.enabled) {
    ElMessage.warning('初始管理员账号不可禁用')
    return
  }
  try {
    await updateUser(user.id, !user.enabled)
    ElMessage.success(user.enabled ? '已禁用' : '已启用')
    await loadUsers()
  } catch (err: unknown) {
    const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message
    ElMessage.error(msg || '操作失败')
  }
}

function openReset(user: AdminUser) {
  if (user.initialAdmin) {
    ElMessage.warning('初始管理员账号不可通过此方式重置密码，请使用修改密码功能')
    return
  }
  resettingUser.value = user
  resetForm.newPassword = ''
  resetVisible.value = true
}

async function handleReset() {
  const valid = await resetFormRef.value?.validate().catch(() => false)
  if (!valid || !resettingUser.value) return
  await resetPassword(resettingUser.value.id, resetForm.newPassword)
  ElMessage.success('密码已重置')
  resetVisible.value = false
}

function openDelete(user: AdminUser) {
  if (user.initialAdmin) {
    ElMessage.warning('初始管理员账号不可删除')
    return
  }
  deleteTarget.value = user
  deleteDialogVisible.value = true
}

async function confirmDelete() {
  if (!deleteTarget.value) return
  deleteLoading.value = true
  try {
    await deleteUser(deleteTarget.value.id)
    ElMessage.success('已删除')
    deleteDialogVisible.value = false
    await loadUsers()
  } catch (err: unknown) {
    const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message
    ElMessage.error(msg || '删除失败')
  } finally {
    deleteLoading.value = false
  }
}

onMounted(loadUsers)
</script>

<template>
  <div>
    <PageHeader>
      <template #extra>
        <el-button type="primary" @click="createVisible = true">
          <el-icon><Plus /></el-icon>
          新增用户
        </el-button>
      </template>
    </PageHeader>

    <el-card shadow="never">
      <el-table
        v-loading="loading"
        :data="users"
        :header-cell-style="tableHeaderStyle"
        row-key="id"
        style="width: 100%"
      >
        <el-table-column prop="username" label="用户名" min-width="140">
          <template #default="{ row }">
            {{ row.username }}
            <el-tag v-if="row.initialAdmin" type="warning" size="small" style="margin-left: 8px">
              初始管理员
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.enabled ? 'success' : 'info'" size="small">
              {{ row.enabled ? '启用' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="更新时间" min-width="170">
          <template #default="{ row }">{{ formatDateTime(row.updatedAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button
              link
              :type="row.enabled ? 'warning' : 'success'"
              size="small"
              :disabled="row.initialAdmin && row.enabled"
              @click="handleToggle(row)"
            >
              {{ row.enabled ? '禁用' : '启用' }}
            </el-button>
            <el-button link type="primary" size="small" :disabled="row.initialAdmin" @click="openReset(row)">重置密码</el-button>
            <el-button
              link
              type="danger"
              size="small"
              :disabled="row.initialAdmin"
              @click="openDelete(row)"
            >
              删除
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无用户">
            <el-button type="primary" @click="createVisible = true">新增用户</el-button>
          </el-empty>
        </template>
      </el-table>
    </el-card>

    <el-dialog v-model="createVisible" title="新增用户" width="440px" destroy-on-close>
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-width="80px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="createForm.username" clearable />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="createForm.password" type="password" show-password clearable />
        </el-form-item>
        <el-form-item label="启用">
          <el-switch v-model="createForm.enabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" @click="handleCreate">创建</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="resetVisible" title="重置密码" width="440px" destroy-on-close>
      <p style="margin: 0 0 16px; color: var(--el-text-color-regular)">
        为用户「{{ resettingUser?.username }}」设置新密码
      </p>
      <el-form ref="resetFormRef" :model="resetForm" :rules="resetRules" label-width="80px">
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="resetForm.newPassword" type="password" show-password clearable />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resetVisible = false">取消</el-button>
        <el-button type="primary" @click="handleReset">确认</el-button>
      </template>
    </el-dialog>

    <DeleteConfirmDialog
      v-model="deleteDialogVisible"
      :message="deleteTarget ? `确定删除用户「${deleteTarget.username}」？此操作不可恢复。` : ''"
      :confirm-loading="deleteLoading"
      @confirm="confirmDelete"
    />
  </div>
</template>
