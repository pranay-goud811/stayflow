const user = JSON.parse(localStorage.getItem("stayflowUser"));
if (!user || user.role !== "HOSTELER") {
    window.location.href = "index.html";
}

let portalData = {};

document.addEventListener("DOMContentLoaded", () => {
    document.getElementById("sidebarHostelName").innerText = user.propertyName || "Hostel";
    document.getElementById("sidebarHostelId").innerText = user.hostelUniqueId || "ID";
    document.getElementById("userNameDisplay").innerText = user.fullName;
    document.getElementById("userAvatar").innerText = user.fullName.charAt(0).toUpperCase();
    document.getElementById("liveDate").innerText = new Date().toDateString();

    loadHostelerPortal();
    loadMyReviews();
});

function logout() {
    localStorage.removeItem("stayflowUser");
    window.location.href = "index.html";
}

function showToast(msg) {
    const t = document.getElementById("toastBox");
    t.innerText = msg;
    t.style.display = "block";
    setTimeout(() => t.style.display = "none", 3000);
}

function switchHsView(view) {
    document.querySelectorAll(".view-section").forEach(v => v.classList.remove("active"));
    document.querySelectorAll(".nav-item").forEach(n => n.classList.remove("active"));
    document.getElementById("view-" + view).classList.add("active");
    document.querySelector(`.nav-item[data-view="${view}"]`).classList.add("active");
}

async function loadHostelerPortal() {
    const res = await fetch(`/api/portal/hosteler-dashboard/${user.hostelerId}`);
    portalData = await res.json();
    const { hosteler, property, room, roommates, todayMenu, fees, totalPending, totalPaid, redAlert, redAlertMsg } = portalData;

    document.getElementById("userRoomDisplay").innerText = "Room " + (hosteler.roomNumber || "--");
    document.getElementById("hsUniqueBadge").innerText = "Hostel ID: " + hosteler.hostelUniqueId;
    document.getElementById("hsRoomLabel").innerText = "Room " + (hosteler.roomNumber || "--");
    document.getElementById("hsMyFee").innerText = `₹${hosteler.monthlyFee} / month`;
    document.getElementById("hsTotalPaid").innerText = `₹${totalPaid.toLocaleString()}`;
    document.getElementById("hsTotalPending").innerText = `₹${totalPending.toLocaleString()}`;
    document.getElementById("hsMatesCount").innerText = roommates.length + " Mate(s)";

    if (redAlert) {
        document.getElementById("redAlertBanner").style.display = "flex";
        document.getElementById("redAlertText").innerText = redAlertMsg;
    } else {
        document.getElementById("redAlertBanner").style.display = "none";
    }

    document.getElementById("roomInfraBox").innerHTML = `
        <div>🏢 <strong>Hostel:</strong> ${property ? property.propertyName : ''} (${property ? property.address : ''})</div>
        <div>🚪 <strong>Room & Floor:</strong> Room ${hosteler.roomNumber} (${room ? room.floorName : ''})</div>
        <div>🛏️ <strong>Room Capacity:</strong> ${room ? room.occupiedBeds : 1} / ${room ? room.bedCapacity : 1} Beds Occupied</div>
        <div>🌀 <strong>Fans Working:</strong> ${room ? room.workingFans + '/' + room.totalFans : '-'} | 💡 <strong>Lights Working:</strong> ${room ? room.workingLights + '/' + room.totalLights : '-'}</div>
        <div>📅 <strong>Joined Date:</strong> ${hosteler.joinDate}</div>
        <div>👨‍👩‍👦 <strong>Parent Contact:</strong> ${hosteler.parentName} (${hosteler.parentPhone})</div>
    `;

    const matesBox = document.getElementById("roommatesList");
    matesBox.innerHTML = roommates.length === 0
        ? `<div class="review-item">No other roommates are currently assigned to your room.</div>`
        : roommates.map(m => `
            <div class="review-item">
                <strong>🎓 ${m.fullName}</strong> <span class="badge badge-info">${m.hostelUniqueId}</span><br>
                <small>📞 Mobile: ${m.phone}</small>
            </div>
        `).join("");

    const messBox = document.getElementById("messMenuBox");
    if (!todayMenu) {
        messBox.innerHTML = `<div class="review-item">Today's mess menu has not been updated by the hostel owner yet.</div>`;
    } else {
        messBox.innerHTML = `
            <div class="review-item"><strong>🌅 Breakfast (8:00 AM):</strong> ${todayMenu.breakfast}</div>
            <div class="review-item"><strong>☀️ Lunch (1:00 PM):</strong> ${todayMenu.lunch}</div>
            <div class="review-item"><strong>☕ Snacks (5:00 PM):</strong> ${todayMenu.snacks}</div>
            <div class="review-item"><strong>🌙 Dinner (8:00 PM):</strong> ${todayMenu.dinner}</div>
        `;
    }

    const tbody = document.getElementById("hsFeesTableBody");
    if (fees.length === 0) {
        tbody.innerHTML = `<tr><td colspan="11" style="text-align:center;color:#64748b;padding:22px;">No fee bills generated yet!</td></tr>`;
    } else {
        tbody.innerHTML = fees.map(f => {
            let badge = `<span class="badge badge-err">${f.status}</span>`;
            if (f.status === "PAID") badge = `<span class="badge badge-ok">PAID</span>`;
            else if (f.status === "PARTIAL") badge = `<span class="badge badge-warn">PARTIAL</span>`;
            else if (f.status === "CARRIED_FORWARD") badge = `<span class="badge badge-info">CARRIED FWD</span>`;

            const canPay = f.status === "PENDING" || f.status === "PARTIAL";
            return `
            <tr>
                <td><strong>${f.billNumber}</strong></td>
                <td>${f.monthLabel}</td>
                <td>₹${f.currentMonthFee}</td>
                <td style="color:#dc2626">₹${f.previousDue}</td>
                <td><strong>₹${f.totalPayable}</strong></td>
                <td style="color:#16a34a">₹${f.paidAmount}</td>
                <td>${f.paymentMode}</td>
                <td><strong style="color:#dc2626">₹${f.pendingAmount}</strong></td>
                <td>${f.dueDate || '-'}</td>
                <td>${badge}</td>
                <td>
                    ${canPay ? `<button class="btn-primary-sm" style="padding:4px 8px;font-size:11px;" onclick="openHostelerQr(${f.id})">📱 UPI QR</button>` : ''}
                    ${f.paidAmount > 0 ? `<button class="btn-secondary" onclick="printReceipt(${f.id})">🖨️ Receipt</button>` : ''}
                </td>
            </tr>`;
        }).join("");
    }
}

