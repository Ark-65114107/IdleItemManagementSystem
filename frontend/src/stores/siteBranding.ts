import { reactive } from 'vue'
import { fetchSiteBranding } from '@/api/settings'
import { resolveAvatarUrl } from '@/utils/avatar'

export const DEFAULT_SITE_PAGE_TITLE = '闲置物品分享平台'
export const DEFAULT_SITE_BRAND_TITLE = '闲置物品分享平台'

export const siteBranding = reactive({
  pageTitle: DEFAULT_SITE_PAGE_TITLE,
  brandTitle: DEFAULT_SITE_BRAND_TITLE,
  brandLogoUri: null as string | null,
  loaded: false,
})

export function brandLogoUrl() {
  return resolveAvatarUrl(siteBranding.brandLogoUri)
}

export function applySiteBranding() {
  document.title = siteBranding.pageTitle || DEFAULT_SITE_PAGE_TITLE
  const href = brandLogoUrl()
  let link = document.querySelector<HTMLLinkElement>('link[rel="icon"]')
  if (href) {
    if (!link) {
      link = document.createElement('link')
      link.rel = 'icon'
      document.head.appendChild(link)
    }
    link.href = href
  } else if (link) {
    link.href = '/vite.svg'
  }
}

export function setSiteBranding(data: {
  pageTitle?: string
  brandTitle?: string
  brandLogoUri?: string | null
}) {
  if (data.pageTitle) {
    siteBranding.pageTitle = data.pageTitle
  }
  if (data.brandTitle) {
    siteBranding.brandTitle = data.brandTitle
  }
  if (data.brandLogoUri !== undefined) {
    siteBranding.brandLogoUri = data.brandLogoUri
  }
  applySiteBranding()
}

export async function loadSiteBranding() {
  try {
    const res = await fetchSiteBranding()
    if (res.code === 200 && res.data) {
      siteBranding.pageTitle = res.data.pageTitle || DEFAULT_SITE_PAGE_TITLE
      siteBranding.brandTitle = res.data.brandTitle || DEFAULT_SITE_BRAND_TITLE
      siteBranding.brandLogoUri = res.data.brandLogoUri ?? null
    }
  } catch {
    /* 使用默认值 */
  } finally {
    siteBranding.loaded = true
    applySiteBranding()
  }
}
