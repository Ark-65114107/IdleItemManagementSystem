<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { User } from '@element-plus/icons-vue'
import { resolveAvatarUrl } from '@/utils/avatar'
import { getDefaultAvatarUri } from '@/utils/defaultAvatarCache'

const props = withDefaults(
  defineProps<{
    uri?: string | null
    size?: number
  }>(),
  {
    size: 36,
  },
)

const fallbackUri = ref<string | null>(null)

onMounted(async () => {
  fallbackUri.value = await getDefaultAvatarUri()
})

watch(
  () => props.uri,
  async (uri) => {
    if (!uri && fallbackUri.value === null) {
      fallbackUri.value = await getDefaultAvatarUri()
    }
  },
)

const src = computed(() => resolveAvatarUrl(props.uri) ?? resolveAvatarUrl(fallbackUri.value))
</script>

<template>
  <el-avatar class="user-avatar" :size="size" :src="src">
    <el-icon><User /></el-icon>
  </el-avatar>
</template>

<style scoped>
.user-avatar {
  --el-avatar-bg-color: #fff;
  background-color: #fff;
}
</style>