async function submitFoodReview(e) {
    e.preventDefault();
    const payload = {
        mealType: document.getElementById("revMealType").value,
        rating: parseInt(document.getElementById("revRating").value),
        comment: document.getElementById("revComment").value,
        hostelerId: user.hostelerId,
        hostelerName: user.fullName,
        roomNumber: portalData.hosteler ? portalData.hosteler.roomNumber : user.roomNumber,
        propertyId: user.propertyId
    };
    const res = await fetch("/api/ops/reviews", {
        method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload)
    });
    if (res.ok) {
        showToast("Thank you! Your review has been sent to the Owner Dashboard. ⭐");
        document.getElementById("reviewForm").reset();
        loadMyReviews();
    }
}

async function loadMyReviews() {
    const res = await fetch(`/api/ops/reviews?propertyId=${user.propertyId}`);
    const d = await res.json();
    const mine = d.reviews.filter(r => r.hostelerId === user.hostelerId);
    document.getElementById("myReviewsList").innerHTML = mine.length === 0
        ? `<div class="review-item">No reviews submitted yet.</div>`
        : mine.map(r => `<div class="review-item"><strong>${r.reviewDate} (${r.mealType})</strong> ${"⭐".repeat(r.rating)}<br>"${r.comment}"</div>`).join("");
}

function openHostelerQr(feeId) {
    const f = portalData.fees.find(x => x.id === feeId);
    if (!f) return;
    const upi = (portalData.property && portalData.property.upiId) ? portalData.property.upiId : "stayflow@ybl";
    const hName = encodeURIComponent(portalData.property ? portalData.property.propertyName : "StayFlow Hostel");
    const upiUrl = `upi://pay?pa=${upi}&pn=${hName}&am=${f.pendingAmount}&cu=INR`;

    document.getElementById("hsQrInfo").innerText = `${f.monthLabel} — Pending: ₹${f.pendingAmount}`;
    const qrDiv = document.getElementById("hsQrCanvas");
    qrDiv.innerHTML = "";
    new QRCode(qrDiv, { text: upiUrl, width: 170, height: 170 });
    document.getElementById("hsQrHint").innerText = `UPI ID: ${upi}`;
    document.getElementById("hsQrModal").style.display = "flex";
}

function printReceipt(feeId) {
    const f = portalData.fees.find(x => x.id === feeId);
    const prop = portalData.property;
    const hs = portalData.hosteler;
    document.getElementById("printableReceiptArea").innerHTML = `
        <div style="text-align:center; border-bottom:2px dashed #cbd5e1; padding-bottom:12px; margin-bottom:14px;">
            <h2 style="color:#1e3a8a;">${prop ? prop.propertyName : 'StayFlow Hostel'}</h2>
            <p>${prop ? prop.address : ''} | Ph: ${prop ? prop.phone : ''}</p>
            <h4 style="margin-top:6px;">OFFICIAL HOSTEL FEE RECEIPT</h4>
        </div>
        <div style="line-height:1.8; font-size:13.5px;">
            <div><strong>Receipt / Bill No:</strong> ${f.billNumber}</div>
            <div><strong>Student Name:</strong> ${hs.fullName} (ID: ${hs.hostelUniqueId})</div>
            <div><strong>Room No:</strong> ${hs.roomNumber} | <strong>Billing Month:</strong> ${f.monthLabel}</div>
            <hr style="margin:10px 0;">
            <div>Current Month Fee: ₹${f.currentMonthFee}</div>
            <div>Previous Due: ₹${f.previousDue}</div>
            <div>Total Payable: ₹${f.totalPayable}</div>
            <div><strong>Amount Paid: ₹${f.paidAmount}</strong> (Mode: ${f.paymentMode}, Date: ${f.paidDate || '-'})</div>
            <div style="color:#dc2626;"><strong>Balance Pending: ₹${f.pendingAmount}</strong></div>
            <p style="text-align:center; margin-top:16px; color:#64748b;">Powered by StayFlow SaaS</p>
        </div>
    `;
    document.getElementById("receiptModal").style.display = "flex";
}

function toggleChatbot() {
    const win = document.getElementById("chatbotWindow");
    win.style.display = win.style.display === "none" ? "block" : "none";
}

function askQuickChat(q) {
    document.getElementById("chatInput").value = q;
    sendChat();
}

async function sendChat() {
    const input = document.getElementById("chatInput");
    const q = input.value.trim();
    if (!q) return;
    const box = document.getElementById("chatMessages");
    box.innerHTML += `<div class="chat-msg user">${q}</div>`;
    input.value = "";
    const res = await fetch(`/api/portal/chatbot?propertyId=${user.propertyId}&query=${encodeURIComponent(q)}`);
    const d = await res.json();
    box.innerHTML += `<div class="chat-msg bot">${d.reply}</div>`;
    box.scrollTop = box.scrollHeight;
}