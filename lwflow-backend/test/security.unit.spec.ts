import { describe, it, expect } from 'vitest';
import {
  decryptSecret,
  encryptSecret,
  generateOpaqueToken,
  generatePkcePair,
  generateTotpCode,
  generateTotpSecret,
  hashOpaqueToken,
  hashPassword,
  isPrivateOrReservedIp,
  maskSecret,
  redactObjectSecrets,
  redactSecrets,
  signJwt,
  signWebhookPayload,
  validateSafeOutboundUrl,
  verifyJwt,
  verifyPassword,
  verifyTotpCode,
  verifyWebhookSignature,
} from '@lwflow/security';

describe('Security Primitives (@lwflow/security)', () => {
  it('hashes and verifies passwords using scrypt with per-password random salt', () => {
    const h1 = hashPassword('StrongPass!2026');
    const h2 = hashPassword('StrongPass!2026');
    expect(h1).not.toEqual(h2);
    expect(h1.startsWith('scrypt$')).toBe(true);
    expect(verifyPassword('StrongPass!2026', h1)).toBe(true);
    expect(verifyPassword('WrongPass!2026', h1)).toBe(false);
    expect(() => hashPassword('short')).toThrow();
  });

  it('signs and verifies HS256 JWT tokens and rejects tampering or wrong secrets', () => {
    const secret = 'test-jwt-secret-key-min-32-chars!!';
    const token = signJwt(
      { sub: 'usr_1', sid: 'ses_1', email: 'op@lwflow.dev', type: 'access' },
      secret,
      300,
    );
    const decoded = verifyJwt(token, secret);
    expect(decoded).not.toBeNull();
    expect(decoded?.sub).toBe('usr_1');
    expect(decoded?.sid).toBe('ses_1');
    expect(verifyJwt(token, 'wrong-secret')).toBeNull();

    const parts = token.split('.');
    const tampered = `${parts[0]}.${parts[1]}.tamperedSig`;
    expect(verifyJwt(tampered, secret)).toBeNull();
  });

  it('encrypts secrets with AES-256-GCM, supports key rotation, and masks secrets safely', () => {
    const master = 'vault-master-key-min-32-characters-!';
    const raw = 'sk-live-secret-abcdef123456';
    const v1 = encryptSecret(raw, master, 'v1');
    expect(v1.ciphertext).not.toContain(raw);
    expect(decryptSecret(v1, master)).toBe(raw);

    const v2 = encryptSecret(raw, master, 'v2');
    expect(v2.keyVersion).toBe('v2');
    expect(decryptSecret(v2, master)).toBe(raw);
    expect(() => decryptSecret(v1, 'wrong-master-key')).toThrow();

    expect(maskSecret(raw)).toBe('••••3456');
    expect(maskSecret('abc')).toBe('••••');
  });

  it('redacts secrets in logs, inline tokens, and nested objects', () => {
    const known = ['super-secret-value-9988'];
    const logMsg = redactSecrets(
      'Calling API Authorization: Bearer mytoken12345 with key super-secret-value-9988 and sk-proj123456789',
      known,
    );
    expect(logMsg).not.toContain('super-secret-value-9988');
    expect(logMsg).not.toContain('sk-proj123456789');
    expect(logMsg).toContain('[REDACTED]');

    const sanitized = redactObjectSecrets(
      {
        user: 'alice',
        apiKey: 'secret-api-key',
        nested: {
          password: 'db-password-1',
          message: 'token super-secret-value-9988 leaked',
        },
      },
      known,
    );
    expect(sanitized.apiKey).toBe('[REDACTED]');
    expect(sanitized.nested.password).toBe('[REDACTED]');
    expect(sanitized.nested.message).not.toContain('super-secret-value-9988');
  });

  it('blocks SSRF targets including loopback, private ranges, cloud metadata, and unsafe schemes', () => {
    const blockedUrls = [
      'http://127.0.0.1:8080/admin',
      'http://localhost:5432',
      'http://169.254.169.254/latest/meta-data/',
      'http://metadata.google.internal/computeMetadata/v1/',
      'http://10.0.0.1/internal',
      'http://172.16.5.10/metrics',
      'http://192.168.1.5/router',
      'http://[::1]:3000',
      'file:///etc/passwd',
      'javascript:alert(1)',
    ];
    for (const url of blockedUrls) {
      const check = validateSafeOutboundUrl(url);
      expect(check.ok).toBe(false);
    }

    expect(isPrivateOrReservedIp('169.254.169.254')).toBe(true);
    expect(isPrivateOrReservedIp('8.8.8.8')).toBe(false);

    const safe = validateSafeOutboundUrl('https://api.github.com/repos/lwflow/core', { requireHttps: true });
    expect(safe.ok).toBe(true);
  });

  it('verifies HMAC-SHA256 webhook signatures and rejects stale timestamps or bad signatures', () => {
    const secret = 'whsec_test_123456';
    const payload = JSON.stringify({ event: 'workflow.trigger', id: 'evt_1' });
    const nowSec = Math.floor(Date.now() / 1000);
    const sig = signWebhookPayload(payload, secret, nowSec);

    expect(verifyWebhookSignature(payload, secret, sig, nowSec).valid).toBe(true);
    expect(verifyWebhookSignature(payload, secret, `sha256=${sig}`, nowSec).valid).toBe(true);
    expect(verifyWebhookSignature(payload, secret, sig, nowSec - 600).valid).toBe(false);
    expect(verifyWebhookSignature(payload + 'x', secret, sig, nowSec).valid).toBe(false);
  });

  it('generates PKCE S256 pairs, opaque tokens, and RFC 6238 TOTP MFA codes', () => {
    const tok = generateOpaqueToken();
    expect(hashOpaqueToken(tok)).toHaveLength(64);
    const pkce = generatePkcePair();
    expect(pkce.codeVerifier.length).toBeGreaterThan(20);
    expect(pkce.codeChallenge).not.toEqual(pkce.codeVerifier);

    const mfaSecret = generateTotpSecret();
    const code = generateTotpCode(mfaSecret);
    expect(code).toMatch(/^\d{6}$/);
    expect(verifyTotpCode(mfaSecret, code)).toBe(true);
    expect(verifyTotpCode(mfaSecret, '000000')).toBe(false);
  });
});
