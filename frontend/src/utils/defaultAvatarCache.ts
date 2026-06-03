import { fetchDefaultAvatar } from '@/api/settings'

let cached: string | null | undefined

export async function getDefaultAvatarUri(): Promise<string | null> {
  if (cached !== undefined) {
    return cached
  }
  try {
    const res = await fetchDefaultAvatar()
    cached = res.code === 200 ? (res.data?.uri ?? null) : null
  } catch {
    cached = null
  }
  return cached
}

export function setDefaultAvatarUri(uri: string | null) {
  cached = uri
}

export function invalidateDefaultAvatarCache() {
  cached = undefined
}
