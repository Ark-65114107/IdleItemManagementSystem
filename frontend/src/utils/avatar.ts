export function resolveAvatarUrl(uri?: string | null): string | undefined {
  if (!uri) return undefined
  if (uri.startsWith('http://') || uri.startsWith('https://')) {
    return uri
  }
  return uri.startsWith('/') ? uri : `/${uri}`
}
