let exploreCache = [];
let pendingAccounts = [];

function showAuthView(view) {
    document.getElementById("loginView").style.display = view === "login" ? "block" : "none";
    document.getElementById("ownerView").style.display = view === "owner" ? "block" : "none";
    document.getElementById("residentView").style.display = view === "resident" ? "block" : "none";
    document.getElementById("msgBox").style.display = "none";
}

function showMsg(text, isSuccess) {
    const box = document.getElementById("msgBox");
    box.innerText = text;
    box.className = isSuccess ? "msg-box msg-success" : "msg-box msg-error";
    box.style.display = "block";
}

function closeModal(id) {
    document.getElementById(id).style.display = "none";
}

// GPS DETECTION + AUTO-FILL CITY & AREA
async function fillAddressFromCoords(lat, lng) {
    const badge = document.getElementById("gpsStatusBadge");
    document.getElementById("ownerLat").value = lat.toFixed(6);
    document.getElementById("ownerLng").value = lng.toFixed(6);

    try {
        const res = await fetch(`https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${lat}&lon=${lng}`);
        if (res.ok) {
            const data = await res.json();
            const addr = data.address || {};
            const area = addr.suburb || addr.neighbourhood || addr.residential || addr.village || addr.town || addr.city_district || addr.road || "";
            const city = addr.city || addr.state_district || addr.county || addr.state || "";
            if (city) document.getElementById("ownerCity").value = city;
            if (area) document.getElementById("ownerArea").value = area;
            badge.style.color = "#15803d";
            badge.innerText = `✅ Detected: ${area || 'Area'}, ${city || 'City'}`;
            return;
        }
    } catch (e) {}

    try {
        const res2 = await fetch(`https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=${lat}&longitude=${lng}&localityLanguage=en`);
        if (res2.ok) {
            const d2 = await res2.json();
            const city = d2.city || d2.principalSubdivision || "";
            const area = d2.locality || "";
            if (city) document.getElementById("ownerCity").value = city;
            if (area) document.getElementById("ownerArea").value = area;
            badge.style.color = "#15803d";
            badge.innerText = `✅ Detected: ${area}, ${city}`;
            return;
        }
    } catch (e) {}

    badge.style.color = "#15803d";
    badge.innerText = `✅ GPS Captured (${lat.toFixed(4)}, ${lng.toFixed(4)})`;
}

function detectOwnerGps() {
    const badge = document.getElementById("gpsStatusBadge");
    if (!navigator.geolocation) {
        badge.style.color = "#dc2626";
        badge.innerText = "GPS is not supported by this browser.";
        return;
    }
    badge.style.color = "#2563eb";
    badge.innerText = "Detecting location...";

    navigator.geolocation.getCurrentPosition(
        (pos) => fillAddressFromCoords(pos.coords.latitude, pos.coords.longitude),
        async () => {
            try {
                const res = await fetch("https://api.bigdatacloud.net/data/reverse-geocode-client?localityLanguage=en");
                if (res.ok) {
                    const d = await res.json();
                    if (d.city) document.getElementById("ownerCity").value = d.city;
                    if (d.locality) document.getElementById("ownerArea").value = d.locality;
                    if (d.latitude) document.getElementById("ownerLat").value = Number(d.latitude).toFixed(6);
                    if (d.longitude) document.getElementById("ownerLng").value = Number(d.longitude).toFixed(6);
                    badge.style.color = "#b45309";
                    badge.innerText = `Approx location filled: ${d.locality || ''}, ${d.city || ''}`;
                    return;
                }
            } catch (e) {}
            badge.style.color = "#dc2626";
            badge.innerText = "Location blocked. Please enter City & Area.";
        },
        { enableHighAccuracy: true, timeout: 10000 }
    );
}

