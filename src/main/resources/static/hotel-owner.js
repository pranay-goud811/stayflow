const user = JSON.parse(localStorage.getItem("stayflowUser"));
if (!user || user.role !== "OWNER") {
    window.location.href = "index.html";
}

let propertyData = {};
let allHotelRooms = [];
let availableRoomsCache = [];
let allBookings = [];
let allMenu = [];
let hkChart = null;

document.addEventListener("DOMContentLoaded", () => {
    document.getElementById("sidebarHotelName").innerText = user.propertyName || "My Hotel";
    document.getElementById("userNameDisplay").innerText = user.fullName;
    document.getElementById("userAvatar").innerText = user.fullName.charAt(0).toUpperCase();
    document.getElementById("liveDate").innerText = new Date().toDateString();

    const today = new Date();
    const tomorrow = new Date(Date.now() + 86400000);
    document.getElementById("searchInDate").value = today.toISOString().split("T")[0];
    document.getElementById("searchOutDate").value = tomorrow.toISOString().split("T")[0];

    loadSettings();
    loadHtlDashboard();
});

function logout() { localStorage.removeItem("stayflowUser"); window.location.href = "index.html"; }
function closeModal(id) { document.getElementById(id).style.display = "none"; }

function showToast(msg, isError = false) {
    const t = document.getElementById("toastBox");
    t.innerText = msg;
    t.style.background = isError ? "#dc2626" : "#0f172a";
    t.style.display = "block";
    setTimeout(() => t.style.display = "none", 3200);
}

function switchHtlView(view) {
    document.querySelectorAll(".view-section").forEach(v => v.classList.remove("active"));
    document.querySelectorAll(".nav-item").forEach(n => n.classList.remove("active"));
    document.getElementById("view-" + view).classList.add("active");
    document.querySelector(`.nav-item[data-view="${view}"]`).classList.add("active");

    const titles = {
        dashboard: "Hotel Operations & Live Housekeeping",
        booking: "Date-Based Availability & Dynamic Pricing",
        guests: "Guest Check-In / Out & Consolidated Bills",
        rooms: "Room Types, Photos & Dynamic Rates",
        food: "Restaurant Menu & Room Service Orders",
        settings: "Hotel Profile & UPI Settings"
    };
    document.getElementById("pageTitle").innerText = titles[view];

    if (view === "dashboard") loadHtlDashboard();
    if (view === "booking") searchAvailableRooms();
    if (view === "guests") loadBookings();
    if (view === "rooms") loadHotelRooms();
    if (view === "food") loadFoodAndOrders();
    if (view === "settings") loadSettings();
}

