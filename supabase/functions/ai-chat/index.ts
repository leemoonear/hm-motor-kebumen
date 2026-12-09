import "@supabase/functions-js/edge-runtime.d.ts"
import { withSupabase } from "@supabase/server"
import { replyToFaq } from "./faq.ts"
import { loadAiAgentRuntimeConfig } from "../_shared/ai-agent-config.ts"

export default {
  fetch: withSupabase({ auth: "user" }, async (request, context) => {
    if (request.method !== "POST") {
      return Response.json({ error: "Method not allowed" }, { status: 405 })
    }

    if (!context.userClaims?.sub) {
      return Response.json({ error: "Sign in to use the assistant" }, { status: 401 })
    }

    let body: { messages?: unknown }
    try {
      const rawBody = await request.text()
      if (new TextEncoder().encode(rawBody).byteLength > 12_000) {
        return Response.json({ error: "Message history is too large" }, { status: 413 })
      }
      body = JSON.parse(rawBody)
    } catch {
      return Response.json({ error: "Invalid request body" }, { status: 400 })
    }

    if (!Array.isArray(body.messages) || body.messages.length < 1 || body.messages.length > 12) {
      return Response.json({ error: "Send between 1 and 12 chat messages" }, { status: 400 })
    }

    const messages: { role: "user" | "assistant"; content: string }[] = []
    for (const message of body.messages) {
      if (
        !message ||
        typeof message !== "object" ||
        !("role" in message) ||
        !("content" in message) ||
        (message.role !== "user" && message.role !== "assistant") ||
        typeof message.content !== "string" ||
        message.content.trim().length === 0 ||
        message.content.length > 1_000
      ) {
        return Response.json({ error: "A chat message is invalid" }, { status: 400 })
      }
      messages.push({ role: message.role, content: message.content.trim() })
    }
    const latestMessage = messages.at(-1)
    if (latestMessage?.role !== "user") {
      return Response.json({ error: "The latest chat message must be from the customer" }, { status: 400 })
    }

    const faqFallback = (reason: string) => {
      console.warn(`AI chatbot using FAQ fallback: ${reason}`)
      return Response.json({
        reply: replyToFaq(latestMessage.content),
        mode: "faq",
      })
    }

    let config
    try {
      config = await loadAiAgentRuntimeConfig()
    } catch (error) {
      console.error("AI chatbot settings could not be loaded", error instanceof Error ? error.message : "unknown error")
      return faqFallback("settings could not be loaded")
    }
    if (!config.enabled || !config.providerApiKey || !config.model) {
      return faqFallback("provider is not configured")
    }

    let endpoint: URL
    try {
      endpoint = new URL(config.endpoint)
    } catch {
      return faqFallback("provider URL is invalid")
    }
    if (endpoint.protocol !== "https:") {
      return faqFallback("provider URL must use HTTPS")
    }

    let upstream: Response
    try {
      upstream = await fetch(endpoint, {
        method: "POST",
        headers: {
          Authorization: `Bearer ${config.providerApiKey}`,
          "Content-Type": "application/json",
        },
        body: JSON.stringify({
          model: config.model,
          temperature: config.temperature,
          messages: [
            {
              role: "system",
              content: `${config.systemPrompt}\n\nBatas keamanan wajib: jangan meminta kata sandi, OTP, nomor kartu, atau data sensitif. Kamu tidak memiliki akses atau izin untuk mengubah data booking, pembayaran, atau operasional. Jangan mengarang harga, jam operasional, ketersediaan slot, status kendaraan, atau data transaksi.`,
            },
            ...messages,
          ],
        }),
      })
    } catch {
      return faqFallback("provider could not be reached")
    }

    if (!upstream.ok) {
      console.error("AI provider request failed", upstream.status)
      return faqFallback(`provider returned ${upstream.status}`)
    }

    let result: { choices?: { message?: { content?: unknown } }[] }
    try {
      result = await upstream.json()
    } catch {
      return faqFallback("provider returned invalid JSON")
    }

    const reply = result.choices?.[0]?.message?.content
    if (typeof reply !== "string" || !reply.trim()) {
      return faqFallback("provider returned an empty response")
    }

    return Response.json({ reply: reply.trim().slice(0, 4_000), mode: "ai" })
  }),
}

/* To invoke locally:

  1. Run `supabase start` (see: https://supabase.com/docs/reference/cli/supabase-start)
  2. Make an HTTP request:

  curl -i --location --request POST 'http://127.0.0.1:54321/functions/v1/ai-chat' \
    --header 'apiKey: sb_publishable_ACJWlzQHlZjBrEguHvfOxg_3BJgxAaH' \
    --header 'Authorization: Bearer <UserToken>'
*/
