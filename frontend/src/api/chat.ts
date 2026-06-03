import request from './request'
import type { ApiResult } from './health'
import type { PageResult } from './listing'

export interface ConversationVO {
  id: number
  listingId: number
  listingTitle?: string
  listingCoverUri?: string
  listingDescriptionExcerpt?: string
  listingTradeStatus?: string
  convStatus: string
  ownerAccountId: number
  peerAccountId: number
  counterpartDisplayName?: string
  counterpartAvatarUri?: string
  myUnreadCount?: number
  lastMessagePreview?: string
  lastMessageAt?: string
  createdAt?: string
}

export interface ChatMessageVO {
  id: number
  senderAccountId: number
  contentType: string
  contentBody: string
  isRead?: boolean
  sentAt?: string
  mine?: boolean
}

export interface ChatMessagesPageVO {
  messages: ChatMessageVO[]
  hasMore: boolean
  conversation?: ConversationVO
}

export interface ChatUnreadSummaryVO {
  totalUnread: number
}

export function createOrGetConversation(listingId: number) {
  return request.post<unknown, ApiResult<ConversationVO>>('/chat/conversations', { listingId })
}

export function fetchConversations(params?: {
  listingId?: number
  peerAccountId?: number
  page?: number
  size?: number
}) {
  return request.get<unknown, ApiResult<PageResult<ConversationVO>>>('/chat/conversations', { params })
}

export function fetchMessages(conversationId: number, params?: { before?: string; limit?: number }) {
  return request.get<unknown, ApiResult<ChatMessagesPageVO>>(`/chat/conversations/${conversationId}/messages`, {
    params,
  })
}

export function sendMessage(conversationId: number, contentBody: string) {
  return request.post<unknown, ApiResult<ChatMessageVO>>(`/chat/conversations/${conversationId}/messages`, {
    contentBody,
  })
}

export function markConversationRead(conversationId: number) {
  return request.put<unknown, ApiResult<{ clearedCount: number }>>(`/chat/conversations/${conversationId}/read`)
}

export function fetchUnreadSummary() {
  return request.get<unknown, ApiResult<ChatUnreadSummaryVO>>('/chat/unread-summary')
}

export function convStatusLabel(status: string) {
  if (status === 'ACTIVE') return '可聊天'
  if (status === 'READ_ONLY') return '只读'
  return status
}
