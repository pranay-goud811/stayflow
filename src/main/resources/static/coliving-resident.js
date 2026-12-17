const user = JSON.parse(localStorage.getItem("stayflowUser"));
if (!user || user.role !== "COLIVING_RESIDENT") {
    window.location.href = "index.html";
}

let clPortalData = {};

document.addEventListener("DOMContentLoaded", () => {
    document.getElementById("sidebarClName").innerText = user.propertyName || "Co-Living";
    document.getElementById("sidebarClId").innerText = user.hostelUniqueId || "CL-ID";
    document.getElementById("userNameDisplay").innerText = user.fullName;
    document.getElementById("userAvatar").innerText = user.fullName.charAt(0).toUpperCase();
    document.getElementById("liveDate").innerText = new Date().toDateString();
    document.getElementById("amDate").value = new Date().toISOString().split("T")[0];

    loadClPortal();
});

function logout() { localStorage.removeItem("stayflowUser"); window.location.href = "index.html"; }

function showToast(msg, isError = false) {
    const t = document.getElementById("toastBox");
    t.innerText = msg;
    t.style.background = isError ? "#dc2626" : "#0f172a";
    t.style.display = "block";
    setTimeout(() => t.style.display = "none", 3200);
}

function switchClResView(view) {
    document.querySelectorAll(".view-section").forEach(v => v.classList.remove("active"));
    document.querySelectorAll(".nav-item").forEach(n => n.classList.remove("active"));
    document.getElementById("view-" + view).classList.add("active");
    document.querySelector(`.nav-item[data-view="${view}"]`).classList.add("active");
}

