const user = JSON.parse(localStorage.getItem("stayflowUser"));
if (!user || user.role !== "PG_RESIDENT") {
    window.location.href = "index.html";
}

let pgPortalData = {};

document.addEventListener("DOMContentLoaded", () => {
    document.getElementById("sidebarPgName").innerText = user.propertyName || "My PG";
    document.getElementById("sidebarPgId").innerText = user.hostelUniqueId || "PG-ID";
    document.getElementById("userNameDisplay").innerText = user.fullName;
    document.getElementById("userAvatar").innerText = user.fullName.charAt(0).toUpperCase();
    document.getElementById("liveDate").innerText = new Date().toDateString();

    loadPgResidentPortal();
    loadMyPgReviews();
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

function switchPgResView(view) {
    document.querySelectorAll(".view-section").forEach(v => v.classList.remove("active"));
    document.querySelectorAll(".nav-item").forEach(n => n.classList.remove("active"));
    document.getElementById("view-" + view).classList.add("active");
    document.querySelector(`.nav-item[data-view="${view}"]`).classList.add("active");
}

async function loadPgResidentPortal() {
    const res = await fetch(`/api/pg/resident-dashboard/${user.pgResidentId}`);
    pgPortalData = await res.json();
    const { resident, property, room, roommates, todayMenu, fees, visitors, totalPending, totalPaid, redAlert, redAlertMsg } = pgPortalData;

    document.getElementById("userRoomDisplay").innerText = "Room " + (resident.roomNumber || "--");
    document.getElementById("pgUniqueBadge").innerText = "PG ID: " + resident.pgUniqueId;
    document.getElementById("resRoomLabel").innerText = "Room " + resident.roomNumber;
    document.getElementById("resSharingLabel").innerText = `${resident.sharingType} (${resident.workShift.replace("_", " ")})`;
    document.getElementById("resCycleFee").innerText = "₹" + resident.totalCycleFee;
    document.getElementById("resCycleMeta").innerText = `${resident.rentCycle === '15_DAYS' ? '15-Day Cycle' : 'Monthly'} • ${resident.withFood ? 'With Food' : 'Room Only'}`;
    document.getElementById("resDeposit").innerText = "₹" + resident.securityDeposit;
    document.getElementById("resAdvance").innerText = "Advance Paid: ₹" + resident.advancePaid;
    document.getElementById("resPending").innerText = "₹" + totalPending.toLocaleString();
    document.getElementById("resPaid").innerText = "Total Paid: ₹" + totalPaid.toLocaleString();

    if (redAlert) {
        document.getElementById("redAlertBanner").style.display = "flex";
        document.getElementById("redAlertText").innerText = redAlertMsg;
    } else {
        document.getElementById("redAlertBanner").style.display = "none";
    }

    document.getElementById("resRoomInfraBox").innerHTML = `
        <div>🏢 <strong>PG Name:</strong> ${property ? property.propertyName : ''} (${property ? property.address : ''})</div>
        <div>💼 <strong>Company & Shift:</strong> ${resident.companyName} (<span class="badge badge-info">${resident.workShift.replace("_", " ")}</span>)</div>
        <div>🚪 <strong>Room & Floor:</strong> Room ${resident.roomNumber} (${room ? room.floorName : ''}) — ${resident.sharingType}</div>
        <div>🌀 <strong>Fans:</strong> ${room ? room.workingFans + '/' + room.totalFans : '-'} | 💡 <strong>Lights:</strong> ${room ? room.workingLights + '/' + room.totalLights : '-'}</div>
        <div>📅 <strong>Joined Date:</strong> ${resident.joinDate}</div>
    `;

    const matesBox = document.getElementById("resRoommatesList");
    matesBox.innerHTML = roommates.length === 0
        ? `<div class="review-item">No other roommates are currently assigned to your room.</div>`
        : roommates.map(m => `
            <div class="review-item">
                <strong>👤 ${m.fullName}</strong> <span class="badge badge-info">${m.workShift.replace("_", " ")}</span><br>
                <small>💼 ${m.companyName} | 📞 ${m.phone}</small>
            </div>
        `).join("");

    // Food Optional Toggle
    if (!resident.withFood) {
        document.getElementById("foodOptedOutCard").style.display = "block";
        document.getElementById("messActiveGrid").style.display = "none";
    } else {
        document.getElementById("foodOptedOutCard").style.display = "none";
        document.getElementById("messActiveGrid").style.display = "grid";
        const messBox = document.getElementById("pgMessMenuBox");
        messBox.innerHTML = !todayMenu
            ? `<div class="review-item">Today's mess menu has not been updated yet.</div>`
            : `
                <div class="review-item"><strong>🌅 Breakfast:</strong> ${todayMenu.breakfast}</div>
                <div class="review-item"><strong>☀️ Lunch:</strong> ${todayMenu.lunch}</div>
                <div class="review-item"><strong>☕ Snacks:</strong> ${todayMenu.snacks}</div>
                <div class="review-item"><strong>🌙 Dinner:</strong> ${todayMenu.dinner}</div>
            `;
    }

    // Fees Table
    const fBody = document.getElementById("pgResFeesBody");
    fBody.innerHTML = fees.length === 0
        ? `<tr><td colspan="11" style="text-align:center;color:#64748b;padding:22px;">No rent bills generated yet.</td></tr>`
        : fees.map(f => {
            let badge = `<span class="badge badge-err">${f.status}</span>`;
            if (f.status === "PAID") badge = `<span class="badge badge-ok">PAID</span>`;
            else if (f.status === "PARTIAL") badge = `<span class="badge badge-warn">PARTIAL</span>`;
            else if (f.status === "CARRIED_FORWARD") badge = `<span class="badge badge-info">CARRIED FWD</span>`;
            const canPay = f.status === "PENDING" || f.status === "PARTIAL";
            return `
            <tr>
                <td><strong>${f.billNumber}</strong></td>
                <td>${f.cycleLabel}</td>
                <td>₹${f.roomRent}</td>
                <td>₹${f.foodCharge}</td>
                <td style="color:#dc2626">₹${f.previousDue}</td>
                <td><strong>₹${f.totalPayable}</strong></td>
                <td>₹${f.paidAmount} (${f.paymentMode})</td>
                <td><strong style="color:#dc2626">₹${f.pendingAmount}</strong></td>
                <td>${f.dueDate || '-'}</td>
                <td>${badge}</td>
                <td>
                    ${canPay ? `<button class="btn-primary-sm" style="padding:4px 8px;font-size:11px;" onclick="openPgQr(${f.id})">📱 UPI QR</button>` : ''}
                    ${f.paidAmount > 0 ? `<button class="btn-secondary" onclick="printPgReceipt(${f.id})">🖨️ Receipt</button>` : ''}
                </td>
            </tr>`;
        }).join("");

    // Visitors Table
    const vBody = document.getElementById("pgResVisitorsBody");
    vBody.innerHTML = visitors.length === 0
        ? `<tr><td colspan="7" style="text-align:center;color:#64748b;padding:22px;">No visitor entries logged yet.</td></tr>`
        : visitors.map(v => `
            <tr>
                <td><strong>${v.visitorName}</strong></td>
                <td>${v.visitorPhone}</td>
                <td>${v.purpose}</td>
                <td>${new Date(v.entryTime).toLocaleString()}</td>
                <td>${v.allowedUntil}</td>
                <td>${v.exitTime ? new Date(v.exitTime).toLocaleString() : '-'}</td>
                <td><span class="badge ${v.status === 'INSIDE' ? 'badge-warn' : 'badge-ok'}">${v.status}</span></td>
            </tr>
        `).join("");
}

async function submitPgFoodReview(e) {
    e.preventDefault();
    const payload = {
        mealType: document.getElementById("revMealType").value,
        rating: parseInt(document.getElementById("revRating").value),
        comment: document.getElementById("revComment").value,
        hostelerId: user.pgResidentId,
        hostelerName: user.fullName,
        roomNumber: pgPortalData.resident ? pgPortalData.resident.roomNumber : user.roomNumber,
        propertyId: user.propertyId
    };
    const res = await fetch("/api/ops/reviews", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) });
    if (res.ok) {
        showToast("Thank you! Your review has been sent to the PG Owner Dashboard. ⭐");
        document.getElementById("pgReviewForm").reset();
        loadMyPgReviews();
    }
}