// ================= 1. DASHBOARD & COLOR-CODED HOUSEKEEPING =================
async function loadHtlDashboard() {
    const res = await fetch(`/api/hotel/owner-dashboard/${user.propertyId}`);
    const d = await res.json();

    document.getElementById("kpiClean").innerText = d.cleanCount;
    document.getElementById("kpiOccupied").innerText = d.occupiedCount;
    document.getElementById("kpiCheckedIn").innerText = `🔴 ${d.activeCheckedIn} Guests checked-in`;
    document.getElementById("kpiDirty").innerText = d.dirtyCount;
    document.getElementById("kpiCollected").innerText = `₹${d.totalCollected.toLocaleString()}`;
    document.getElementById("kpiPendingMeta").innerText = `₹${d.totalPending.toLocaleString()} Pending | ${d.pendingOrders} Food Orders`;

    const hkGrid = document.getElementById("housekeepingGrid");
    hkGrid.innerHTML = d.rooms.length === 0
        ? `<p style="color:#64748b;font-size:13px;">No hotel rooms added yet. Go to "Room Types & Pricing" to add rooms!</p>`
        : d.rooms.map(r => {
            let bg = "#f0fdf4", border = "#16a34a", pill = `<span class="badge badge-ok">🟢 CLEAN / READY</span>`;
            if (r.housekeepingStatus === "OCCUPIED") {
                bg = "#fef2f2"; border = "#dc2626"; pill = `<span class="badge badge-err">🔴 OCCUPIED</span>`;
            } else if (r.housekeepingStatus === "DIRTY") {
                bg = "#fefce8"; border = "#eab308"; pill = `<span class="badge badge-warn">🟡 NEEDS CLEANING</span>`;
            }
            return `
            <div style="background:${bg}; border:2px solid ${border}; border-radius:10px; padding:14px;">
                <div style="display:flex; justify-content:space-between; align-items:center; margin-bottom:6px;">
                    <strong>Room ${r.roomNumber} (${r.roomType})</strong>
                    ${pill}
                </div>
                <div style="font-size:12px; color:#475569; margin-bottom:8px;">Weekday: ₹${r.weekdayPrice} | Weekend: ₹${r.weekendPrice}</div>
                ${r.housekeepingStatus === "DIRTY"
                    ? `<button class="btn-primary-sm" style="width:100%; background:#16a34a;" onclick="setHousekeeping(${r.id}, 'CLEAN')">✨ Mark Clean (Ready)</button>`
                    : ''}
            </div>`;
        }).join("");

    document.getElementById("recentBookingsList").innerHTML = d.recentBookings.length === 0
        ? `<div class="review-item">No bookings yet.</div>`
        : d.recentBookings.map(b => `
            <div class="review-item">
                <strong>${b.bookingUniqueId} — ${b.guestName}</strong> (Room ${b.roomNumber})
                <span class="badge badge-info" style="float:right;">${b.bookingStatus}</span>
                <div style="font-size:12px; color:#475569;">${b.checkInDate} → ${b.checkOutDate} | Bill: ₹${b.grandTotal}</div>
            </div>`).join("");

    if (hkChart) hkChart.destroy();
    hkChart = new Chart(document.getElementById("hkChart"), {
        type: "doughnut",
        data: {
            labels: ["Clean / Ready", "Occupied", "Needs Cleaning"],
            datasets: [{ data: [d.cleanCount, d.occupiedCount, d.dirtyCount], backgroundColor: ["#16a34a", "#dc2626", "#eab308"] }]
        }
    });
}

async function setHousekeeping(roomId, status) {
    await fetch(`/api/hotel/rooms/${roomId}/housekeeping?propertyId=${user.propertyId}&status=${status}`, { method: "PATCH" });
    showToast("Housekeeping status updated to " + status + "!");
    loadHtlDashboard();
}

// ================= 2. ROOM TYPES, PHOTOS & PRICING =================
async function loadHotelRooms() {
    const res = await fetch(`/api/hotel/rooms?propertyId=${user.propertyId}`);
    allHotelRooms = await res.json();
    const grid = document.getElementById("hotelRoomsGrid");
    grid.innerHTML = allHotelRooms.length === 0
        ? `<p style="color:#64748b;font-size:13px;">No hotel rooms created yet. Click "+ Add Hotel Room".</p>`
        : allHotelRooms.map(r => `
        <div class="infra-card">
            ${r.photoData ? `<img src="${r.photoData}" style="width:100%; height:130px; object-fit:cover; border-radius:8px; margin-bottom:8px;">` : ''}
            <div class="card-header" style="margin-bottom:4px;">
                <strong>🚪 Room ${r.roomNumber} (${r.roomType})</strong>
                <span class="badge badge-info">${r.housekeepingStatus}</span>
            </div>
            <div style="font-size:12px; color:#475569; line-height:1.6;">
                Weekday: <strong>₹${r.weekdayPrice}/night</strong> | Weekend: <strong>₹${r.weekendPrice}/night</strong><br>
                Max Guests: ${r.maxGuests} | Extra Person: ₹${r.extraPersonCharge}/night<br>
                ✨ ${r.amenities}
            </div>
            <div style="margin-top:8px;">
                <button class="btn-secondary" onclick="openHtlRoomModal(${r.id})">Edit</button>
                <button class="btn-danger-sm" onclick="deleteHotelRoom(${r.id})">Delete</button>
            </div>
        </div>`).join("");
}

