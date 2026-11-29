import crypto from 'node:crypto';
import net from 'node:net';
import { URL } from 'node:url';

// ============================================================================
// 1. PASSWORD HASHING (scrypt with per-password random 16-byte salt)
// ============================================================================

export function hashPassword(password: string): string {
  if (password.length < 8) {
    throw new Error('Password must be at least 8 characters.');
  }
  const salt = crypto.randomBytes(16).toString('hex');
  const derived = crypto.scryptSync(password, salt, 64, { N: 16384, r: 8, p: 1 }).toString('hex');
  return `scrypt$${salt}$${derived}`;
}

export function verifyPassword(password: string, storedHash: string): boolean {
  const parts = storedHash.split('$');
  if (parts.length !== 3 || parts[0] !== 'scrypt') return false;
  const [, salt, hexKey] = parts;
  if (!salt || !hexKey) return false;
  const derived = crypto.scryptSync(password, salt, 64, { N: 16384, r: 8, p: 1 });
  const expected = Buffer.from(hexKey, 'hex');
  if (derived.length !== expected.length) return false;
  return crypto.timingSafeEqual(derived, expected);
}

// ============================================================================
// 2. OPAQUE TOKENS & PKCE (SHA-256)
// ============================================================================

export function generateOpaqueToken(byteLength = 32): string {
  return crypto.randomBytes(byteLength).toString('base64url');
}

export function hashOpaqueToken(token: string): string {
  return crypto.createHash('sha256').update(token, 'utf8').digest('hex');
}

export function generatePkcePair(): { codeVerifier: string; codeChallenge: string } {
  const codeVerifier = crypto.randomBytes(32).toString('base64url');
  const codeChallenge = crypto.createHash('sha256').update(codeVerifier, 'utf8').digest('base64url');
  return { codeVerifier, codeChallenge };
}

// ============================================================================
// 3. JWT SIGNING & VERIFICATION (HS256, constant-time signature verify)
// ============================================================================

export interface JwtClaims {
  sub: string;
  sid: string;
  email: string;
  type: 'access' | 'refresh' | 'mfa_pending';
  iat: number;
  exp: number;
  iss: string;
  jti: string;
}

export function signJwt(
  payload: Omit<JwtClaims, 'iat' | 'exp' | 'iss' | 'jti'>,
  secret: string,
  ttlSeconds: number,
  issuer = 'lwflow-api',
): string {
  const now = Math.floor(Date.now() / 1000);
  const fullPayload: JwtClaims = {
    ...payload,
    iss: issuer,
    iat: now,
    exp: now + ttlSeconds,
    jti: crypto.randomUUID(),
  };
  const headerB64 = Buffer.from(JSON.stringify({ alg: 'HS256', typ: 'JWT' })).toString('base64url');
  const payloadB64 = Buffer.from(JSON.stringify(fullPayload)).toString('base64url');
  const signingInput = `${headerB64}.${payloadB64}`;
  const sig = crypto.createHmac('sha256', secret).update(signingInput).digest('base64url');
  return `${signingInput}.${sig}`;
}

export function verifyJwt(token: string, secret: string, expectedIssuer = 'lwflow-api'): JwtClaims | null {
  const parts = token.split('.');
  if (parts.length !== 3) return null;
  const [headerB64, payloadB64, sigB64] = parts;
  if (!headerB64 || !payloadB64 || !sigB64) return null;

  try {
    const header = JSON.parse(Buffer.from(headerB64, 'base64url').toString('utf8')) as { alg?: string };
    if (header.alg !== 'HS256') return null;

    const signingInput = `${headerB64}.${payloadB64}`;
    const expectedSig = crypto.createHmac('sha256', secret).update(signingInput).digest();
    const providedSig = Buffer.from(sigB64, 'base64url');
    if (expectedSig.length !== providedSig.length) return null;
    if (!crypto.timingSafeEqual(expectedSig, providedSig)) return null;

    const claims = JSON.parse(Buffer.from(payloadB64, 'base64url').toString('utf8')) as JwtClaims;
    const now = Math.floor(Date.now() / 1000);
    if (typeof claims.exp !== 'number' || claims.exp <= now) return null;
    if (claims.iss !== expectedIssuer) return null;
    return claims;
  } catch {
    return null;
  }
}

