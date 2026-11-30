#!/usr/bin/env python3
import os
import sys
import base64
import re
import subprocess

# Built-in fallback debug keystore Base64 matching SHA-1: 38:66:2B:76:3E:9E:0C:BD:7F:D3:37:70:CE:98:B2:E6:ED:71:A0:12
FALLBACK_KEYSTORE_BASE64 = "MIIKVgIBAzCCCgAGCSqGSIb3DQEHAaCCCfEEggntMIIJ6TCCBcAGCSqGSIb3DQEHAaCCBbEEggWtMIIFqTCCBaUGCyqGSIb3DQEMCgECoIIFQDCCBTwwZgYJKoZIhvcNAQUNMFkwOAYJKoZIhvcNAQUMMCsEFM/mouO+o6Ey8i5i57+ZDlw7nX0XAgInEAIBIDAMBggqhkiG9w0CCQUAMB0GCWCGSAFlAwQBKgQQ9qP1cT23Ba5NoFa1pnWMcQSCBNALBP4l91+2+wncfKWxBoqh6TaTLnr4lO0za0jaqeEw4pProBtstozzRxbcW5XTTnRWWRV3gO3d8XynuQScmo6+XJ86AbnsYuHiJVQXDxMB/tCRCZNC3Eu9VUIiBWbWOoUEO09F90FnyfijjzYsFqSvnpB1/mGxbqI4J9vQD8LL+JzwcOGbRQeNJVy9/8yxmaiT1onUNM1SKDTlfy7VZ+amSvvm88URom3HctU8Tyo1gyinf3cE05FXGpgfLPvK29la/3WBdWRr4ELsGhCMnEKPI3B3hvIEyzrK0M0Su17vT+G78TV8Psak6SL/1ydiuwLFnbiSFeFsCOFYzOq0Ur+oiFjNJarfl4aCtDXiutfPdN1KjAsVmoZ7OM/VF39nv8bIn+slWWFqwtcvCQ37aFy1FhqMIJCssmjwWnBC9ADVGE7VmmPf9vEex4b3tK7+6ZuBoiOTWvY6JGo/mSabEDjwmSbqtWZ6GIeV/ZBF5Jf0JQ/bPPUeWMG8rIgM+S5GLZQIDPT9WXaQRl1Rt8c0/6q9gpTr1AheWwBEY6xzFXPLOqxCaazll5VNGU0+Y8dUT+BcV7V91CyLlaxG5vCZBvVdGfXj90ffshPGcNKSi9YUQdvMhjX29QVszG+XM/SOVJVdsfHA5SoY1YVhMKsnoPni4KREFbNa86mgoqE0EO2SOsRfk7/ntxvqCT1e96Hn3zARMCNM3NDOuhfDWCmCe/yZCDl24RVvd/owHqy05LyRQPhcS1RX0EFrez2hSQ11gvi3RIk7LA1gWDDxlhv2tWS4iQRhCsmvoSY5cCl1KXGr2ecLwjgCK8VhZLCMFhg69oIYzjyO0a69mgYymI2MpDR4LIY32+FvmG44spfPjg0bToXooIJ6RseMamyiG7eAo5hblJDMUFUHwwEJrIpovwj8jXhzs3lGCtNJrw6jJcuDoj1Xh1PI+H6UGj5P8KdVq6/eFWByfrZeMVZ/qh6k+NcsH76G/tifqnVzipzaEyzqhMYio/wvbO9blrSR6hGO7ey7PpnAN4xSqkGW37XsWyb6P2B9zow73P9Wqya7Y9f3Iy64z9SIaEpWpHYh7udlpU3Ke7slr7LAdpZaAoywA8SMY7QGTQXpwadmVhSZbG5zVC1caQlh9K83/dA9QIzwjUAyaPK/l+NqsUvdGwXZcidxSZKT1F75rFNlgwd8gl62fEoktsu4glcsM/qIAmFWSUiFAU66ONkNCxWgAM2aC8GEDcNpfmeSs74ICPu3N6m8ESqcWHWbiqTcet2723wFpuKGy3MZwCbotsSI4YzVjUHyTDiuMmv/vcWWvs058QsGCllacCjfeIRhTePFU1mRfmGPKBlSwKSKIKPOyOnYNq/TKm1B+CdN9vRNY6IrMy30IA+u1fTtgCps1TCqPoOAnhebDOLCfB7/57TFS3+WF4hLWzX1R2syZENh54uJAvLTg8Xnvt7hM8qAj5Tz2zZoqOC7LwcckYqLSQwoIsiZdX3cor5L+o4Wrnp/QQoE7ViPo8lnjiHKg32oWMciA3iyPPTqXRZ3Z6AcUJQHcT+F0pO+MylU95v0yPyWJPo4tsSXaRL1koshqnEgKgAb+aU1uXDzLw5CFifQ9NtvpdAF38TVYwvs2UJzOIEdgaT51dkrtDFSMC0GCSqGSIb3DQEJFDEgHh4AYQBuAGQAcgBvAGkAZABkAGUAYgB1AGcAawBlAHkwIQYJKoZIhvcNAQkVMRQEElRpbWUgMTc5NTc4NjAxOTAzNTCCBCEGCSqGSIb3DQEHBqCCBBIwggQOAgEAMIIEBwYJKoZIhvcNAQcBMGYGCSqGSIb3DQEFDTBZMDgGCSqGSIb3DQEFDDArBBRdAE3SvnhaUzLbKNS2Typci51uEAICJxACASAwDAYIKoZIhvcNAgkFADAdBglghkgBZQMEASoEEJ+mq4Unt8wIpLLNnE6RbjKAggOQuRIKDUEZqAa/Md3APraFG8HYcuKLC7GX/ZQxutY26uOHEpA10FKYkH7DIsaKN00LPg9MkprLH0hMEro862kiG2iV8DjgUsF2oMCKn5A+AQPnlSuJPQu/Z+ApRDA2yKILdtfOhW24C6OKev4gkMvJw0lbPkMWHE0L/lSyEavfzn05nNAfgQJnJpDWwEMxbR3oy2TehVBAOpAyt3wMIiT09N7iXbD9o7xsQgFY1fB6R1sF3vvAJPt0R8OVGOe9EjN1owtghN61cwQdpEtbTN8i95irQ7HQUEM6w3VZDxtBR7kFdy8tViMQhObbYijT/ngZioQV7Emh3F+NRTgM+JIv4sdvZalpLy8xg9VoU9Hy344BbnqKwjIvXCnURz2NV/QOYBS938VnS2ICwUKJO1nUDKdshU934svfd+coTGPmMPZjKN2aVpOqLuS+GDuIWKzFMnb8+Rb/H3D1Mh+Dwc2QYK7eJhdtkV30RJR0S859WFVh0fUBNdO7IvyXbPtAWzJRuaNppLkKXEGBuWNclMZDLhoA37X4vR57JFrHqviE0814AolNG0+lZ/QHJQCYRSw2gWTn8Sq7JgRl8VOuLcEHfFllc11gfFPX+VWb96ppQA91maFUYuhwpwjmQnqwymRcAzt/deujbD6PHIyl3ifGwMxQlR7FdXxP1BtxKVaMoWOkh0VZPJ8Ow/rrIxn4KLAs6539XcaBynmLr5s/7ZXssi3hRHBcVsccZkn9GkMA/j23LVWqQTsMSPt51geUpLlBGKLhYGIjESyJaE7zkz+izrnFB7a1H/pU7KSu2DLk/sLC3PjnMtkXno3A48wQkcYA/FO0MLhbxwJyQaRo81S17Rru3xutBedVs4w6L8Jl4pKT2JNRWzIyD7uDsFgPz24wmox6fl7qcbd44dVD386av8SzVIDIAyQrND4S4/yoMRzLseDvRUpjA5HWYEOSmhaAt6M9W96ldO+xsppzagG868OI8AHiZ9I4u+u1P6AFMavf73F+GErbw+SbFqCntQzGgrHswae9+JuMSS7a0+C8Esdx0j+1NZeE548tEaRXuxwJRBrBZYQRyXI5r66s5vZyQLt76oFIZLPxfCdYaPhSCvKoeWomz//IaxcpyHc1iWvjBFf5tnRbhlwt+uxQ93EvHYumr5+wlvgmUe7ToOMw663xHnjvuqHO4xsol5R56nmOPe4riD11ZWPgBqUFpYCpME0wMTANBglghkgBZQMEAgEFAAQgw1Cxgu9NpIoy0yqBJHdJ0NYeiXua9/1I7JmrfoTvyikEFN3p1Px3dWekdVYPEz3OXxwF3wT0AgInEA=="