function openHtlRoomModal(id = null) {
    const r = id ? allHotelRooms.find(x => x.id === id) : null;
    document.getElementById("htlRoomModal").style.display = "flex";
    document.getElementById("htlRoomModalTitle").innerText = r ? "Edit Hotel Room" : "Add Hotel Room";
    document.getElementById("hrId").value = r ? r.id : "";
    document.getElementById("hrNumber").value = r ? r.roomNumber : "";
    document.getElementById("hrFloor").value = r ? r.floorName : "1st Floor";
    document.getElementById("hrType").value = r ? r.roomType : "Deluxe";
    document.getElementById("hrGuests").value = r ? r.maxGuests : 2;
    document.getElementById("hrWeekday").value = r ? r.weekdayPrice : 2500;
    document.getElementById("hrWeekend").value = r ? r.weekendPrice : 3500;
    document.getElementById("hrExtra").value = r ? r.extraPersonCharge : 600;
    document.getElementById("hrAmenities").value = r ? r.amenities : "AC, Wi-Fi, Smart TV, Breakfast";
}

function fileToBase64(file) {
    return new Promise((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => resolve(reader.result);
        reader.onerror = reject;
        reader.readAsDataURL(file);
    });
}

async function saveHtlRoom(e) {
    e.preventDefault();
    const id = document.getElementById("hrId").value;
    const file = document.getElementById("hrPhoto").files[0];
    const photoData = file ? await fileToBase64(file) : "";
    const payload = {
        roomNumber: document.getElementById("hrNumber").value,
        floorName: document.getElementById("hrFloor").value,
        roomType: document.getElementById("hrType").value,
        maxGuests: parseInt(document.getElementById("hrGuests").value),
        weekdayPrice: parseFloat(document.getElementById("hrWeekday").value),
        weekendPrice: parseFloat(document.getElementById("hrWeekend").value),
        extraPersonCharge: parseFloat(document.getElementById("hrExtra").value),
        amenities: document.getElementById("hrAmenities").value,
        photoName: file ? file.name : "",
        photoData: photoData,
        propertyId: user.propertyId
    };
    const res = await fetch(id ? `/api/hotel/rooms/${id}` : "/api/hotel/rooms", {
        method: id ? "PUT" : "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload)
    });
    if (res.ok) {
        showToast("Hotel room saved! 🛏️");
        document.getElementById("htlRoomForm").reset();
        closeModal("htlRoomModal");
        loadHotelRooms();
    }
}

async function deleteHotelRoom(id) {
    if (!confirm("Are you sure you want to delete this room?")) return;
    await fetch(`/api/hotel/rooms/${id}?propertyId=${user.propertyId}`, { method: "DELETE" });
    loadHotelRooms();
}

// ================= 3. DATE AVAILABILITY & BOOKING =================
async function searchAvailableRooms() {
    const checkIn = document.getElementById("searchInDate").value;
    const checkOut = document.getElementById("searchOutDate").value;
    const res = await fetch(`/api/hotel/available-rooms?propertyId=${user.propertyId}&checkIn=${checkIn}&checkOut=${checkOut}`);
    const data = await res.json();
    const grid = document.getElementById("availableRoomsGrid");

    if (!res.ok) {
        showToast(data.error || "Invalid dates!", true);
        grid.innerHTML = "";
        return;
    }

    availableRoomsCache = data;
    grid.innerHTML = data.length === 0
        ? `<p style="color:#dc2626; font-weight:600;">No rooms available for ${checkIn} to ${checkOut}.</p>`
        : data.map(item => {
            const r = item.room;
            return `
            <div class="infra-card">
                ${r.photoData ? `<img src="${r.photoData}" style="width:100%; height:130px; object-fit:cover; border-radius:8px; margin-bottom:8px;">` : ''}
                <div class="card-header" style="margin-bottom:4px;">
                    <strong>Room ${r.roomNumber} — ${r.roomType}</strong>
                    <span class="badge badge-ok">Available</span>
                </div>
                <div style="font-size:12px; color:#475569; line-height:1.6;">
                    ✨ ${r.amenities}<br>
                    📅 ${item.totalNights} Night(s): ${item.weekdayNights} Weekday + ${item.weekendNights} Weekend<br>
                    💰 Dynamic Room Total: <strong style="color:#2563eb; font-size:15px;">₹${item.calculatedRent}</strong>
                </div>
                <button class="btn-primary-sm" style="width:100%; margin-top:10px;" onclick="openBookModal(${r.id})">Book / Walk-In Check-In</button>
            </div>`;
        }).join("");
}

