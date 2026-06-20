<script setup lang="ts">
const visible = defineModel<boolean>({ required: true })

withDefaults(
  defineProps<{
    title?: string
    message: string
    confirmLoading?: boolean
  }>(),
  {
    title: '确认删除',
    confirmLoading: false,
  },
)

const emit = defineEmits<{
  confirm: []
}>()
</script>

<template>
  <el-dialog v-model="visible" :title="title" width="420px" destroy-on-close>
    <p class="delete-message">{{ message }}</p>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="danger" :loading="confirmLoading" @click="emit('confirm')">删除</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.delete-message {
  margin: 0;
  line-height: 1.6;
  color: var(--el-text-color-regular);
}
</style>
