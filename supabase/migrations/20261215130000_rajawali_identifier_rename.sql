-- NEW RAJAWALI MOTOR identifier rename: vault secrets hm_* -> rajawali_*
-- and the AI-agent SECURITY DEFINER functions recreated with the new names
-- (bodies otherwise identical to 20261215120000_master_fix, guards included).
-- The JSON keys exchanged with Edge Functions (providerApiKey etc.) are
-- unchanged, so no function-code change is required for this rename.

do $$
declare
  r record;
  v_secret text;
  v_new_name text;
begin
  for r in
    select id, name from vault.secrets
    where name in ('hm_ai_provider_api_key', 'hm_telegram_bot_token', 'hm_telegram_webhook_secret')
  loop
    v_new_name := replace(r.name, 'hm_', 'rajawali_');
    select decrypted_secret into v_secret
    from vault.decrypted_secrets
    where name = r.name;
    if v_secret is not null then
      perform vault.update_secret(r.id, v_secret, v_new_name, 'NEW RAJAWALI MOTOR AI agent configuration');
    end if;
  end loop;
end;
$$;

create or replace function public.get_ai_agent_settings_for_admin()
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  settings private.ai_agent_settings%rowtype;
begin
  if coalesce((select auth.jwt() ->> 'role'), '') <> 'service_role'
     and not exists (
       select 1 from public.staff_roles r
       where r.user_id = (select auth.uid())
         and r.role = 'super_admin'
     ) then
    raise exception 'AI agent settings access denied' using errcode = '42501';
  end if;
  insert into private.ai_agent_settings (id)
  values (1)
  on conflict (id) do nothing;

  select * into settings
  from private.ai_agent_settings
  where id = 1;

  return jsonb_build_object(
    'settings', jsonb_build_object(
      'enabled', settings.enabled,
      'model', settings.model,
      'endpoint', settings.endpoint,
      'systemPrompt', settings.system_prompt,
      'temperature', settings.temperature,
      'telegramEnabled', settings.telegram_enabled,
      'telegramAdminBindings', settings.telegram_admin_bindings
    ),
    'secretsConfigured', jsonb_build_object(
      'providerApiKey', exists (select 1 from vault.secrets where name = 'rajawali_ai_provider_api_key'),
      'telegramBotToken', exists (select 1 from vault.secrets where name = 'rajawali_telegram_bot_token'),
      'telegramWebhookSecret', exists (select 1 from vault.secrets where name = 'rajawali_telegram_webhook_secret')
    )
  );
end;
$$;

create or replace function public.get_ai_agent_runtime_config()
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  settings private.ai_agent_settings%rowtype;
begin
  if coalesce((select auth.jwt() ->> 'role'), '') <> 'service_role'
     and not exists (
       select 1 from public.staff_roles r
       where r.user_id = (select auth.uid())
         and r.role = 'super_admin'
     ) then
    raise exception 'AI agent settings access denied' using errcode = '42501';
  end if;
  insert into private.ai_agent_settings (id)
  values (1)
  on conflict (id) do nothing;

  select * into settings
  from private.ai_agent_settings
  where id = 1;

  return jsonb_build_object(
    'enabled', settings.enabled,
    'model', settings.model,
    'endpoint', settings.endpoint,
    'systemPrompt', settings.system_prompt,
    'temperature', settings.temperature,
    'telegramEnabled', settings.telegram_enabled,
    'telegramAdminBindings', settings.telegram_admin_bindings,
    'providerApiKey', (select decrypted_secret from vault.decrypted_secrets where name = 'rajawali_ai_provider_api_key' limit 1),
    'telegramBotToken', (select decrypted_secret from vault.decrypted_secrets where name = 'rajawali_telegram_bot_token' limit 1),
    'telegramWebhookSecret', (select decrypted_secret from vault.decrypted_secrets where name = 'rajawali_telegram_webhook_secret' limit 1)
  );
end;
$$;

create or replace function public.save_ai_agent_settings(
  p_settings jsonb,
  p_secrets jsonb,
  p_clear_secrets text[],
  p_updated_by uuid
)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  secret_name text;
  secret_value text;
  secret_id uuid;