function openBookModal(roomId) {
    const item = availableRoomsCache.find(x => x.room.id === roomId);
    if (!item) return;
    const r = item.room;
    const inDate = document.getElementById("searchInDate").value;
    const outDate = document.getElementById("searchOutDate").value;

    document.getElementById("bkRoomId").value = r.id;
    document.getElementById("bkSummaryBanner").innerHTML =
        `<strong>Room ${r.roomNumber} (${r.roomType})</strong> | ${inDate} → ${outDate} (${item.totalNights} Nights)<br>` +
        `Dynamic Room Rent: <strong>₹${item.calculatedRent}</strong> | Extra Person: ₹${r.extraPersonCharge}/night`;
    document.getElementById("bookingModal").style.display = "flex";
}

async function submitBooking(e) {
    e.preventDefault();
    const file = document.getElementById("bkProof").files[0];
    const proofData = file ? await fileToBase64(file) : "";
    const payload = {
        propertyId: user.propertyId,
        roomId: document.getElementById("bkRoomId").value,
        checkInDate: document.getElementById("searchInDate").value,
        checkOutDate: document.getElementById("searchOutDate").value,
        guestName: document.getElementById("bkName").value,
        guestEmail: document.getElementById("bkEmail").value,
        guestPhone: document.getElementById("bkPhone").value,
        extraPersons: parseInt(document.getElementById("bkExtra").value) || 0,
        checkInNow: document.getElementById("bkCheckInNow").checked,
        idProofName: file ? file.name : "",
        idProofData: proofData
    };

    const res = await fetch("/api/hotel/bookings", {
        method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload)
    });
    const d = await res.json();
    if (res.ok) {
        alert(`🎉 Booking Confirmed!\n\nGuest Booking ID: ${d.bookingUniqueId}\nTotal Room Charges: ₹${d.grandTotal}\n(Share this ID with the guest to access the Hotel Guest Portal!)`);
        document.getElementById("bookingForm").reset();
        closeModal("bookingModal");
        searchAvailableRooms();
    } else {
        showToast(d.error || "Booking error!", true);
    }
}

// ================= 4. GUESTS, CHECK-IN/OUT & FINAL BILL =================
async function loadBookings() {
    const res = await fetch(`/api/hotel/bookings?propertyId=${user.propertyId}`);
    allBookings = await res.json();
    renderBookingsTable();
}

