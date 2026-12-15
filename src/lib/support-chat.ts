import { supabase } from './supabase'

export type SupportConversation = {
  id: string
  customer_id: string
  last_message_id: number | null
  last_message_sender_id: string | null
  last_message_at: string
}

export type SupportMessage = {
  id: number
  conversation_id: string
  sender_id: string
  body: string
  created_at: string
  deleted_at?: string | null
}

const conversationColumns = 'id, customer_id, last_message_id, last_message_sender_id, last_message_at'
const messageColumns = 'id, conversation_id, sender_id, body, created_at, deleted_at'

export async function openSupportConversation(customerId: string): Promise<SupportConversation> {
  const { data: existing, error: readError } = await supabase
    .from('support_conversations')
    .select(conversationColumns)
    .eq('customer_id', customerId)
    .maybeSingle()
  if (readError) throw readError
  if (existing) return existing as SupportConversation

  const { data, error } = await supabase
    .from('support_conversations')
    .insert({ customer_id: customerId })
    .select(conversationColumns)
    .single()
  if (error) {
    // A concurrent request may have created the conversation first; re-read it.
    const { data: retry } = await supabase
      .from('support_conversations')
      .select(conversationColumns)
      .eq('customer_id', customerId)
      .maybeSingle()
    if (retry) return retry as SupportConversation
    throw error
  }
  return data as SupportConversation
}

export async function fetchSupportMessages(conversationId: string): Promise<SupportMessage[]> {
  const { data, error } = await supabase
    .from('support_messages')
    .select(messageColumns)
    .eq('conversation_id', conversationId)
    .is('deleted_at', null)
    .order('created_at', { ascending: false })
    .order('id', { ascending: false })
    .limit(200)
  if (error) throw error
  return ((data ?? []) as SupportMessage[]).slice().reverse()
}

export async function sendSupportMessage(
  conversationId: string,
  senderId: string,
  body: string,
): Promise<SupportMessage> {
  const { data, error } = await supabase
    .from('support_messages')
    .insert({ conversation_id: conversationId, sender_id: senderId, body: body.trim() })
    .select(messageColumns)
    .single()
  if (error) throw error
  return data as SupportMessage
}

export async function deleteSupportMessage(id: number): Promise<void> {
  const { error } = await supabase.rpc('delete_support_message', { p_message_id: id })
  if (error) throw error
}

export async function restoreSupportMessage(id: number): Promise<void> {
  const { error } = await supabase.rpc('restore_support_message', { p_message_id: id })
  if (error) throw error
}

export async function fetchSupportConversations(): Promise<SupportConversation[]> {
  const { data, error } = await supabase
    .from('support_conversations')
    .select(conversationColumns)
    .order('last_message_at', { ascending: false })
    .limit(100)
  if (error) throw error
  return (data ?? []) as SupportConversation[]
}

export function formatSupportTime(value: string, locale: string): string {
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  return new Intl.DateTimeFormat(locale, {
    day: '2-digit',
    month: 'short',
    hour: '2-digit',
    minute: '2-digit',
  }).format(date)
}
