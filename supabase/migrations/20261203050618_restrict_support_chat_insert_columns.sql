revoke insert on table public.support_conversations from authenticated;
revoke insert on table public.support_messages from authenticated;

grant insert (customer_id)
  on table public.support_conversations
  to authenticated;

grant insert (conversation_id, sender_id, body)
  on table public.support_messages
  to authenticated;