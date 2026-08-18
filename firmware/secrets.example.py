# Copy this file to `secrets.py` and fill in your WiFi credentials.
# secrets.py is gitignored — it holds local-only configuration.

secrets = {
    "ssid":     "YOUR_WIFI_SSID",
    "password": "YOUR_WIFI_PASSWORD",

    # Optional. If unset, the device advertises as "anvil-meeting.local".
    # 1–32 chars, [A-Za-z0-9-]. Becomes the mDNS instance name and hostname.
    "device_name": "anvil-meeting",
}
