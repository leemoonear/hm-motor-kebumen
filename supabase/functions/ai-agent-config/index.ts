import "@supabase/functions-js/edge-runtime.d.ts"
import { withSupabase } from "@supabase/server"
import { createClient } from "npm:@supabase/supabase-js@2.49.1"

const secretNames = ["providerApiKey", "telegramBotToken", "telegramWebhookSecret"] as const
type SecretName = typeof secretNames[number]
type AgentSettings = {
  enabled: boolean
  model: string
  endpoint: string
  systemPrompt: string
  temperature: number
  telegramEnabled: boolean
  telegramAdminBindings: Record<string, string>
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value)
}

function getServiceClient() {
  const url = Deno.env.get("SUPABASE_URL")
  const secretKeys = Deno.env.get("SUPABASE_SECRET_KEYS")
  let key = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")
  if (secretKeys) {
    let parsed: unknown
    try {
      parsed = JSON.parse(secretKeys)
    } catch {
      throw new Error("Supabase secret key configuration is invalid")
    }
    if (!isRecord(parsed) || typeof parsed.default !== "string" || !parsed.default) {
      throw new Error("Supabase default secret key is not configured")
    }
    key = parsed.default
  }
  if (!url || !key) throw new Error("Supabase service credentials are not configured")
  return createClient(url, key, {
    auth: { autoRefreshToken: false, persistSession: false },
  })
}

function validateSettings(value: unknown): AgentSettings | null {
  if (!isRecord(value)) return null
  const {
    enabled,
    model,
    endpoint,
    systemPrompt,
    temperature,
    telegramEnabled,
    telegramAdminBindings,
  } = value
  if (
    typeof enabled !== "boolean" ||
    typeof model !== "string" ||
    !/^[A-Za-z0-9._:/-]{1,120}$/.test(model) ||
    typeof endpoint !== "string" ||
    typeof systemPrompt !== "string" ||
    systemPrompt.trim().length < 1 ||
    systemPrompt.length > 8_000 ||
    typeof temperature !== "number" ||
    !Number.isFinite(temperature) ||
    temperature < 0 ||
    temperature > 1 ||
    typeof telegramEnabled !== "boolean" ||
    !isRecord(telegramAdminBindings)
  ) return null

  let parsedEndpoint: URL
  try {
    parsedEndpoint = new URL(endpoint)
  } catch {
    return null
  }
  if (parsedEndpoint.protocol !== "https:") return null

  const bindings: Record<string, string> = {}
  for (const [telegramId, userId] of Object.entries(telegramAdminBindings)) {
    if (
      !/^[0-9]{1,24}$/.test(telegramId) ||
      typeof userId !== "string" ||
      !/^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(userId)
    ) return null
    bindings[telegramId] = userId
  }

  return { enabled, model, endpoint: parsedEndpoint.toString(), systemPrompt, temperature, telegramEnabled, telegramAdminBindings: bindings }
}

function validateSecrets(value: unknown): Partial<Record<SecretName, string>> | null {
  if (!isRecord(value)) return null
  const secrets: Partial<Record<SecretName, string>> = {}
  for (const [name, secret] of Object.entries(value)) {
    if (!secretNames.includes(name as SecretName) || typeof secret !== "string" || secret.length > 8_192) return null
    if (secret.length > 0) secrets[name as SecretName] = secret
  }
  const webhookSecret = secrets.telegramWebhookSecret
  if (webhookSecret && !/^[A-Za-z0-9_-]{1,256}$/.test(webhookSecret)) return null
  return secrets
}

async function getSettings(client: ReturnType<typeof getServiceClient>) {
  const { data, error } = await client.rpc("get_ai_agent_settings_for_admin")
  if (error) {
    console.error("AI agent settings read failed", error.message)
    throw new Error("Pengaturan AI agent gagal dimuat.")
  }
  return data
}