async function loadClPortal() {
    const res = await fetch(`/api/coliving/resident-dashboard/${user.colivingResidentId}`);
    clPortalData = await res.json();
    const { resident, property, room, roommates, fees, events, myBookings, myTickets, totalPending, totalPaid, redAlert, redAlertMsg } = clPortalData;

    document.getElementById("userRoomDisplay").innerText = "Room " + resident.roomNumber;
    document.getElementById("clUniqueBadge").innerText = "Co-Living ID: " + resident.colivingUniqueId;
    document.getElementById("clRoomLabel").innerText = "Room " + resident.roomNumber;
    document.getElementById("clFloorLabel").innerText = room ? room.floorName : "Co-Living Suite";
    document.getElementById("clMonthlyFee").innerText = "₹" + resident.monthlyFee;
    document.getElementById("clDeposit").innerText = "Security Deposit: ₹" + resident.securityDeposit;
    document.getElementById("clTotalPaid").innerText = "₹" + totalPaid.toLocaleString();
    document.getElementById("clTotalPending").innerText = "₹" + totalPending.toLocaleString();

    if (redAlert) {
        document.getElementById("redAlertBanner").style.display = "flex";
        document.getElementById("redAlertText").innerText = redAlertMsg;
    } else {
        document.getElementById("redAlertBanner").style.display = "none";
    }

    document.getElementById("clProfileBox").innerHTML = `
        <div>🏢 <strong>Property:</strong> ${property ? property.propertyName : ''} (${property ? property.address : ''})</div>
        <div>💼 <strong>Profession & Age:</strong> ${resident.profession}, ${resident.age} yrs</div>
        <div>✨ <strong>My Habits:</strong> <span class="badge badge-info">${resident.sleepSchedule}</span> <span class="badge badge-ok">${resident.dietPreference}</span> <span class="badge badge-info">${resident.smokingHabit}</span> <span class="badge badge-warn">${resident.personality}</span></div>
        <div>🌀 <strong>Fans:</strong> ${room ? room.workingFans + '/' + room.totalFans : '-'} | 💡 <strong>Lights:</strong> ${room ? room.workingLights + '/' + room.totalLights : '-'}</div>
        <div>📅 <strong>Joined:</strong> ${resident.joinDate}</div>
    `;

    const matesBox = document.getElementById("clRoommatesList");
    matesBox.innerHTML = roommates.length === 0
        ? `<div class="review-item">No other roommates currently assigned to your room.</div>`
        : roommates.map(m => `
            <div class="review-item">
                <div style="display:flex; justify-content:space-between; align-items:center;">
                    <strong>👤 ${m.fullName} (${m.age}y, ${m.profession})</strong>
                    <span class="badge badge-ok">${m.matchScore}% Lifestyle Match</span>
                </div>
                <small style="color:#475569;">📞 ${m.phone} | ${m.habits}</small>
            </div>
        `).join("");

    // My Amenity Bookings
    const bBody = document.getElementById("myBookingsBody");
    bBody.innerHTML = myBookings.length === 0
        ? `<tr><td colspan="5" style="text-align:center;color:#64748b;padding:20px;">No amenity slots booked yet.</td></tr>`
        : myBookings.map(b => `
        <tr>
            <td><strong>${b.amenityName}</strong></td>
            <td>${b.bookingDate}</td>
            <td>${b.timeSlot}</td>
            <td><span class="badge ${b.status === 'BOOKED' ? 'badge-ok' : 'badge-err'}">${b.status}</span></td>
            <td>${b.status === 'BOOKED' ? `<button class="btn-danger-sm" onclick="cancelAmenity(${b.id})">Cancel</button>` : '-'}</td>
        </tr>`).join("");

    // Community Events
    const evGrid = document.getElementById("clEventsGrid");
    evGrid.innerHTML = events.length === 0
        ? `<p style="color:#64748b;font-size:13px;">No upcoming community events right now.</p>`
        : events.map(ev => {
            const joined = ev.rsvpResidentIds && ev.rsvpResidentIds.includes("," + resident.id + ",");
            return `
            <div class="infra-card">
                <div class="card-header" style="margin-bottom:6px;">
                    <strong>🎉 ${ev.title}</strong>
                    <span class="badge badge-info">${ev.category}</span>
                </div>
                <p style="font-size:12px; color:#475569; margin-bottom:8px;">${ev.description || ''}</p>
                <div style="font-size:12px; line-height:1.6; margin-bottom:10px;">
                    📅 ${ev.eventDate} at ${ev.eventTime}<br>
                    📍 Venue: <strong>${ev.venue}</strong><br>
                    👥 Going: <strong>${ev.rsvpCount}</strong> ${ev.rsvpNames ? `(${ev.rsvpNames})` : ''}
                </div>
                <button class="btn-primary-sm" style="width:100%; background:${joined ? '#16a34a' : '#2563eb'}" ${joined ? 'disabled' : `onclick="joinEvent(${ev.id})"`}>
                    ${joined ? '✅ Joined / Going' : '🙋 Join Event (RSVP)'}
                </button>
            </div>`;
        }).join("");

    // My Maintenance Tickets
    const tList = document.getElementById("myTicketsList");
    tList.innerHTML = myTickets.length === 0
        ? `<div class="review-item">No maintenance tickets raised yet.</div>`
        : myTickets.map(t => {
            let badge = `<span class="badge badge-err">${t.status}</span>`;
            if (t.status === "RESOLVED") badge = `<span class="badge badge-ok">RESOLVED</span>`;
            else if (t.status === "IN_PROGRESS") badge = `<span class="badge badge-warn">IN PROGRESS</span>`;
            return `
            <div class="review-item">
                <div style="display:flex; justify-content:space-between;">
                    <strong>${t.ticketNumber} — ${t.category} (${t.priority})</strong>
                    ${badge}
                </div>
                <div style="margin-top:4px;">${t.description}</div>
                ${t.ownerRemark ? `<small style="color:#2563eb; display:block; margin-top:4px;">💬 Owner Note: ${t.ownerRemark}</small>` : ''}
            </div>`;
        }).join("");

    // My Fees
    const fBody = document.getElementById("clFeesBody");
    fBody.innerHTML = fees.length === 0
        ? `<tr><td colspan="10" style="text-align:center;color:#64748b;padding:22px;">No bills generated yet.</td></tr>`
        : fees.map(f => {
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
                <td>₹${f.paidAmount} (${f.paymentMode})</td>
                <td><strong style="color:#dc2626">₹${f.pendingAmount}</strong></td>
                <td>${f.dueDate || '-'}</td>
                <td>${badge}</td>
                <td>
                    ${canPay ? `<button class="btn-primary-sm" style="padding:4px 8px;font-size:11px;" onclick="openClQr(${f.id})">📱 UPI QR</button>` : ''}
                    ${f.paidAmount > 0 ? `<button class="btn-secondary" onclick="printClReceipt(${f.id})">🖨️ Receipt</button>` : ''}
                </td>
            </tr>`;
        }).join("");
}

async function bookAmenitySlot(e) {
    e.preventDefault();
    const payload = {
        propertyId: user.propertyId,
        amenityName: document.getElementById("amName").value,
        bookingDate: document.getElementById("amDate").value,
        timeSlot: document.getElementById("amSlot").value,
        residentId: clPortalData.resident.id,
        residentName: user.fullName,
        roomNumber: clPortalData.resident.roomNumber
    };
    const res = await fetch("/api/coliving/amenities", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) });
    const d = await res.json();
    if (res.ok) {
        showToast("Amenity time slot booked successfully! 🧺");
        loadClPortal();
    } else {
        showToast(d.error || "Slot unavailable!", true);
    }
}

async function cancelAmenity(id) {
    await fetch(`/api/coliving/amenities/${id}/cancel?propertyId=${user.propertyId}`, { method: "PATCH" });
    showToast("Booking cancelled.");
    loadClPortal();
}

async function joinEvent(eventId) {
    const res = await fetch(`/api/coliving/events/${eventId}/rsvp`, {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ propertyId: user.propertyId, residentId: clPortalData.resident.id, residentName: user.fullName })
    });
    const d = await res.json();
    if (res.ok) {
        showToast("RSVP confirmed! See you at the event! 🎉");
        loadClPortal();
    } else {
        showToast(d.error || "Already joined!", true);
    }
}

function fileToBase64(file) {
    return new Promise((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => resolve(reader.result);
        reader.onerror = reject;
        reader.readAsDataURL(file);
    });
}

async function submitTicket(e) {
    e.preventDefault();
    const file = document.getElementById("tkPhoto").files[0];
    const photoData = file ? await fileToBase64(file) : "";
    const payload = {
        propertyId: user.propertyId,
        residentId: clPortalData.resident.id,
        residentName: user.fullName,
        roomNumber: clPortalData.resident.roomNumber,
        category: document.getElementById("tkCategory").value,
        priority: document.getElementById("tkPriority").value,
        description: document.getElementById("tkDesc").value,
        photoName: file ? file.name : "",
        photoData: photoData
    };
    const res = await fetch("/api/coliving/tickets", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) });
    if (res.ok) {
        showToast("Maintenance ticket submitted! 🛠️");
        document.getElementById("ticketForm").reset();
        loadClPortal();
    }
}

function openClQr(feeId) {
    const f = clPortalData.fees.find(x => x.id === feeId);
    if (!f) return;
    const upi = (clPortalData.property && clPortalData.property.upiId) ? clPortalData.property.upiId : "stayflow@ybl";
    const name = encodeURIComponent(clPortalData.property ? clPortalData.property.propertyName : "StayFlow Co-Living");
    const upiUrl = `upi://pay?pa=${upi}&pn=${name}&am=${f.pendingAmount}&cu=INR`;

    document.getElementById("clQrInfo").innerText = `${f.monthLabel} — Pending: ₹${f.pendingAmount}`;
    const qrDiv = document.getElementById("clQrCanvas");
    qrDiv.innerHTML = "";
    new QRCode(qrDiv, { text: upiUrl, width: 170, height: 170 });
    document.getElementById("clQrHint").innerText = `UPI ID: ${upi}`;
    document.getElementById("clQrModal").style.display = "flex";
}

function printClReceipt(feeId) {
    const f = clPortalData.fees.find(x => x.id === feeId);
    const prop = clPortalData.property;
    const r = clPortalData.resident;
    document.getElementById("printableReceiptArea").innerHTML = `
        <div style="text-align:center; border-bottom:2px dashed #cbd5e1; padding-bottom:12px; margin-bottom:14px;">
            <h2 style="color:#1e3a8a;">${prop ? prop.propertyName : 'StayFlow Co-Living'}</h2>
            <p>${prop ? prop.address : ''} | Ph: ${prop ? prop.phone : ''}</p>
            <h4 style="margin-top:6px;">OFFICIAL CO-LIVING RENT RECEIPT</h4>
        </div>
        <div style="line-height:1.8; font-size:13.5px;">
            <div><strong>Receipt No:</strong> ${f.billNumber}</div>
            <div><strong>Resident Name:</strong> ${r.fullName} (ID: ${r.colivingUniqueId})</div>
            <div><strong>Room:</strong> ${r.roomNumber} | <strong>Month:</strong> ${f.monthLabel}</div>
            <hr style="margin:10px 0;">
            <div>Current Month Rent: ₹${f.currentMonthFee} | Previous Due: ₹${f.previousDue}</div>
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
function askQuickChat(q) { document.getElementById("chatInput").value = q; sendChat(); }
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