begin
  if coalesce((select auth.jwt() ->> 'role'), '') <> 'service_role'
     and not exists (
       select 1 from public.staff_roles r
       where r.user_id = (select auth.uid())
         and r.role = 'super_admin'
     ) then
    raise exception 'AI agent settings access denied' using errcode = '42501';
  end if;
  if jsonb_typeof(p_settings) is distinct from 'object' then
    raise exception using errcode = '22023', message = 'Settings must be a JSON object';
  end if;
  if jsonb_typeof(p_secrets) is distinct from 'object' then
    raise exception using errcode = '22023', message = 'Secrets must be a JSON object';
  end if;
  if exists (
    select 1
    from jsonb_each(p_secrets) as entry(key, value)
    where jsonb_typeof(entry.value) is distinct from 'string'
  ) then
    raise exception using errcode = '22023', message = 'Secret values must be strings';
  end if;
  if exists (
    select 1
    from jsonb_each(p_secrets) as entry(key, value)
    where entry.key not in ('providerApiKey', 'telegramBotToken', 'telegramWebhookSecret')
  ) then
    raise exception using errcode = '22023', message = 'Unsupported secret name';
  end if;
  if exists (
    select 1
    from jsonb_each(p_secrets) as entry(key, value)
    where length(entry.value #>> '{}') not between 1 and 8192
  ) then
    raise exception using errcode = '22023', message = 'Secret length is invalid';
  end if;
  if coalesce(array_length(p_clear_secrets, 1), 0) > 0 and exists (
    select 1
    from unnest(p_clear_secrets) as item(name)
    where item.name not in ('providerApiKey', 'telegramBotToken', 'telegramWebhookSecret')
  ) then
    raise exception using errcode = '22023', message = 'Unsupported secret name';
  end if;
  if exists (
    select 1
    from unnest(coalesce(p_clear_secrets, '{}'::text[])) as item(name)
    join jsonb_object_keys(p_secrets) as secret(name) on secret.name = item.name
  ) then
    raise exception using errcode = '22023', message = 'A secret cannot be replaced and cleared at the same time';
  end if;
  if jsonb_typeof(p_settings -> 'telegramAdminBindings') is distinct from 'object' then
    raise exception using errcode = '22023', message = 'Telegram bindings must be a JSON object';
  end if;
  if exists (
    select 1
    from jsonb_each_text(p_settings -> 'telegramAdminBindings') as binding(telegram_id, user_id)
    where binding.telegram_id !~ '^[0-9]{1,24}$'
      or binding.user_id !~* '^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$'
  ) then
    raise exception using errcode = '22023', message = 'Telegram bindings contain an invalid ID';
  end if;

  insert into private.ai_agent_settings (
    id,
    enabled,
    model,
    endpoint,
    system_prompt,
    temperature,
    telegram_enabled,
    telegram_admin_bindings,
    updated_at,
    updated_by
  )
  values (
    1,
    (p_settings ->> 'enabled')::boolean,
    p_settings ->> 'model',
    p_settings ->> 'endpoint',
    p_settings ->> 'systemPrompt',
    (p_settings ->> 'temperature')::numeric,
    (p_settings ->> 'telegramEnabled')::boolean,
    p_settings -> 'telegramAdminBindings',
    now(),
    p_updated_by
  )
  on conflict (id) do update set
    enabled = excluded.enabled,
    model = excluded.model,
    endpoint = excluded.endpoint,
    system_prompt = excluded.system_prompt,
    temperature = excluded.temperature,
    telegram_enabled = excluded.telegram_enabled,
    telegram_admin_bindings = excluded.telegram_admin_bindings,
    updated_at = excluded.updated_at,
    updated_by = excluded.updated_by;

  for secret_name, secret_value in
    select key, value
    from jsonb_each_text(p_secrets)
  loop
    secret_name := case secret_name
      when 'providerApiKey' then 'rajawali_ai_provider_api_key'
      when 'telegramBotToken' then 'rajawali_telegram_bot_token'
      when 'telegramWebhookSecret' then 'rajawali_telegram_webhook_secret'
    end;

    select id into secret_id
    from vault.secrets
    where name = secret_name;

    if secret_id is null then
      perform vault.create_secret(secret_value, secret_name, 'NEW RAJAWALI MOTOR AI agent configuration');
    else
      perform vault.update_secret(secret_id, secret_value, secret_name, 'NEW RAJAWALI MOTOR AI agent configuration');
    end if;
  end loop;

  for secret_name in
    select unnest(coalesce(p_clear_secrets, '{}'::text[]))
  loop
    secret_name := case secret_name
      when 'providerApiKey' then 'rajawali_ai_provider_api_key'
      when 'telegramBotToken' then 'rajawali_telegram_bot_token'
      when 'telegramWebhookSecret' then 'rajawali_telegram_webhook_secret'
    end;
    delete from vault.secrets where name = secret_name;
  end loop;
end;
$$;

revoke all on function public.get_ai_agent_settings_for_admin() from public, anon, authenticated;
revoke all on function public.get_ai_agent_runtime_config() from public, anon, authenticated;
revoke all on function public.save_ai_agent_settings(jsonb, jsonb, text[], uuid) from public, anon, authenticated;
grant execute on function public.get_ai_agent_settings_for_admin() to service_role;
grant execute on function public.get_ai_agent_runtime_config() to service_role;
grant execute on function public.save_ai_agent_settings(jsonb, jsonb, text[], uuid) to service_role;

notify pgrst, 'reload schema';
