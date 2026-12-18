export function renderDocument(
  kind: 'invoice' | 'finance',
  data: Record<string, unknown>,
): { pageCss: string; css: string; body: string }
