const micBtn = document.getElementById("micBtn");
const statusEl = document.getElementById("status");
const apiKeyInput = document.getElementById("apiKey");
const gmailSyncToggle = document.getElementById("gmailSyncToggle");
const desktopEmailInput = document.getElementById("desktopEmail");
const webhookUrlInput = document.getElementById("webhookUrl");
const syncBadge = document.getElementById("syncBadge");
const logBox = document.getElementById("logBox");

function addLog(msg) {
  const time = new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' });
  logBox.innerHTML = `[${time}] ${msg}<br>` + logBox.innerHTML;
}

// Load saved settings
apiKeyInput.value = localStorage.getItem("gemini_api_key") || "";
desktopEmailInput.value = localStorage.getItem("desktop_email") || "";
webhookUrlInput.value = localStorage.getItem("webhook_url") || "";
const savedSync = localStorage.getItem("gmail_sync_enabled") === "true";
gmailSyncToggle.checked = savedSync;
updateSyncUI(savedSync);

function saveAndPushSyncConfig() {
  const enabled = gmailSyncToggle.checked;
  const email = desktopEmailInput.value.trim();
  const webhook = webhookUrlInput.value.trim();

  localStorage.setItem("gmail_sync_enabled", enabled);
  localStorage.setItem("desktop_email", email);
  localStorage.setItem("webhook_url", webhook);
  updateSyncUI(enabled);

  if (window.Capacitor?.Plugins?.AssistantPlugin) {
    window.Capacitor.Plugins.AssistantPlugin.configureDesktopSync({
      enabled,
      email,
      webhookUrl: webhook
    });
    addLog(`Desktop Gmail Sync ${enabled ? "ENABLED" : "DISABLED"}`);
  }
}

function updateSyncUI(enabled) {
  syncBadge.innerText = enabled ? "ON" : "OFF";
  syncBadge.className = enabled ? "badge on" : "badge";
}

apiKeyInput.addEventListener("change", () => {
  localStorage.setItem("gemini_api_key", apiKeyInput.value.trim());
  addLog("Gemini API Key saved.");
});

gmailSyncToggle.addEventListener("change", () => {
  if (gmailSyncToggle.checked && (!desktopEmailInput.value.trim() || !webhookUrlInput.value.trim())) {
    alert("Pehle apna Desktop Gmail ID aur Webhook URL bharein!");
    gmailSyncToggle.checked = false;
    return;
  }
  saveAndPushSyncConfig();
});

desktopEmailInput.addEventListener("change", saveAndPushSyncConfig);
webhookUrlInput.addEventListener("change", saveAndPushSyncConfig);

// Permission Buttons
document.getElementById("accPermBtn").addEventListener("click", () => {
  if (window.Capacitor?.Plugins?.AssistantPlugin) {
    window.Capacitor.Plugins.AssistantPlugin.openAccessibilitySettings();
  } else {
    addLog("Accessibility Settings (Android APK only)");
  }
});

document.getElementById("notifPermBtn").addEventListener("click", () => {
  if (window.Capacitor?.Plugins?.AssistantPlugin) {
    window.Capacitor.Plugins.AssistantPlugin.openNotificationListenerSettings();
  } else {
    addLog("Notification Access Settings (Android APK only)");
  }
});

// Speech Recognition
const SpeechRecognition = window.SpeechRecognition || window.webkitSpeechRecognition;
const recognition = SpeechRecognition ? new SpeechRecognition() : null;

if (recognition) {
  recognition.lang = "hi-IN";
  recognition.interimResults = false;

  recognition.onresult = async (event) => {
    const transcript = event.results[0][0].transcript;
    micBtn.classList.remove("listening");
    micBtn.innerText = "BOLIYE";
    statusEl.innerText = `Command: "${transcript}"`;
    addLog(`Voice: "${transcript}"`);
    await executeVoiceIntent(transcript);
  };

  recognition.onerror = (err) => {
    micBtn.classList.remove("listening");
    micBtn.innerText = "BOLIYE";
    statusEl.innerText = "Mic error: " + err.error;
  };
}

micBtn.addEventListener("click", () => {
  if (!apiKeyInput.value.trim()) {
    statusEl.innerText = "Pehle Gemini API Key dalein!";
    return;
  }
  if (!recognition) {
    statusEl.innerText = "Speech recognition supported nahi hai.";
    return;
  }
  micBtn.classList.add("listening");
  micBtn.innerText = "SUN RAHA...";
  statusEl.innerText = "Boliye...";
  recognition.start();
});

async function executeVoiceIntent(userText) {
  const apiKey = apiKeyInput.value.trim();
  const prompt = `
    You are an A-Z Android phone automation AI. Convert the user's Hindi/Hinglish voice command into a strict JSON object.
    Supported actions:
    1. "call" -> {"action": "call", "contact": "name_or_empty", "number": "digits_or_empty"}
    2. "whatsapp" -> {"action": "whatsapp", "contact": "name_or_empty", "phone": "digits_with_91_or_empty", "message": "text"}
    3. "sms" -> {"action": "sms", "contact": "name_or_empty", "phone": "digits_or_empty", "message": "text"}
    4. "gmail" -> {"action": "gmail", "to": "email", "subject": "sub", "body": "text"}
    5. "open_app" -> {"action": "open_app", "app_name": "whatsapp/instagram/youtube/chrome/camera/settings/maps/spotify"}
    6. "click_text" -> {"action": "click_text", "text": "visible_button_text"}
    7. "type_text" -> {"action": "type_text", "text": "text_to_type_in_active_box"}
    8. "scroll" -> {"action": "scroll", "direction": "down_or_up"}
    9. "global_action" -> {"action": "global_action", "type": "back/home/recents/notifications"}
    10. "flashlight" -> {"action": "flashlight", "state": "on_or_off"}
    11. "toggle_desktop_sync" -> {"action": "toggle_desktop_sync", "enabled": true_or_false}

    Return ONLY valid raw JSON. No markdown.
  `;

  try {
    const res = await fetch(
      `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${apiKey}`,
      {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          contents: [{ parts: [{ text: `${prompt}

User Command: ${userText}` }] }]
        })
      }
    );

    const data = await res.json();
    const raw = data.candidates[0].content.parts[0].text.replace(/```json|```/g, "").trim();
    const cmd = JSON.parse(raw);

    addLog(`AI Intent: ${JSON.stringify(cmd)}`);
    statusEl.innerText = `Executing: ${cmd.action}`;

    if (cmd.action === "toggle_desktop_sync") {
      gmailSyncToggle.checked = !!cmd.enabled;
      saveAndPushSyncConfig();
      return;
    }

    if (window.Capacitor?.Plugins?.AssistantPlugin) {
      await window.Capacitor.Plugins.AssistantPlugin.executeCommand(cmd);
    }
  } catch (e) {
    statusEl.innerText = "AI Error: " + e.message;
    addLog("Error: " + e.message);
  }
}
