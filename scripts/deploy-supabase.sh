#!/usr/bin/env bash
set -euo pipefail

PROJECT_REF="${SUPABASE_PROJECT_REF:-lwwpxfygdirvsehetjqk}"

if [[ -z "${SUPABASE_ACCESS_TOKEN:-}" ]]; then echo "SUPABASE_ACCESS_TOKEN is required."; exit 1; fi
if [[ -z "${SUPABASE_DB_PASSWORD:-}" ]]; then echo "SUPABASE_DB_PASSWORD is required."; exit 1; fi
if [[ -z "${MIDTRANS_SERVER_KEY:-}" ]]; then echo "MIDTRANS_SERVER_KEY is required."; exit 1; fi
if [[ -z "${MIDTRANS_IS_PRODUCTION:-}" ]]; then echo "MIDTRANS_IS_PRODUCTION is required."; exit 1; fi

export SUPABASE_ACCESS_TOKEN

supabase link --project-ref "$PROJECT_REF"
supabase db push --password "$SUPABASE_DB_PASSWORD" --yes
supabase secrets set \
  MIDTRANS_SERVER_KEY="$MIDTRANS_SERVER_KEY" \
  MIDTRANS_IS_PRODUCTION="$MIDTRANS_IS_PRODUCTION"
# Push secrets are owner-managed and are NOT set here (never commit them):
#   supabase secrets set FIREBASE_SERVICE_ACCOUNT_JSON=... PUSH_INTERNAL_SECRET=...
# See docs/FIREBASE-SETUP.md. Until they are set, push-send returns
# 503 push_not_configured (fail closed) by design.
supabase functions deploy payment-create --yes
supabase functions deploy payment-notification --yes
supabase functions deploy staff-management --yes
supabase functions deploy data-management --yes
supabase functions deploy account-deletion --yes
supabase functions deploy push-send --no-verify-jwt --yes

echo "Webhook URL: https://$PROJECT_REF.supabase.co/functions/v1/payment-notification"
echo "Account deletion: https://$PROJECT_REF.supabase.co/functions/v1/account-deletion (JWT required)"
echo "Push send (internal secret required, Firebase not configured until owner setup): https://$PROJECT_REF.supabase.co/functions/v1/push-send"