function renderBookingsTable() {
    const q = document.getElementById("guestSearch").value.toLowerCase();
    const filtered = allBookings.filter(b =>
        b.bookingUniqueId.toLowerCase().includes(q) || b.guestName.toLowerCase().includes(q) || b.roomNumber.toLowerCase().includes(q)
    );
    const tbody = document.getElementById("bookingsTableBody");
    tbody.innerHTML = filtered.length === 0
        ? `<tr><td colspan="8" style="text-align:center;color:#64748b;padding:24px;">No bookings found yet.</td></tr>`
        : filtered.map(b => {
            let stBadge = `<span class="badge badge-info">${b.bookingStatus}</span>`;
            if (b.bookingStatus === "CHECKED_IN") stBadge = `<span class="badge badge-ok">CHECKED IN</span>`;
            else if (b.bookingStatus === "CHECKED_OUT") stBadge = `<span class="badge badge-warn">CHECKED OUT</span>`;

            return `
            <tr>
                <td><span class="badge badge-info">${b.bookingUniqueId}</span></td>
                <td><strong>${b.guestName}</strong><br><small>${b.guestPhone} | ${b.guestEmail}</small></td>
                <td>Room <strong>${b.roomNumber}</strong><br><small>${b.roomType}</small></td>
                <td>${b.checkInDate} → ${b.checkOutDate}</td>
                <td>Room: ₹${b.roomRentTotal}<br>Extra: ₹${b.extraPersonCost} | Food: ₹${b.foodOrdersTotal}<br><strong>Total: ₹${b.grandTotal}</strong></td>
                <td>Paid: ₹${b.paidAmount}<br><strong style="color:#dc2626">Due: ₹${b.pendingAmount}</strong></td>
                <td>${stBadge}<br><small>${b.paymentStatus}</small></td>
                <td>
                    ${b.bookingStatus === 'BOOKED' ? `<button class="btn-primary-sm" style="padding:4px 7px;font-size:11px;background:#16a34a;" onclick="checkInGuest(${b.id})">Check-In</button>` : ''}
                    ${b.bookingStatus === 'CHECKED_IN' ? `<button class="btn-primary-sm" style="padding:4px 7px;font-size:11px;background:#eab308;color:#000;" onclick="checkOutGuest(${b.id})">Check-Out</button>` : ''}
                    <button class="btn-secondary" onclick="viewGuestProof(${b.id})">🪪 ID</button>
                    ${b.pendingAmount > 0 ? `<button class="btn-primary-sm" style="padding:4px 7px;font-size:11px;" onclick="openPayModal(${b.id})">💳 Pay</button>` : ''}
                    <button class="btn-secondary" onclick="viewHotelInvoice(${b.id})">🧾 Bill</button>
                </td>
            </tr>`;
        }).join("");
}

async function checkInGuest(id) {
    const res = await fetch(`/api/hotel/bookings/${id}/checkin?propertyId=${user.propertyId}`, { method: "PATCH" });
    const d = await res.json();
    showToast(d.message);
    loadBookings();
}

async function checkOutGuest(id) {
    if (!confirm("Check out this guest? The room will be marked NEEDS CLEANING (Yellow).")) return;
    const res = await fetch(`/api/hotel/bookings/${id}/checkout?propertyId=${user.propertyId}`, { method: "PATCH" });
    const d = await res.json();
    showToast(d.message);
    loadBookings();
}

async function viewGuestProof(id) {
    const res = await fetch(`/api/hotel/bookings/${id}/proof?propertyId=${user.propertyId}`);
    const d = await res.json();
    const viewer = !d.idProofData ? "<p>No ID proof uploaded.</p>" :
        (d.idProofData.startsWith("data:application/pdf")
            ? `<iframe src="${d.idProofData}" width="100%" height="300px"></iframe>`
            : `<img src="${d.idProofData}" style="max-width:100%; border-radius:8px;">`);
    document.getElementById("proofContent").innerHTML = `<p style="margin-bottom:10px;"><strong>${d.guestName}</strong> (${d.bookingUniqueId})</p>${viewer}`;
    document.getElementById("proofModal").style.display = "flex";
}

function openPayModal(id) {
    const b = allBookings.find(x => x.id === id);
    if (!b) return;
    document.getElementById("payBookingId").value = b.id;
    document.getElementById("payGuestLabel").innerText = `${b.guestName} (Room ${b.roomNumber}) — Due: ₹${b.pendingAmount}`;
    document.getElementById("payAmount").value = b.pendingAmount;
    document.getElementById("payModal").style.display = "flex";
    renderDynamicUpiQr();
}

function renderDynamicUpiQr() {
    const mode = document.getElementById("payMode").value;
    const box = document.getElementById("upiQrBox");
    if (mode !== "UPI") { box.style.display = "none"; return; }
    box.style.display = "block";
    const amt = document.getElementById("payAmount").value || 0;
    const upi = propertyData.upiId || "stayflow@ybl";
    const name = encodeURIComponent(propertyData.propertyName || "StayFlow Hotel");
    const upiUrl = `upi://pay?pa=${upi}&pn=${name}&am=${amt}&cu=INR`;

    const qrDiv = document.getElementById("upiQrCanvas");
    qrDiv.innerHTML = "";
    new QRCode(qrDiv, { text: upiUrl, width: 160, height: 160 });
    document.getElementById("upiIdHint").innerText = `UPI: ${upi} | Amount: ₹${amt}`;
}

