# 19. Security & Permissions (`com.example.ui.library.security`)

- **Icon (`LwflowIcons`)**: `shield-check` (`LwflowIcons.ShieldCheck`)
- **Purpose**: Password entropy strength meter, 6-digit 2FA OTP verifier, RBAC role selector, last-4 secret key masking, and sensitive action audit log rows.
- **Components**: `LwflowPasswordStrength`, `evaluatePasswordStrength`, `maskSecretHint`, `LwflowPasswordStrengthMeter`, `LwflowTwoFactorCodeInput`, `LwflowRoleSelector`, `LwflowMaskedKeyRow`, `LwflowAuditLogEntry`, `LwflowAuditLogRow`.
- **Security Guarantee**: Raw API keys are never rendered in UI state; `maskSecretHint()` truncates to `••••` + last 4 characters.
- **Status**: Complete.
