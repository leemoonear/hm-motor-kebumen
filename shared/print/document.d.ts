export function renderDocument(
  kind: 'invoice' | 'finance' | 'receipt',
  data: Record<string, unknown>,
): { pageCss: string; css: string; body: string }
