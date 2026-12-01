#!/usr/bin/env python3
import os
import json
import sys

DEFAULT_SERVICES_JSON = {
    "project_info": {
        "project_number": "728833134292",
        "project_id": "gen-lang-client-0529650288",
        "storage_bucket": "gen-lang-client-0529650288.firebasestorage.app"
    },
    "client": [
        {
            "client_info": {
                "mobilesdk_app_id": "1:728833134292:android:cbd833b9c582b7baae3541",
                "android_client_info": {
                    "package_name": "com.aistudio.lwflow.k7m4xp"
                }
            },
            "oauth_client": [
                {
                    "client_id": "728833134292-trtgnbf5m35j81fujhj358ql352lli1d.apps.googleusercontent.com",
                    "client_type": 1,
                    "android_info": {
                        "package_name": "com.aistudio.lwflow.k7m4xp",
                        "certificate_hash": "38662b763e9e0cbd7fd33770ce98b2e6ed71a012"
                    }
                },
                {
                    "client_id": "728833134292-utt87sn285o5pl9q4guukcli8m3mjq7s.apps.googleusercontent.com",
                    "client_type": 3
                }
            ],
            "api_key": [
                {
                    "current_key": "AIzaSyCOINlfL9gldii_eXkWoAgRTD3gZ0ud45M"
                }
            ],
            "services": {
                "appinvite_service": {
                    "other_platform_oauth_client": [
                        {
                            "client_id": "728833134292-utt87sn285o5pl9q4guukcli8m3mjq7s.apps.googleusercontent.com",
                            "client_type": 3
                        }
                    ]
                }
            }
        }
    ],
    "configuration_version": "1"
}

def main():
    os.makedirs("app", exist_ok=True)
    target_path = os.path.join("app", "google-services.json")

    secret_raw = os.environ.get("GOOGLE_SERVICES_JSON", "").strip()
    data = None

    if secret_raw:
        print("Writing app/google-services.json from GOOGLE_SERVICES_JSON secret...")
        try:
            data = json.loads(secret_raw)
        except Exception as e:
            print(f"::warning::GOOGLE_SERVICES_JSON secret was not valid JSON ({e}). Falling back to repository or default file.")

    if data is None and os.path.isfile(target_path):
        print(f"Using existing repository {target_path}.")
        try:
            with open(target_path, "r", encoding="utf-8") as f:
                data = json.load(f)
        except Exception as e:
            print(f"::warning::Existing {target_path} failed to parse ({e}). Generating fallback.")
            data = None

    if data is None:
        print(f"::warning::{target_path} is missing or invalid and GOOGLE_SERVICES_JSON secret is not set.")
        print(f"Generating fallback {target_path} for package com.aistudio.lwflow.k7m4xp.")
        data = DEFAULT_SERVICES_JSON

    with open(target_path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)
    print(f"Wrote valid {target_path}.")

    # Validate content
    project_id = data.get("project_info", {}).get("project_id", "<missing>")
    clients = data.get("client", [])
    packages = [
        c.get("client_info", {}).get("android_client_info", {}).get("package_name", "<unknown>")
        for c in clients
    ]
    target_client = next(
        (c for c in clients if c.get("client_info", {}).get("android_client_info", {}).get("package_name") == "com.aistudio.lwflow.k7m4xp"),
        None
    )

    if target_client is None:
        print("::warning::com.aistudio.lwflow.k7m4xp is not registered in app/google-services.json; Google Sign-In will be disabled.")
    else:
        oauth_clients = target_client.get("oauth_client", [])
        has_web_oauth = any(oc.get("client_type") == 3 for oc in oauth_clients)
        print(f"Firebase project_id={project_id}, packages={packages}, target_has_web_oauth={has_web_oauth}")

if __name__ == "__main__":
    main()