def decode_base64_safely(raw_input: str) -> bytes:
    # Filter ASCII, remove BOM and whitespace
    ascii_clean = "".join(c for c in raw_input if ord(c) < 128)
    cleaned = re.sub(r"\s+", "", ascii_clean.lstrip("\ufeff")).strip("\"'")
    if not cleaned:
        raise ValueError("Base64 string is empty after stripping whitespace.")
    cleaned = cleaned.replace("-", "+").replace("_", "/")
    pad = (-len(cleaned)) % 4
    if pad:
        cleaned += "=" * pad
    return base64.b64decode(cleaned, validate=False)

def main():
    raw_secret = os.environ.get("DEBUG_KEYSTORE_BASE64", "").strip()

    decoded_bytes = None
    if raw_secret:
        print("Restoring debug.keystore from DEBUG_KEYSTORE_BASE64 secret...")
        try:
            decoded_bytes = decode_base64_safely(raw_secret)
        except Exception as e:
            print(f"::warning::DEBUG_KEYSTORE_BASE64 secret decode failed ({e}). Falling back to repository or built-in keystore.")

    if decoded_bytes is None:
        if os.path.isfile("debug.keystore"):
            print("Using existing repository debug.keystore.")
        elif os.path.isfile("debug.keystore.base64"):
            print("Restoring debug.keystore from repository debug.keystore.base64...")
            try:
                with open("debug.keystore.base64", "r", encoding="utf-8") as f:
                    decoded_bytes = decode_base64_safely(f.read())
            except Exception as e:
                print(f"::warning::debug.keystore.base64 decode failed ({e}). Falling back to embedded keystore.")

    if decoded_bytes is None and not os.path.isfile("debug.keystore"):
        print("Restoring debug.keystore from built-in embedded fallback Base64...")
        decoded_bytes = decode_base64_safely(FALLBACK_KEYSTORE_BASE64)

    if decoded_bytes is not None:
        with open("debug.keystore", "wb") as f:
            f.write(decoded_bytes)
        print(f"Successfully wrote debug.keystore ({len(decoded_bytes)} bytes).")

    # Inspect keystore with keytool
    print("Inspecting debug.keystore with keytool...")
    res = subprocess.run(
        ["keytool", "-list", "-v", "-keystore", "debug.keystore", "-storepass", "android"],
        capture_output=True,
        text=True,
    )
    if res.returncode == 0:
        for line in res.stdout.splitlines():
            if any(k in line for k in ["Alias name:", "SHA1:", "SHA256:"]):
                print("  " + line.strip())
        print("Keytool certificate validation passed.")
    else:
        print("::warning::keytool list with default storepass failed; attempting general inspection:")
        subprocess.run(["keytool", "-list", "-keystore", "debug.keystore"], check=False)

if __name__ == "__main__":
    main()