async function loadMyPgReviews() {
    const res = await fetch(`/api/ops/reviews?propertyId=${user.propertyId}`);
    const d = await res.json();
    const mine = d.reviews.filter(r => r.hostelerId === user.pgResidentId);
    document.getElementById("pgMyReviewsList").innerHTML = mine.length === 0
        ? `<div class="review-item">No reviews submitted yet.</div>`
        : mine.map(r => `<div class="review-item"><strong>${r.reviewDate} (${r.mealType})</strong> ${"⭐".repeat(r.rating)}<br>"${r.comment}"</div>`).join("");
}

function openPgQr(feeId) {
    const f = pgPortalData.fees.find(x => x.id === feeId);
    if (!f) return;
    const upi = (pgPortalData.property && pgPortalData.property.upiId) ? pgPortalData.property.upiId : "stayflow@ybl";
    const name = encodeURIComponent(pgPortalData.property ? pgPortalData.property.propertyName : "StayFlow PG");
    const upiUrl = `upi://pay?pa=${upi}&pn=${name}&am=${f.pendingAmount}&cu=INR`;

    document.getElementById("pgQrInfo").innerText = `${f.cycleLabel} — Pending: ₹${f.pendingAmount}`;
    const qrDiv = document.getElementById("pgQrCanvas");
    qrDiv.innerHTML = "";
    new QRCode(qrDiv, { text: upiUrl, width: 170, height: 170 });
    document.getElementById("pgQrHint").innerText = `UPI ID: ${upi}`;
    document.getElementById("pgQrModal").style.display = "flex";
}

function printPgReceipt(feeId) {
    const f = pgPortalData.fees.find(x => x.id === feeId);
    const prop = pgPortalData.property;
    const r = pgPortalData.resident;
    document.getElementById("printableReceiptArea").innerHTML = `
        <div style="text-align:center; border-bottom:2px dashed #cbd5e1; padding-bottom:12px; margin-bottom:14px;">
            <h2 style="color:#1e3a8a;">${prop ? prop.propertyName : 'StayFlow PG'}</h2>
            <p>${prop ? prop.address : ''} | Ph: ${prop ? prop.phone : ''}</p>
            <h4 style="margin-top:6px;">OFFICIAL PG RENT RECEIPT</h4>
        </div>
        <div style="line-height:1.8; font-size:13.5px;">
            <div><strong>Receipt No:</strong> ${f.billNumber}</div>
            <div><strong>Resident Name:</strong> ${r.fullName} (ID: ${r.pgUniqueId})</div>
            <div><strong>Room:</strong> ${r.roomNumber} (${r.sharingType}) | <strong>Cycle:</strong> ${f.cycleLabel}</div>
            <hr style="margin:10px 0;">
            <div>Room Rent: ₹${f.roomRent} | Food Charge: ₹${f.foodCharge}</div>
            <div>Previous Due: ₹${f.previousDue} | Total Payable: ₹${f.totalPayable}</div>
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