async function submitHotelPayment() {
    const id = document.getElementById("payBookingId").value;
    const res = await fetch(`/api/hotel/bookings/${id}/pay`, {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ propertyId: user.propertyId, amount: parseFloat(document.getElementById("payAmount").value), paymentMode: document.getElementById("payMode").value })
    });
    if (res.ok) { showToast("Payment recorded! ✅"); closeModal("payModal"); loadBookings(); }
}

async function viewHotelInvoice(id) {
    const res = await fetch(`/api/hotel/bookings/${id}/invoice?propertyId=${user.propertyId}`);
    const { booking, orders, property } = await res.json();
    document.getElementById("printableReceiptArea").innerHTML = `
        <div style="text-align:center; border-bottom:2px dashed #cbd5e1; padding-bottom:10px; margin-bottom:12px;">
            <h2 style="color:#1e3a8a;">${property ? property.propertyName : 'StayFlow Hotel'}</h2>
            <p>${property ? property.address : ''} | Ph: ${property ? property.phone : ''}</p>
            <h4 style="margin-top:6px;">CONSOLIDATED HOTEL TAX INVOICE</h4>
        </div>
        <div style="font-size:13px; line-height:1.7; margin-bottom:10px;">
            <div><strong>Booking ID:</strong> ${booking.bookingUniqueId} | <strong>Guest:</strong> ${booking.guestName} (${booking.guestPhone})</div>
            <div><strong>Room:</strong> ${booking.roomNumber} (${booking.roomType}) | <strong>Stay:</strong> ${booking.checkInDate} → ${booking.checkOutDate}</div>
        </div>
        <table class="data-table">
            <thead><tr><th>Description</th><th>Amount (₹)</th></tr></thead>
            <tbody>
                <tr><td>Dynamic Room Rent (${booking.checkInDate} to ${booking.checkOutDate})</td><td>₹${booking.roomRentTotal}</td></tr>
                <tr><td>Extra Persons (${booking.extraPersons})</td><td>₹${booking.extraPersonCost}</td></tr>
                ${orders.map(o => `<tr><td>Room Service ${o.orderNumber}: ${o.itemsSummary}</td><td>₹${o.totalAmount}</td></tr>`).join("")}
            </tbody>
        </table>
        <div style="text-align:right; margin-top:12px; line-height:1.8; font-size:13.5px;">
            <div><strong>Grand Total: ₹${booking.grandTotal}</strong></div>
            <div style="color:#16a34a;">Paid (${booking.paymentMode}): ₹${booking.paidAmount}</div>
            <div style="color:#dc2626;"><strong>Pending Balance: ₹${booking.pendingAmount}</strong></div>
            <p style="text-align:center; margin-top:14px; color:#64748b;">Thank you for staying with us! Powered by StayFlow SaaS</p>
        </div>
    `;
    document.getElementById("invoiceModal").style.display = "flex";
}