// ============================================================================
// 4. CREDENTIAL VAULT (AES-256-GCM WITH VERSIONED KEY DERIVATION & MASKING)
// ============================================================================

export interface EncryptedEnvelope {
  ciphertext: string;
  iv: string;
  authTag: string;
  keyVersion: string;
}

function deriveKeyMaterial(masterSecret: string, keyVersion: string): Buffer {
  // HKDF-like domain separation per keyVersion into 32-byte AES-256 key
  return crypto.createHmac('sha256', masterSecret).update(`lwflow:vault:${keyVersion}`).digest();
}

export function encryptSecret(
  plaintext: string,
  masterSecret: string,
  keyVersion = 'v1',
): EncryptedEnvelope {
  const trimmed = plaintext.trim();
  if (!trimmed) {
    throw new Error('Cannot encrypt an empty secret.');
  }
  const key = deriveKeyMaterial(masterSecret, keyVersion);
  const iv = crypto.randomBytes(12);
  const cipher = crypto.createCipheriv('aes-256-gcm', key, iv);
  const encrypted = Buffer.concat([cipher.update(trimmed, 'utf8'), cipher.final()]);
  const authTag = cipher.getAuthTag();
  return {
    ciphertext: encrypted.toString('base64'),
    iv: iv.toString('base64'),
    authTag: authTag.toString('base64'),
    keyVersion,
  };
}

export function decryptSecret(envelope: EncryptedEnvelope, masterSecret: string): string {
  const key = deriveKeyMaterial(masterSecret, envelope.keyVersion);
  const iv = Buffer.from(envelope.iv, 'base64');
  const authTag = Buffer.from(envelope.authTag, 'base64');
  const ciphertext = Buffer.from(envelope.ciphertext, 'base64');
  const decipher = crypto.createDecipheriv('aes-256-gcm', key, iv);
  decipher.setAuthTag(authTag);
  return Buffer.concat([decipher.update(ciphertext), decipher.final()]).toString('utf8');
}

export function maskSecret(rawSecret: string): string {
  const trimmed = rawSecret.trim();
  if (!trimmed) return '';
  if (trimmed.length <= 4) return '••••';
  return `••••${trimmed.slice(-4)}`;
}

// ============================================================================
// 5. LOG & PAYLOAD SECRET REDACTION
// ============================================================================

const SECRET_KEY_NAMES = /(password|secret|token|api[_-]?key|authorization|refresh[_-]?token|client[_-]?secret|private[_-]?key)/i;
const INLINE_TOKEN_REGEX = /((?:bearer\s+|authorization:\s*bearer\s+|api[_-]?key[=:\s]+|sk-[a-zA-Z0-9_-]{8,}|ghp_[a-zA-Z0-9]{8,}|xoxb-[a-zA-Z0-9-]+))([a-zA-Z0-9_\-.]{4,})?/gi;

export function redactSecrets(input: string, knownSecrets: Iterable<string> = []): string {
  let output = input;
  for (const secret of knownSecrets) {
    const clean = secret.trim();
    if (clean.length >= 4) {
      output = output.split(clean).join('[REDACTED]');
    }
  }
  return output.replace(INLINE_TOKEN_REGEX, (full, prefix: string) => {
    if (prefix.toLowerCase().startsWith('bearer') || prefix.toLowerCase().startsWith('authorization') || prefix.toLowerCase().startsWith('api')) {
      return `${prefix}[REDACTED]`;
    }
    return '[REDACTED]';
  });
}

