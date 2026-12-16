# My AI Assistant (A-Z Voice Control + Desktop Gmail Sync)

## Features
1. **A-Z Voice Automation**: Call, SMS, WhatsApp messages (by contact name or number), Gmail compose, Open Apps, Accessibility Screen Clicks, Scroll, Back/Home navigation, Flashlight, Wi-Fi/Bluetooth settings.
2. **Desktop Gmail Auto-Forwarder (Notification, SMS & WhatsApp Sync)**:
   - Toggle button in the app UI to turn Desktop Sync **ON / OFF**.
   - Captures incoming Phone Notifications, WhatsApp messages, and SMS in real time using Android `NotificationListenerService` & `BroadcastReceiver`.
   - Forwards them automatically to your Desktop Gmail address via a Google Apps Script Webhook.

## Setup Instructions
1. **Desktop Gmail Webhook Setup (2 Minutes)**:
   - Go to [script.google.com](https://script.google.com) on your desktop browser (logged into your Gmail).
   - Create a **New Project**, paste the code from `google-apps-script-webhook.js`.
   - Click **Deploy -> New Deployment -> Web App** -> Execute as: **Me** -> Who has access: **Anyone**.
   - Copy the **Web App URL** and paste it inside the mobile app's "Desktop Gmail Webhook URL" field.
2. **Build APK via GitHub Actions**:
   - Upload all files from this ZIP to a GitHub repository (`main` branch).
   - Go to the **Actions** tab on GitHub, wait ~3 minutes for `Build Android AI Assistant APK` to finish, and download `My-AI-Assistant-APK` from Artifacts.
3. **Phone Permissions**:
   - Install APK -> Open **Settings -> Apps -> My AI Assistant -> 3 dots (top right) -> Allow restricted settings**.
   - Enable **Accessibility Service** and **Notification Access** using the buttons inside the app.
