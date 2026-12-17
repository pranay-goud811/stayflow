(() => {
    const sfUser = JSON.parse(localStorage.getItem("stayflowUser"));
    if (!sfUser) return;

    document.addEventListener("DOMContentLoaded", () => {
        initLocationSettingsCard();
        initHotelChatbot();
    });

    // ================= 1. OWNER SETTINGS: CITY, AREA & GPS UPDATE =================
    async function initLocationSettingsCard() {
        const settingsView = document.getElementById("view-settings");
        if (!settingsView || sfUser.role !== "OWNER") return;

        const card = document.createElement("div");
        card.className = "card";
        card.style.maxWidth = "580px";
        card.style.marginTop = "16px";
        card.innerHTML = `
            <div class="card-header"><h3>📍 Property Location & GPS Map Pin</h3></div>
            <form id="addonLocationForm">
                <div class="form-grid-2">
                    <div class="form-group">
                        <label>City</label>
                        <input type="text" id="addonCity" placeholder="e.g., Hyderabad" required>
                    </div>
                    <div class="form-group">
                        <label>Area / Locality</label>
                        <input type="text" id="addonArea" placeholder="e.g., Madhapur" required>
                    </div>
                </div>
                <div class="gps-row">
                    <button type="button" id="addonGpsBtn" class="gps-btn">📍 Detect Current GPS Pin</button>
                    <span id="addonGpsStatus" class="gps-status">Optional GPS Tag</span>
                    <input type="hidden" id="addonLat">
                    <input type="hidden" id="addonLng">
                </div>
                <div style="display:flex; gap:10px; align-items:center; flex-wrap:wrap;">
                    <button type="submit" class="btn-primary-sm" style="padding:10px 18px;">💾 Save Location & GPS</button>
                    <a id="addonMapPreviewLink" target="_blank" class="btn-secondary" style="text-decoration:none; padding:9px 14px;">🗺️ Verify on Google Maps</a>
                </div>
            </form>
        `;
        settingsView.appendChild(card);

        // Load existing property location
        try {
            const res = await fetch(`/api/portal/property/${sfUser.propertyId}`);
            if (res.ok) {
                const prop = await res.json();
                document.getElementById("addonCity").value = prop.city || "";
                document.getElementById("addonArea").value = prop.area || "";
                if (prop.latitude && prop.longitude) {
                    document.getElementById("addonLat").value = prop.latitude;
                    document.getElementById("addonLng").value = prop.longitude;
                    document.getElementById("addonGpsStatus").innerText = `Saved Pin: ${Number(prop.latitude).toFixed(4)}, ${Number(prop.longitude).toFixed(4)}`;
                    document.getElementById("addonGpsStatus").style.color = "#15803d";
                }
                updateMapPreviewLink();
            }
        } catch (e) {}

        document.getElementById("addonCity").addEventListener("input", updateMapPreviewLink);
        document.getElementById("addonArea").addEventListener("input", updateMapPreviewLink);

        document.getElementById("addonGpsBtn").addEventListener("click", () => {
            const badge = document.getElementById("addonGpsStatus");
            if (!navigator.geolocation) {
                badge.style.color = "#dc2626";
                badge.innerText = "GPS is not supported by this browser.";
                return;
            }
            badge.style.color = "#2563eb";
            badge.innerText = "⏳ Detecting GPS & fetching City/Area...";

            navigator.geolocation.getCurrentPosition(
                async (pos) => {
                    const lat = pos.coords.latitude;
                    const lng = pos.coords.longitude;
                    document.getElementById("addonLat").value = lat.toFixed(6);
                    document.getElementById("addonLng").value = lng.toFixed(6);
                    try {
                        const r = await fetch(`https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${lat}&lon=${lng}`);
                        if (r.ok) {
                            const d = await r.json();
                            const a = d.address || {};
                            const area = a.suburb || a.neighbourhood || a.village || a.town || a.city_district || a.road || "";
                            const city = a.city || a.state_district || a.county || a.state || "";
                            if (city) document.getElementById("addonCity").value = city;
                            if (area) document.getElementById("addonArea").value = area;
                        }
                    } catch (err) {}
                    badge.style.color = "#15803d";
                    badge.innerText = `✅ GPS Pin Captured (${lat.toFixed(4)}, ${lng.toFixed(4)})`;
                    updateMapPreviewLink();
                },
                async () => {
                    try {
                        const r2 = await fetch("https://api.bigdatacloud.net/data/reverse-geocode-client?localityLanguage=en");
                        if (r2.ok) {
                            const d2 = await r2.json();
                            if (d2.city) document.getElementById("addonCity").value = d2.city;
                            if (d2.locality) document.getElementById("addonArea").value = d2.locality;
                            if (d2.latitude) document.getElementById("addonLat").value = Number(d2.latitude).toFixed(6);
                            if (d2.longitude) document.getElementById("addonLng").value = Number(d2.longitude).toFixed(6);
                            badge.style.color = "#b45309";
                            badge.innerText = "⚠️ Approximate location detected.";
                            updateMapPreviewLink();
                            return;
                        }
                    } catch (err) {}
                    badge.style.color = "#dc2626";
                    badge.innerText = "Location access blocked. Please enter City & Area manually.";
                },
                { enableHighAccuracy: true, timeout: 10000 }
            );
        });

        document.getElementById("addonLocationForm").addEventListener("submit", async (e) => {
            e.preventDefault();
            const payload = {
                city: document.getElementById("addonCity").value,
                area: document.getElementById("addonArea").value,
                latitude: document.getElementById("addonLat").value,
                longitude: document.getElementById("addonLng").value
            };
            const res = await fetch(`/api/portal/property/${sfUser.propertyId}`, {
                method: "PUT",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(payload)
            });
            if (res.ok) {
                const t = document.getElementById("toastBox");
                if (t) {
                    t.innerText = "Location & GPS Pin updated! 📍";
                    t.style.background = "#0f172a";
                    t.style.display = "block";
                    setTimeout(() => t.style.display = "none", 3000);
                }
            }
        });
    }

    function updateMapPreviewLink() {
        const lat = document.getElementById("addonLat").value;
        const lng = document.getElementById("addonLng").value;
        const city = document.getElementById("addonCity").value;
        const area = document.getElementById("addonArea").value;
        const q = (lat && lng) ? `${lat},${lng}` : encodeURIComponent(`${area}, ${city}`);
        document.getElementById("addonMapPreviewLink").href = `https://www.google.com/maps/search/?api=1&query=${q}`;
    }

    // ================= 2. FLOATING CHATBOT FOR HOTEL OWNER PAGES =================
    function initHotelChatbot() {
        if (sfUser.role !== "OWNER" || document.getElementById("chatbotWindow")) return;

        const fab = document.createElement("button");
        fab.className = "chatbot-fab";
        fab.innerText = "💬 StayFlow AI";

        const win = document.createElement("div");
        win.id = "chatbotWindow";
        win.className = "chatbot-window";
        win.style.display = "none";
        win.innerHTML = `
            <div class="chat-header">
                <span>🤖 StayFlow Hotel Assistant</span>
                <button id="addonChatClose" style="background:none;border:none;color:#fff;cursor:pointer;font-weight:700;">✖</button>
            </div>
            <div id="addonChatMessages" class="chat-body">
                <div class="chat-msg bot">Hi! 👋 Ask me about clean/dirty rooms, pending dues, or room service orders!</div>
                <div class="chat-chips">
                    <button type="button" data-q="clean rooms">🛎️ Room Status?</button>
                    <button type="button" data-q="pending dues">💰 Pending Dues?</button>
                    <button type="button" data-q="food orders">🍽️ Food Orders?</button>
                </div>
            </div>
            <div class="chat-input-row">
                <input type="text" id="addonChatInput" placeholder="Ask anything...">
                <button type="button" id="addonChatSend">Send</button>
            </div>
        `;

        document.body.appendChild(fab);
        document.body.appendChild(win);

        fab.addEventListener("click", () => {
            win.style.display = win.style.display === "none" ? "block" : "none";
        });
        document.getElementById("addonChatClose").addEventListener("click", () => {
            win.style.display = "none";
        });

        async function sendAddonChat(text) {
            const q = text.trim();
            if (!q) return;
            const box = document.getElementById("addonChatMessages");
            box.innerHTML += `<div class="chat-msg user">${q}</div>`;
            const res = await fetch(`/api/portal/chatbot?propertyId=${sfUser.propertyId}&query=${encodeURIComponent(q)}`);
            const d = await res.json();
            box.innerHTML += `<div class="chat-msg bot">${d.reply}</div>`;
            box.scrollTop = box.scrollHeight;
        }

        win.querySelectorAll(".chat-chips button").forEach(btn => {
            btn.addEventListener("click", () => sendAddonChat(btn.getAttribute("data-q")));
        });

        const input = document.getElementById("addonChatInput");
        document.getElementById("addonChatSend").addEventListener("click", () => {
            sendAddonChat(input.value);
            input.value = "";
        });
        input.addEventListener("keypress", (e) => {
            if (e.key === "Enter") {
                sendAddonChat(input.value);
                input.value = "";
            }
        });
    }
})();