export function redactObjectSecrets<T>(value: T, knownSecrets: Iterable<string> = []): T {
  const secretsList = Array.from(knownSecrets);
  const walk = (node: unknown): unknown => {
    if (typeof node === 'string') return redactSecrets(node, secretsList);
    if (Array.isArray(node)) return node.map(walk);
    if (node && typeof node === 'object') {
      const out: Record<string, unknown> = {};
      for (const [k, v] of Object.entries(node as Record<string, unknown>)) {
        if (SECRET_KEY_NAMES.test(k) && typeof v === 'string' && v.trim().length > 0) {
          out[k] = '[REDACTED]';
        } else {
          out[k] = walk(v);
        }
      }
      return out;
    }
    return node;
  };
  return walk(value) as T;
}

// ============================================================================
// 6. SSRF PROTECTION (SCHEME + HOST + PRIVATE/METADATA IP BLOCKLIST)
// ============================================================================

const BLOCKED_HOSTNAMES = new Set([
  'localhost',
  'localhost.localdomain',
  'ip6-localhost',
  'ip6-loopback',
  'metadata.google.internal',
  'metadata',
  '0.0.0.0',
]);

export function isPrivateOrReservedIp(ip: string): boolean {
  const clean = ip.replace(/^\[|\]$/g, '').toLowerCase();
  if (net.isIPv4(clean)) {
    const parts = clean.split('.').map(Number);
    const [a, b] = parts;
    if (a === 10) return true; // 10.0.0.0/8
    if (a === 127) return true; // Loopback 127.0.0.0/8
    if (a === 0) return true; // Current network 0.0.0.0/8
    if (a === 169 && b === 254) return true; // Link-local & cloud metadata 169.254.0.0/16
    if (a === 172 && b >= 16 && b <= 31) return true; // 172.16.0.0/12
    if (a === 192 && b === 168) return true; // 192.168.0.0/16
    if (a === 100 && b >= 64 && b <= 127) return true; // CGNAT 100.64.0.0/10
    if (a >= 224) return true; // Multicast & reserved
    return false;
  }
  if (net.isIPv6(clean)) {
    if (clean === '::1' || clean === '::') return true;
    if (clean.startsWith('fe80:')) return true; // Link-local
    if (clean.startsWith('fc') || clean.startsWith('fd')) return true; // Unique local
    if (clean.startsWith('::ffff:')) {
      return isPrivateOrReservedIp(clean.slice('::ffff:'.length));
    }
    return false;
  }
  return false;
}

export interface SafeUrlCheckOptions {
  requireHttps?: boolean;
  allowedHosts?: string[];
  allowPrivateInDev?: boolean;
}

export function validateSafeOutboundUrl(
  rawUrl: string,
  options: SafeUrlCheckOptions = {},
): { ok: true; parsed: URL } | { ok: false; reason: string } {
  let parsed: URL;
  try {
    parsed = new URL(rawUrl.trim());
  } catch {
    return { ok: false, reason: 'Invalid URL syntax.' };
  }

  const protocol = parsed.protocol.toLowerCase();
  if (protocol !== 'https:' && protocol !== 'http:') {
    return { ok: false, reason: `Disallowed URL scheme "${protocol}". Only HTTPS/HTTP permitted.` };
  }
  if (options.requireHttps && protocol !== 'https:') {
    return { ok: false, reason: 'HTTPS is required for this endpoint.' };
  }

  const hostname = parsed.hostname.toLowerCase().replace(/^\[|\]$/g, '');
  if (!hostname) {
    return { ok: false, reason: 'URL hostname is empty.' };
  }

  if (!options.allowPrivateInDev) {
    if (BLOCKED_HOSTNAMES.has(hostname) || hostname.endsWith('.local') || hostname.endsWith('.internal')) {
      return { ok: false, reason: `Blocked internal or metadata hostname "${hostname}".` };
    }
    if (isPrivateOrReservedIp(hostname)) {
      return { ok: false, reason: `Blocked private or reserved IP address "${hostname}".` };
    }
  }

  if (options.allowedHosts && options.allowedHosts.length > 0) {
    const allowed = options.allowedHosts.some((h) => hostname === h.toLowerCase() || hostname.endsWith(`.${h.toLowerCase()}`));
    if (!allowed) {
      return { ok: false, reason: `Hostname "${hostname}" is not in allowedHosts.` };
    }
  }

  return { ok: true, parsed };
}