export default {
  fetch: withSupabase({ auth: "user" }, async (request, context) => {
    if (request.method !== "POST") return Response.json({ error: "Method not allowed" }, { status: 405 })
    const userId = context.userClaims?.sub
    if (!userId) return Response.json({ error: "Authentication required" }, { status: 401 })

    let body: unknown
    try {
      const rawBody = await request.text()
      if (new TextEncoder().encode(rawBody).byteLength > 16_000) {
        return Response.json({ error: "Request body is too large" }, { status: 413 })
      }
      body = JSON.parse(rawBody)
    } catch {
      return Response.json({ error: "Invalid request body" }, { status: 400 })
    }
    if (!isRecord(body) || typeof body.action !== "string") {
      return Response.json({ error: "Invalid request" }, { status: 400 })
    }

    let client: ReturnType<typeof getServiceClient>
    try {
      client = getServiceClient()
    } catch (error) {
      console.error("AI agent settings service is unavailable", error instanceof Error ? error.message : "unknown error")
      return Response.json({ error: "Konfigurasi server AI belum tersedia." }, { status: 503 })
    }

    const { data: staff, error: roleError } = await client
      .from("staff_roles")
      .select("role")
      .eq("user_id", userId)
      .maybeSingle()
    if (roleError) {
      console.error("AI agent admin role lookup failed", roleError.message)
      return Response.json({ error: "Akses admin tidak dapat diverifikasi." }, { status: 500 })
    }
    if (staff?.role !== "super_admin") {
      return Response.json({ error: "Pengaturan AI agent hanya tersedia untuk super admin." }, { status: 403 })
    }

    if (body.action === "get") {
      try {
        return Response.json(await getSettings(client), { headers: { "cache-control": "no-store" } })
      } catch {
        return Response.json({ error: "Pengaturan AI agent gagal dimuat." }, { status: 500 })
      }
    }

    if (body.action === "save") {
      const settings = validateSettings(body.settings)
      const secrets = validateSecrets(body.secrets ?? {})
      const clearSecrets = body.clearSecrets ?? []
      if (
        !settings ||
        !secrets ||
        !Array.isArray(clearSecrets) ||
        clearSecrets.some((name) => typeof name !== "string" || !secretNames.includes(name as SecretName))
      ) {
        return Response.json({ error: "Periksa kembali konfigurasi dan rahasia AI agent." }, { status: 400 })
      }
      const { error } = await client.rpc("save_ai_agent_settings", {
        p_settings: settings,
        p_secrets: secrets,
        p_clear_secrets: [...new Set(clearSecrets as SecretName[])],
        p_updated_by: userId,
      })
      if (error) {
        console.error("AI agent settings save failed", error.message)
        return Response.json({ error: "Pengaturan AI agent gagal disimpan." }, { status: 500 })
      }
      try {
        return Response.json(await getSettings(client), { headers: { "cache-control": "no-store" } })
      } catch {
        return Response.json({ error: "Pengaturan tersimpan, tetapi status konfigurasi gagal dimuat." }, { status: 500 })
      }
    }

    if (body.action === "test-provider") {
      try {
        const { data: runtime, error } = await client.rpc("get_ai_agent_runtime_config")
        if (error || !isRecord(runtime)) {
          console.error("AI provider test configuration could not be loaded", error?.message ?? "invalid response")
          return Response.json({ error: "Konfigurasi AI belum tersedia." }, { status: 500 })
        }
        if (
          runtime.enabled !== true ||
          typeof runtime.providerApiKey !== "string" ||
          typeof runtime.model !== "string" ||
          typeof runtime.endpoint !== "string"
        ) {
          return Response.json({ error: "Aktifkan AI dan simpan API key provider terlebih dahulu." }, { status: 400 })
        }
        let endpoint: URL
        try {
          endpoint = new URL(runtime.endpoint)
        } catch {
          return Response.json({ error: "Endpoint AI tidak valid." }, { status: 400 })
        }
        if (endpoint.protocol !== "https:") {
          return Response.json({ error: "Endpoint AI harus menggunakan HTTPS." }, { status: 400 })
        }
        const providerResponse = await fetch(endpoint, {
          method: "POST",
          headers: {
            authorization: `Bearer ${runtime.providerApiKey}`,
            "content-type": "application/json",
          },
          body: JSON.stringify({
            model: runtime.model,
            temperature: 0,
            max_tokens: 16,
            messages: [
              { role: "system", content: "Jawab hanya dengan kata OK." },
              { role: "user", content: "Uji koneksi." },
            ],
          }),
          signal: AbortSignal.timeout(12_000),
        })
        if (!providerResponse.ok) {
          console.error("AI provider connectivity test failed", providerResponse.status)
          return Response.json({ error: `Provider menolak permintaan (HTTP ${providerResponse.status}).` }, { status: 502 })
        }
        const result: unknown = await providerResponse.json()
        if (
          !isRecord(result) ||
          !Array.isArray(result.choices) ||
          !isRecord(result.choices[0]) ||
          !isRecord(result.choices[0].message) ||
          typeof result.choices[0].message.content !== "string"
        ) {
          return Response.json({ error: "Provider mengembalikan respons yang tidak valid." }, { status: 502 })
        }
        return Response.json({ ok: true, model: runtime.model }, { headers: { "cache-control": "no-store" } })
      } catch (error) {
        console.error("AI provider connectivity test failed", error instanceof Error ? error.message : "unknown error")
        return Response.json({ error: "Provider AI tidak dapat dihubungi." }, { status: 502 })
      }
    }

    if (body.action === "set-webhook") {
      try {
        const { data: runtime, error } = await client.rpc("get_ai_agent_runtime_config")
        if (error || !isRecord(runtime)) {
          console.error("AI agent webhook configuration could not be loaded", error?.message ?? "invalid response")
          return Response.json({ error: "Konfigurasi Telegram belum tersedia." }, { status: 500 })
        }
        if (
          runtime.telegramEnabled !== true ||
          typeof runtime.telegramBotToken !== "string" ||
          typeof runtime.telegramWebhookSecret !== "string"
        ) {
          return Response.json({ error: "Aktifkan Telegram dan simpan token bot serta secret webhook terlebih dahulu." }, { status: 400 })
        }
        const supabaseUrl = Deno.env.get("SUPABASE_URL")
        if (!supabaseUrl) return Response.json({ error: "URL Supabase tidak tersedia." }, { status: 503 })
        const webhookUrl = `${supabaseUrl.replace(/\/+$/, "")}/functions/v1/telegram-ops`
        const telegramResponse = await fetch(`https://api.telegram.org/bot${runtime.telegramBotToken}/setWebhook`, {
          method: "POST",
          headers: { "content-type": "application/json" },
          body: JSON.stringify({
            url: webhookUrl,
            secret_token: runtime.telegramWebhookSecret,
            allowed_updates: ["message", "callback_query"],
          }),
          signal: AbortSignal.timeout(12_000),
        })
        let telegramResult: unknown
        try {
          telegramResult = await telegramResponse.json()
        } catch {
          return Response.json({ error: "Telegram mengembalikan respons yang tidak valid." }, { status: 502 })
        }
        if (!telegramResponse.ok || !isRecord(telegramResult) || telegramResult.ok !== true) {
          console.error("Telegram webhook configuration failed", telegramResponse.status)
          return Response.json({ error: "Telegram menolak konfigurasi webhook. Periksa token bot dan coba lagi." }, { status: 502 })
        }
        return Response.json({ ok: true, webhookUrl }, { headers: { "cache-control": "no-store" } })
      } catch (error) {
        console.error("Telegram webhook configuration failed", error instanceof Error ? error.message : "unknown error")
        return Response.json({ error: "Webhook Telegram gagal dikonfigurasi." }, { status: 502 })
      }
    }

    return Response.json({ error: "Unknown action" }, { status: 400 })
  }),
}