// 1. OWNER SIGNUP
document.getElementById("ownerForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const payload = {
        propertyType: document.getElementById("ownerPropType").value,
        ownerName: document.getElementById("ownerName").value,
        propertyName: document.getElementById("ownerPropName").value,
        city: document.getElementById("ownerCity").value,
        area: document.getElementById("ownerArea").value,
        latitude: document.getElementById("ownerLat").value,
        longitude: document.getElementById("ownerLng").value,
        phone: document.getElementById("ownerPhone").value,
        email: document.getElementById("ownerEmail").value,
        password: document.getElementById("ownerPassword").value
    };

    try {
        const res = await fetch("/api/auth/owner-signup", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
        const data = await res.json();
        if (res.ok) {
            showMsg(data.message + " You can now sign in.", true);
            document.getElementById("ownerForm").reset();
            document.getElementById("gpsStatusBadge").innerText = "Optional GPS";
            document.getElementById("gpsStatusBadge").style.color = "#64748b";
            setTimeout(() => showAuthView("login"), 1400);
        } else {
            showMsg(data.error || "Signup failed!", false);
        }
    } catch (err) {
        showMsg("Server connection error! Please ensure the backend server is running.", false);
    }
});

// 2. RESIDENT / HOTEL GUEST ACTIVATION
document.getElementById("hostelerForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const payload = {
        hostelUniqueId: document.getElementById("studHostelId").value,
        email: document.getElementById("studEmail").value,
        password: document.getElementById("studPassword").value
    };

    try {
        const res = await fetch("/api/auth/resident-signup", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
        const data = await res.json();
        if (res.ok) {
            showMsg(data.message, true);
            document.getElementById("hostelerForm").reset();
            setTimeout(() => showAuthView("login"), 1400);
        } else {
            showMsg(data.error || "Activation failed!", false);
        }
    } catch (err) {
        showMsg("Server connection error! Please ensure the backend server is running.", false);
    }
});

// 3. SMART EMAIL + PASSWORD SIGN IN
document.getElementById("loginForm").addEventListener("submit", async (e) => {
    e.preventDefault();
    const payload = {
        email: document.getElementById("loginEmail").value,
        password: document.getElementById("loginPassword").value
    };

    try {
        const res = await fetch("/api/auth/login", {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(payload)
        });
        const data = await res.json();
        if (res.ok) {
            if (data.multipleAccounts && data.accounts) {
                openAccountPicker(data.accounts);
            } else {
                redirectUser(data);
            }
        } else {
            showMsg(data.error || "Invalid email or password!", false);
        }
    } catch (err) {
        showMsg("Server connection error! Please ensure the backend server is running.", false);
    }
});

function openAccountPicker(accounts) {
    pendingAccounts = accounts;
    const icons = { HOSTEL: "🏨", PG: "🏠", COLIVING: "✨", HOTEL: "🛎️" };
    document.getElementById("accountPickerList").innerHTML = accounts.map((acc, idx) => `
        <button type="button" class="picker-item" onclick="selectAccount(${idx})">
            <div>
                <strong style="font-size:15px;">${icons[acc.propertyType] || '🏢'} ${acc.propertyName || acc.propertyType}</strong><br>
                <small style="color:#64748b;">${acc.propertyType} • ${acc.role.replace("_", " ")}</small>
            </div>
            <span style="color:#2563eb; font-weight:700; font-size:16px;">→</span>
        </button>
    `).join("");
    document.getElementById("accountPickerModal").style.display = "flex";
}

function selectAccount(index) {
    closeModal("accountPickerModal");
    redirectUser(pendingAccounts[index]);
}

function redirectUser(data) {
    localStorage.setItem("stayflowUser", JSON.stringify(data));
    if (data.role === "OWNER") {
        const routes = {
            HOSTEL: "owner-dashboard.html",
            PG: "pg-owner-dashboard.html",
            COLIVING: "coliving-owner-dashboard.html",
            HOTEL: "hotel-owner-dashboard.html"
        };
        const target = routes[data.propertyType] || "owner-dashboard.html";
        showMsg(`Welcome! Opening ${data.propertyName || data.propertyType}...`, true);
        setTimeout(() => { window.location.href = target; }, 450);
    } else {
        const residentRoutes = {
            HOSTELER: "hosteler-dashboard.html",
            PG_RESIDENT: "pg-resident-dashboard.html",
            COLIVING_RESIDENT: "coliving-resident-dashboard.html",
            HOTEL_GUEST: "hotel-guest-dashboard.html"
        };
        const target = residentRoutes[data.role];
        if (target) {
            showMsg("Welcome! Opening your portal...", true);
            setTimeout(() => { window.location.href = target; }, 450);
        }
    }
}

