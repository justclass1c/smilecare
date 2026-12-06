// Supabase Edge Function: verify a nurse's staff-edit key on the server.
// The secret is never shipped in the APK. Supported secret names:
// STAFF_EDIT_KEY, STAFF_KEY, ENCRYPTION_KEY, STAFF_KEY_HASH.
// A secret may be a raw token OR a 64-char SHA-256 hex digest of the typed key.

const corsHeaders = {
  'Access-Control-Allow-Origin': '*',
  'Access-Control-Allow-Headers': 'authorization, x-client-info, apikey, content-type',
  'Access-Control-Allow-Methods': 'POST, OPTIONS',
}

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { ...corsHeaders, 'Content-Type': 'application/json' },
  })
}

async function sha256Hex(value: string): Promise<string> {
  const bytes = new TextEncoder().encode(value)
  const digest = await crypto.subtle.digest('SHA-256', bytes)
  return Array.from(new Uint8Array(digest))
    .map((b) => b.toString(16).padStart(2, '0'))
    .join('')
}

Deno.serve(async (req: Request) => {
  if (req.method === 'OPTIONS') {
    return new Response('ok', { headers: corsHeaders })
  }
  if (req.method !== 'POST') {
    return json({ valid: false, error: 'Method not allowed' }, 405)
  }

  let key = ''
  try {
    const body = await req.json()
    key = typeof body?.key === 'string' ? body.key.trim() : ''
  } catch {
    return json({ valid: false, error: 'Invalid body' }, 400)
  }
  if (!key) {
    return json({ valid: false, error: 'Missing key' }, 400)
  }

  const secrets = [
    Deno.env.get('STAFF_EDIT_KEY'),
    Deno.env.get('STAFF_KEY'),
    Deno.env.get('ENCRYPTION_KEY'),
    Deno.env.get('STAFF_KEY_HASH'),
  ]
    .map((s) => s?.trim() ?? '')
    .filter((s) => s.length > 0)

  if (secrets.length === 0) {
    console.error('No staff key secret configured')
    return json({ valid: false, error: 'Server secret not configured' }, 500)
  }

  const keyHash = await sha256Hex(key)
  const valid = secrets.some((secret) => {
    if (secret === key) return true
    if (/^[0-9a-fA-F]{64}$/.test(secret)) return secret.toLowerCase() === keyHash
    return false
  })

  return json({ valid })
})
