export type AiAgentRuntimeConfig = {
  enabled: boolean;
  model: string;
  endpoint: string;
  systemPrompt: string;
  temperature: number;
  telegramEnabled: boolean;
  telegramAdminBindings: Record<string, string>;
  providerApiKey: string | null;
  telegramBotToken: string | null;
  telegramWebhookSecret: string | null;
};

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === "object" && value !== null && !Array.isArray(value);
}

function getServiceKey(): string {
  const secretKeys = Deno.env.get("SUPABASE_SECRET_KEYS");
  if (secretKeys) {
    let parsed: unknown;
    try {
      parsed = JSON.parse(secretKeys);
    } catch {
      throw new Error("Supabase secret key configuration is invalid");
    }
    if (!isRecord(parsed) || typeof parsed.default !== "string" || !parsed.default) {
      throw new Error("Supabase default secret key is not configured");
    }
    return parsed.default;
  }
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  if (!serviceRoleKey) throw new Error("Supabase service credentials are not configured");
  return serviceRoleKey;
}

export async function loadAiAgentRuntimeConfig(): Promise<AiAgentRuntimeConfig> {
  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  if (!supabaseUrl) throw new Error("Supabase URL is not configured");
  const serviceKey = getServiceKey();

  const response = await fetch(`${supabaseUrl.replace(/\/+$/, "")}/rest/v1/rpc/get_ai_agent_runtime_config`, {
    method: "POST",
    headers: {
      apikey: serviceKey,
      authorization: `Bearer ${serviceKey}`,
      "content-type": "application/json",
    },
    body: "{}",
    signal: AbortSignal.timeout(8_000),
  });
  if (!response.ok) {
    console.error("AI agent settings could not be loaded", response.status);
    throw new Error("AI agent settings could not be loaded");
  }

  let value: unknown;
  try {
    value = await response.json();
  } catch {
    throw new Error("AI agent settings response is invalid");
  }
  if (!isRecord(value)) throw new Error("AI agent settings response is invalid");

  const {
    enabled,
    model,
    endpoint,
    systemPrompt,
    temperature,
    telegramEnabled,
    telegramAdminBindings,
    providerApiKey,
    telegramBotToken,
    telegramWebhookSecret,
  } = value;
  if (
    typeof enabled !== "boolean" ||
    typeof model !== "string" ||
    typeof endpoint !== "string" ||
    typeof systemPrompt !== "string" ||
    typeof temperature !== "number" ||
    typeof telegramEnabled !== "boolean" ||
    !isRecord(telegramAdminBindings) ||
    (providerApiKey !== null && typeof providerApiKey !== "string") ||
    (telegramBotToken !== null && typeof telegramBotToken !== "string") ||
    (telegramWebhookSecret !== null && typeof telegramWebhookSecret !== "string")
  ) {
    throw new Error("AI agent settings contain invalid values");
  }

  const bindings: Record<string, string> = {};
  for (const [telegramId, userId] of Object.entries(telegramAdminBindings)) {
    if (typeof userId !== "string") throw new Error("AI agent Telegram bindings contain invalid values");
    bindings[telegramId] = userId;
  }

  return {
    enabled,
    model,
    endpoint,
    systemPrompt,
    temperature,
    telegramEnabled,
    telegramAdminBindings: bindings,
    providerApiKey,
    telegramBotToken,
    telegramWebhookSecret,
  };
}
