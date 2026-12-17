const user = JSON.parse(localStorage.getItem("stayflowUser"));
if (!user || user.role !== "HOTEL_GUEST") {
    window.location.href = "index.html";
}

let guestData = {};
let foodCart = [];

document.addEventListener("DOMContentLoaded", () => {
    document.getElementById("sidebarHotelName").innerText = user.propertyName || "Hotel";
    document.getElementById("sidebarBookingId").innerText = user.hostelUniqueId || "HTL-ID";
    document.getElementById("userNameDisplay").innerText = user.fullName;
    document.getElementById("userAvatar").innerText = user.fullName.charAt(0).toUpperCase();
    document.getElementById("liveDate").innerText = new Date().toDateString();

    loadGuestPortal();
});

function logout() { localStorage.removeItem("stayflowUser"); window.location.href = "index.html"; }

function showToast(msg, isError = false) {
    const t = document.getElementById("toastBox");
    t.innerText = msg;
    t.style.background = isError ? "#dc2626" : "#0f172a";
    t.style.display = "block";
    setTimeout(() => t.style.display = "none", 3200);
}

function switchGuestView(view) {
    document.querySelectorAll(".view-section").forEach(v => v.classList.remove("active"));
    document.querySelectorAll(".nav-item").forEach(n => n.classList.remove("active"));
    document.getElementById("view-" + view).classList.add("active");
    document.querySelector(`.nav-item[data-view="${view}"]`).classList.add("active");
}

async function loadGuestPortal() {
    const res = await fetch(`/api/hotel/guest-dashboard/${user.hotelBookingId}`);
    guestData = await res.json();
    const { booking, room, property, menu, orders } = guestData;

    document.getElementById("userRoomDisplay").innerText = "Room " + booking.roomNumber;
    document.getElementById("guestBookingBadge").innerText = "Booking ID: " + booking.bookingUniqueId;
    document.getElementById("gRoomLabel").innerText = "Room " + booking.roomNumber;
    document.getElementById("gRoomType").innerText = booking.roomType + " Suite";
    document.getElementById("gStayStatus").innerText = booking.bookingStatus.replace("_", " ");
    document.getElementById("gStayDates").innerText = `${booking.checkInDate} → ${booking.checkOutDate}`;
    document.getElementById("gGrandTotal").innerText = "₹" + booking.grandTotal.toLocaleString();
    document.getElementById("gBillBreakdown").innerText = `Room: ₹${booking.roomRentTotal + booking.extraPersonCost} | Food: ₹${booking.foodOrdersTotal}`;
    document.getElementById("gPending").innerText = "₹" + booking.pendingAmount.toLocaleString();
    document.getElementById("gPaid").innerText = "Paid: ₹" + booking.paidAmount.toLocaleString();

    // Room Photo & Stay Details
    document.getElementById("gRoomPhotoBox").innerHTML = room && room.photoData
        ? `<img src="${room.photoData}" style="width:100%; max-height:190px; object-fit:cover; border-radius:10px;">`
        : "";

    document.getElementById("gStayDetailsBox").innerHTML = `
        <div>🏨 <strong>Hotel:</strong> ${property ? property.propertyName : ''} (${property ? property.address : ''})</div>
        <div>✨ <strong>Amenities:</strong> ${room ? room.amenities : 'Standard'}</div>
        <div>👥 <strong>Extra Persons:</strong> ${booking.extraPersons} (Charge: ₹${booking.extraPersonCost})</div>
        <div>📅 <strong>Check-In:</strong> ${booking.checkInDate} | <strong>Check-Out:</strong> ${booking.checkOutDate}</div>
        <div>💳 <strong>Payment Status:</strong> <span class="badge ${booking.paymentStatus === 'PAID' ? 'badge-ok' : 'badge-warn'}">${booking.paymentStatus}</span></div>
    `;

    // Recent Orders
    const ordBox = document.getElementById("gRecentOrdersList");
    ordBox.innerHTML = orders.length === 0
        ? `<div class="review-item">No room service food orders placed yet.</div>`
        : orders.map(o => `
            <div class="review-item">
                <div style="display:flex; justify-content:space-between;">
                    <strong>${o.orderNumber} — ₹${o.totalAmount}</strong>
                    <span class="badge ${o.orderStatus === 'DELIVERED' ? 'badge-ok' : 'badge-warn'}">${o.orderStatus}</span>
                </div>
                <div style="font-size:12px; color:#475569; margin-top:4px;">${o.itemsSummary}</div>
            </div>`).join("");

    // Restaurant Menu
    const mGrid = document.getElementById("guestMenuGrid");
    mGrid.innerHTML = menu.length === 0
        ? `<div class="review-item">Hotel restaurant menu has not been added yet.</div>`
        : menu.map(item => `
            <div class="review-item" style="display:flex; justify-content:space-between; align-items:center;">
                <div>
                    <strong>${item.itemName}</strong> <span class="badge badge-info">${item.category}</span><br>
                    <strong style="color:#2563eb;">₹${item.price}</strong>
                </div>
                <button class="btn-primary-sm" onclick="addToFoodCart(${item.id}, '${item.itemName.replace(/'/g, "\\'")}', ${item.price})">+ Add</button>
            </div>`).join("");

    renderConsolidatedBill();
    renderGuestQr();
}