// ================= 5. RESTAURANT MENU & ROOM SERVICE =================
async function loadFoodAndOrders() {
    const [mRes, oRes, bRes] = await Promise.all([
        fetch(`/api/hotel/menu?propertyId=${user.propertyId}`),
        fetch(`/api/hotel/orders?propertyId=${user.propertyId}`),
        fetch(`/api/hotel/bookings?propertyId=${user.propertyId}`)
    ]);
    allMenu = await mRes.json();
    const orders = await oRes.json();
    const bookings = await bRes.json();

    document.getElementById("menuTableBody").innerHTML = allMenu.length === 0
        ? `<tr><td colspan="4" style="text-align:center;color:#64748b;padding:18px;">No menu items added yet.</td></tr>`
        : allMenu.map(m => `
        <tr>
            <td><strong>${m.itemName}</strong></td><td>${m.category}</td><td>₹${m.price}</td>
            <td><button class="btn-danger-sm" onclick="deleteMenuItem(${m.id})">Del</button></td>
        </tr>`).join("");

    const checkedIn = bookings.filter(b => b.bookingStatus === "CHECKED_IN");
    document.getElementById("ordGuestSelect").innerHTML = checkedIn.length === 0
        ? `<option value="">No checked-in guests</option>`
        : checkedIn.map(b => `<option value="${b.id}">Room ${b.roomNumber} — ${b.guestName}</option>`).join("");

    document.getElementById("ordMenuSelect").innerHTML = allMenu.map(m => `<option value="${m.id}">${m.itemName} (₹${m.price})</option>`).join("");

    document.getElementById("ordersListBox").innerHTML = orders.length === 0
        ? `<div class="review-item">No room service orders yet.</div>`
        : orders.map(o => `
        <div class="review-item">
            <div style="display:flex; justify-content:space-between; align-items:center;">
                <strong>${o.orderNumber} — Room ${o.roomNumber} (${o.guestName})</strong>
                <span class="badge ${o.orderStatus === 'DELIVERED' ? 'badge-ok' : 'badge-warn'}">${o.orderStatus}</span>
            </div>
            <div style="font-size:12px; color:#475569; margin:4px 0;">${o.itemsSummary} | <strong>₹${o.totalAmount}</strong></div>
            ${o.orderStatus === 'PREPARING' ? `<button class="btn-primary-sm" style="padding:4px 8px; font-size:11px;" onclick="deliverOrder(${o.id})">✅ Mark Delivered</button>` : ''}
        </div>`).join("");
}

async function addMenuItem(e) {
    e.preventDefault();
    await fetch("/api/hotel/menu", {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ itemName: document.getElementById("mnName").value, category: document.getElementById("mnCategory").value, price: parseFloat(document.getElementById("mnPrice").value), propertyId: user.propertyId })
    });
    document.getElementById("menuForm").reset();
    showToast("Menu item added! 🍽️");
    loadFoodAndOrders();
}

async function deleteMenuItem(id) {
    await fetch(`/api/hotel/menu/${id}?propertyId=${user.propertyId}`, { method: "DELETE" });
    loadFoodAndOrders();
}

async function placeReceptionOrder() {
    const bookingId = document.getElementById("ordGuestSelect").value;
    const menuId = document.getElementById("ordMenuSelect").value;
    const qty = parseInt(document.getElementById("ordQty").value);
    if (!bookingId || !menuId) { showToast("Please ensure a guest is checked-in and menu item exists.", true); return; }

    const res = await fetch("/api/hotel/orders", {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ propertyId: user.propertyId, bookingId, items: [{ menuId, quantity: qty }] })
    });
    if (res.ok) { showToast("Order placed & added to room bill! 🛎️"); loadFoodAndOrders(); }
}

async function deliverOrder(id) {
    await fetch(`/api/hotel/orders/${id}/deliver?propertyId=${user.propertyId}`, { method: "PATCH" });
    showToast("Order marked delivered!");
    loadFoodAndOrders();
}

// ================= 6. SETTINGS =================
async function loadSettings() {
    const res = await fetch(`/api/portal/property/${user.propertyId}`);
    propertyData = await res.json();
    document.getElementById("setHtlName").value = propertyData.propertyName || "";
    document.getElementById("setPhone").value = propertyData.phone || "";
    document.getElementById("setAddress").value = propertyData.address || "";
    document.getElementById("setUpiId").value = propertyData.upiId || "";
}

async function saveSettings(e) {
    e.preventDefault();
    const res = await fetch(`/api/portal/property/${user.propertyId}`, {
        method: "PUT", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ propertyName: document.getElementById("setHtlName").value, phone: document.getElementById("setPhone").value, address: document.getElementById("setAddress").value, upiId: document.getElementById("setUpiId").value, dueDayOfMonth: 5 })
    });
    if (res.ok) {
        propertyData = await res.json();
        user.propertyName = propertyData.propertyName;
        localStorage.setItem("stayflowUser", JSON.stringify(user));
        document.getElementById("sidebarHotelName").innerText = propertyData.propertyName;
        showToast("Hotel settings saved! 💾");
    }
}