// ============================================================================
// 7. WEBHOOK HMAC SIGNATURES & ANTI-REPLAY
// ============================================================================

export function signWebhookPayload(payload: string, secret: string, timestampSec: number): string {
  const signedContent = `${timestampSec}.${payload}`;
  return crypto.createHmac('sha256', secret).update(signedContent, 'utf8').digest('hex');
}

export function verifyWebhookSignature(
  payload: string,
  secret: string,
  providedSignatureHex: string,
  timestampSec: number,
  toleranceSeconds = 300,
): { valid: boolean; reason?: string } {
  const nowSec = Math.floor(Date.now() / 1000);
  if (Math.abs(nowSec - timestampSec) > toleranceSeconds) {
    return { valid: false, reason: 'Webhook timestamp outside replay tolerance window.' };
  }
  const cleanHex = providedSignatureHex.replace(/^sha256=/i, '').trim();
  if (!/^[a-f0-9]{64}$/i.test(cleanHex)) {
    return { valid: false, reason: 'Malformed webhook signature format.' };
  }
  const expectedHex = signWebhookPayload(payload, secret, timestampSec);
  const a = Buffer.from(expectedHex, 'hex');
  const b = Buffer.from(cleanHex, 'hex');
  if (a.length !== b.length || !crypto.timingSafeEqual(a, b)) {
    return { valid: false, reason: 'Webhook HMAC signature mismatch.' };
  }
  return { valid: true };
}

// ============================================================================
// 8. TOTP MFA (RFC 6238 BASE32 / HMAC-SHA1)
// ============================================================================

const BASE32_ALPHABET = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ234567';

export function generateTotpSecret(): string {
  const bytes = crypto.randomBytes(20);
  let bits = '';
  for (const byte of bytes) {
    bits += byte.toString(2).padStart(8, '0');
  }
  let out = '';
  for (let i = 0; i + 5 <= bits.length; i += 5) {
    out += BASE32_ALPHABET[parseInt(bits.slice(i, i + 5), 2)];
  }
  return out;
}

function decodeBase32(base32: string): Buffer {
  const clean = base32.toUpperCase().replace(/[^A-Z2-7]/g, '');
  let bits = '';
  for (const ch of clean) {
    const idx = BASE32_ALPHABET.indexOf(ch);
    if (idx >= 0) bits += idx.toString(2).padStart(5, '0');
  }
  const bytes: number[] = [];
  for (let i = 0; i + 8 <= bits.length; i += 8) {
    bytes.push(parseInt(bits.slice(i, i + 8), 2));
  }
  return Buffer.from(bytes);
}

export function generateTotpCode(secretBase32: string, stepOffset = 0, nowMs = Date.now()): string {
  const counter = Math.floor(nowMs / 1000 / 30) + stepOffset;
  const buf = Buffer.alloc(8);
  buf.writeBigInt64BE(BigInt(counter));
  const key = decodeBase32(secretBase32);
  const hmac = crypto.createHmac('sha1', key).update(buf).digest();
  const offset = hmac[hmac.length - 1] & 0x0f;
  const code =
    ((hmac[offset] & 0x7f) << 24) |
    ((hmac[offset + 1] & 0xff) << 16) |
    ((hmac[offset + 2] & 0xff) << 8) |
    (hmac[offset + 3] & 0xff);
  return String(code % 1_000_000).padStart(6, '0');
}

export function verifyTotpCode(secretBase32: string, code: string, windowSteps = 1): boolean {
  const clean = code.trim();
  if (!/^\d{6}$/.test(clean)) return false;
  for (let offset = -windowSteps; offset <= windowSteps; offset++) {
    const expected = generateTotpCode(secretBase32, offset);
    if (crypto.timingSafeEqual(Buffer.from(expected), Buffer.from(clean))) {
      return true;
    }
  }
  return false;
}