function addToFoodCart(menuId, itemName, price) {
    const existing = foodCart.find(i => i.menuId === menuId);
    if (existing) existing.quantity++;
    else foodCart.push({ menuId, itemName, price, quantity: 1 });
    renderFoodCart();
}

function changeFoodQty(menuId, delta) {
    const item = foodCart.find(i => i.menuId === menuId);
    if (!item) return;
    item.quantity += delta;
    if (item.quantity <= 0) foodCart = foodCart.filter(i => i.menuId !== menuId);
    renderFoodCart();
}

function clearFoodCart() { foodCart = []; renderFoodCart(); }

function renderFoodCart() {
    const list = document.getElementById("foodCartList");
    if (foodCart.length === 0) {
        list.innerHTML = `<div class="review-item" style="text-align:center;">Select items from the menu to order to your room.</div>`;
        document.getElementById("foodCartTotal").innerText = "₹0.00";
        return;
    }
    let total = 0;
    list.innerHTML = foodCart.map(i => {
        total += i.price * i.quantity;
        return `
        <div class="review-item" style="display:flex; justify-content:space-between; align-items:center;">
            <div><strong>${i.itemName}</strong><br><small>₹${i.price} each</small></div>
            <div style="display:flex; align-items:center; gap:8px;">
                <button class="btn-secondary" onclick="changeFoodQty(${i.menuId}, -1)">-</button>
                <strong>${i.quantity}</strong>
                <button class="btn-secondary" onclick="changeFoodQty(${i.menuId}, 1)">+</button>
            </div>
        </div>`;
    }).join("");
    document.getElementById("foodCartTotal").innerText = "₹" + total.toFixed(2);
}

async function placeRoomServiceOrder() {
    if (foodCart.length === 0) { showToast("Please add at least one item to your tray.", true); return; }
    const payload = {
        propertyId: guestData.booking.propertyId,
        bookingId: guestData.booking.id,
        items: foodCart.map(i => ({ menuId: i.menuId, quantity: i.quantity }))
    };
    const res = await fetch("/api/hotel/orders", {
        method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload)
    });
    if (res.ok) {
        showToast("Room service order placed & added to your room bill! 🍽️");
        clearFoodCart();
        loadGuestPortal();
    } else {
        const d = await res.json();
        showToast(d.error || "Order failed!", true);
    }
}

function renderConsolidatedBill() {
    const { booking, orders, property } = guestData;
    document.getElementById("printableReceiptArea").innerHTML = `
        <div style="text-align:center; border-bottom:2px dashed #cbd5e1; padding-bottom:10px; margin-bottom:12px;">
            <h2 style="color:#1e3a8a;">${property ? property.propertyName : 'StayFlow Hotel'}</h2>
            <p>${property ? property.address : ''} | Ph: ${property ? property.phone : ''}</p>
            <h4 style="margin-top:6px;">CONSOLIDATED HOTEL TAX INVOICE</h4>
        </div>
        <div style="font-size:13px; line-height:1.7; margin-bottom:10px;">
            <div><strong>Booking ID:</strong> ${booking.bookingUniqueId} | <strong>Guest:</strong> ${booking.guestName}</div>
            <div><strong>Room:</strong> ${booking.roomNumber} (${booking.roomType}) | <strong>Stay:</strong> ${booking.checkInDate} to ${booking.checkOutDate}</div>
        </div>
        <table class="data-table">
            <thead><tr><th>Description</th><th>Amount (₹)</th></tr></thead>
            <tbody>
                <tr><td>Dynamic Room Rent (${booking.checkInDate} → ${booking.checkOutDate})</td><td>₹${booking.roomRentTotal}</td></tr>
                <tr><td>Extra Persons (${booking.extraPersons})</td><td>₹${booking.extraPersonCost}</td></tr>
                ${orders.map(o => `<tr><td>Room Service ${o.orderNumber}: ${o.itemsSummary}</td><td>₹${o.totalAmount}</td></tr>`).join("")}
            </tbody>
        </table>
        <div style="text-align:right; margin-top:12px; line-height:1.8; font-size:13.5px;">
            <div><strong>Grand Total: ₹${booking.grandTotal}</strong></div>
            <div style="color:#16a34a;">Paid (${booking.paymentMode}): ₹${booking.paidAmount}</div>
            <div style="color:#dc2626;"><strong>Pending Balance: ₹${booking.pendingAmount}</strong></div>
        </div>
    `;
}

function renderGuestQr() {
    const { booking, property } = guestData;
    const upi = (property && property.upiId) ? property.upiId : "stayflow@ybl";
    const name = encodeURIComponent(property ? property.propertyName : "StayFlow Hotel");
    const upiUrl = `upi://pay?pa=${upi}&pn=${name}&am=${booking.pendingAmount}&cu=INR`;

    document.getElementById("gQrAmountLabel").innerText = booking.pendingAmount > 0
        ? `Pending Bill: ₹${booking.pendingAmount}`
        : "✅ All dues cleared!";
    const qrDiv = document.getElementById("gQrCanvas");
    qrDiv.innerHTML = "";
    if (booking.pendingAmount > 0) {
        new QRCode(qrDiv, { text: upiUrl, width: 170, height: 170 });
        document.getElementById("gQrHint").innerText = `UPI ID: ${upi}`;
    }
}