// 4. EXPLORE STAYS BY LOCATION & LIVE MAP
function openExploreModal() {
    document.getElementById("exploreModal").style.display = "flex";
    searchExploreStays();
}

async function searchExploreStays() {
    const q = document.getElementById("exploreSearch").value;
    const type = document.getElementById("exploreType").value;
    const res = await fetch(`/api/portal/explore?query=${encodeURIComponent(q)}&type=${type}`);
    exploreCache = await res.json();
    renderExploreCards();
}

function calcDistanceKm(lat1, lon1, lat2, lon2) {
    const R = 6371;
    const dLat = (lat2 - lat1) * Math.PI / 180;
    const dLon = (lon2 - lon1) * Math.PI / 180;
    const a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
        Math.cos(lat1 * Math.PI / 180) * Math.cos(lat2 * Math.PI / 180) *
        Math.sin(dLon / 2) * Math.sin(dLon / 2);
    return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

function sortByNearestGps() {
    if (!navigator.geolocation) {
        alert("GPS is not supported by your browser.");
        return;
    }
    navigator.geolocation.getCurrentPosition(
        (pos) => {
            const uLat = pos.coords.latitude;
            const uLng = pos.coords.longitude;
            exploreCache.forEach(p => {
                p.distanceKm = (p.latitude && p.longitude)
                    ? calcDistanceKm(uLat, uLng, p.latitude, p.longitude)
                    : 99999;
            });
            exploreCache.sort((a, b) => a.distanceKm - b.distanceKm);
            renderExploreCards();
        },
        () => alert("Please allow location permission to sort by nearest properties.")
    );
}

function renderExploreCards() {
    const grid = document.getElementById("exploreGrid");
    if (exploreCache.length === 0) {
        grid.innerHTML = `<p style="color:#64748b; grid-column:1/-1; text-align:center; padding:24px;">No properties found for this location.</p>`;
        return;
    }
    grid.innerHTML = exploreCache.map(p => {
        const distHtml = (p.distanceKm !== undefined && p.distanceKm < 9000)
            ? `<span class="dist-badge">📏 ${p.distanceKm.toFixed(1)} km away</span>`
            : "";
        const priceText = p.startingPrice > 0
            ? `From ₹${p.startingPrice}${p.propertyType === 'HOTEL' ? '/night' : '/mo'}`
            : "Contact for pricing";

        return `
        <div class="stay-card">
            <div>
                <div class="stay-card-top">
                    <strong style="font-size:15px;">${p.propertyName}</strong>
                    <span class="type-pill">${p.propertyType}</span>
                </div>
                <div style="font-size:12.5px; color:#475569; margin:6px 0;">
                    📍 ${p.area || ''}, ${p.city || ''} ${distHtml}
                </div>
                <div style="margin:8px 0;">
                    <span class="avail-badge">🟢 ${p.availableUnits} ${p.unitLabel}</span>
                </div>
                <div style="font-size:12.5px; color:#334155;">
                    💰 <strong>${priceText}</strong><br>
                    📞 ${p.phone || 'N/A'} (${p.ownerName})
                </div>
            </div>
            <button class="btn-map" onclick="openMapModal(${p.id})">🗺️ View Map & Directions</button>
        </div>`;
    }).join("");
}

function openMapModal(propId) {
    const p = exploreCache.find(x => x.id === propId);
    if (!p) return;
    const query = (p.latitude && p.longitude)
        ? `${p.latitude},${p.longitude}`
        : encodeURIComponent(`${p.propertyName}, ${p.area || ''}, ${p.city || p.address || 'Hyderabad'}`);

    document.getElementById("mapPropTitle").innerText = p.propertyName;
    document.getElementById("mapPropAddress").innerText = `📍 ${p.area || ''}, ${p.city || ''} (${p.address || ''})`;
    document.getElementById("googleMapFrame").src = `https://maps.google.com/maps?q=${query}&z=15&output=embed`;
    document.getElementById("googleMapExtLink").href = `https://www.google.com/maps/search/?api=1&query=${query}`;
    document.getElementById("mapModal").style.display = "flex";
}