const user = JSON.parse(localStorage.getItem("stayflowUser"));
if (!user || user.role !== "OWNER") {
    window.location.href = "index.html";
}

let propertyData = {};
let allFloors = [];
let allRooms = [];
let allResidents = [];
let allPgFees = [];
let allWorkers = [];
let occChart = null;
let feeChart = null;

document.addEventListener("DOMContentLoaded", () => {
    document.getElementById("sidebarPgName").innerText = user.propertyName || "My PG";
    document.getElementById("userNameDisplay").innerText = user.fullName;
    document.getElementById("userAvatar").innerText = user.fullName.charAt(0).toUpperCase();
    document.getElementById("liveDate").innerText = new Date().toDateString();

    const todayStr = new Date().toISOString().split("T")[0];
    document.getElementById("attDate").value = todayStr;
    document.getElementById("messDate").value = todayStr;
    document.getElementById("pgJoinDate").value = todayStr;
    document.getElementById("genMonth").value = new Date().getMonth() + 1;

    loadSettings();
    loadPgDashboard();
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

function switchPgView(view) {
    document.querySelectorAll(".view-section").forEach(v => v.classList.remove("active"));
    document.querySelectorAll(".nav-item").forEach(n => n.classList.remove("active"));
    document.getElementById("view-" + view).classList.add("active");
    document.querySelector(`.nav-item[data-view="${view}"]`).classList.add("active");

    const titles = {
        dashboard: "PG Executive Overview",
        building: "Sharing Rooms & Infrastructure",
        residents: "PG Residents & Work Shift Management",
        fees: "Flexible Rent Billing, Deposits & Alerts",
        visitors: "Visitors & Gate Entry Log",
        workers: "Workers & Daily Attendance",
        mess: "Daily Mess Menu & Food Reviews",
        settings: "PG Profile & UPI Settings"
    };
    document.getElementById("pageTitle").innerText = titles[view];

    if (view === "dashboard") loadPgDashboard();
    if (view === "building") loadBuilding();
    if (view === "residents") { loadBuilding(); loadPgResidents(); }
    if (view === "fees") loadPgFees();
    if (view === "visitors") loadVisitorsView();
    if (view === "workers") loadWorkersAndAttendance();
    if (view === "mess") loadMessAndReviews();
    if (view === "settings") loadSettings();
}

// ================= 1. DASHBOARD =================
async function loadPgDashboard() {
    const m = document.getElementById("dashMonthFilter").value;
    const y = document.getElementById("dashYearFilter").value;
    const res = await fetch(`/api/pg/owner-dashboard/${user.propertyId}?month=${m}&year=${y}`);
    const d = await res.json();

    document.getElementById("kpiBeds").innerText = `${d.occupiedBeds} / ${d.totalBeds}`;
    document.getElementById("kpiBedsSub").innerText = `${d.vacantBeds} Vacant Beds (${d.totalRooms} Rooms)`;
    document.getElementById("kpiCollected").innerText = `₹${d.totalCollected.toLocaleString()}`;
    document.getElementById("kpiPaidCount").innerText = `${d.paidCount} Paid`;
    document.getElementById("kpiPending").innerText = `₹${d.totalPending.toLocaleString()}`;
    document.getElementById("kpiUnpaidCount").innerText = `${d.unpaidCount} Unpaid`;
    document.getElementById("kpiDeposits").innerText = `₹${d.totalDepositsHeld.toLocaleString()}`;
    document.getElementById("kpiShiftsMeta").innerText = `${d.dayShiftCount} Day | ${d.nightShiftCount} Night Shift`;

    document.getElementById("infraFansVal").innerText = `${d.workingFans}/${d.totalFans} Working`;
    document.getElementById("infraLightsVal").innerText = `${d.workingRoomLights}/${d.totalRoomLights} Working`;
    document.getElementById("infraCamerasVal").innerText = `${d.workingCameras}/${d.totalCameras} Active`;
    document.getElementById("kpiVisitorsInside").innerText = d.visitorsInside;
    document.getElementById("kpiFoodOpted").innerText = d.withFoodCount;

    document.getElementById("infraAlertsList").innerHTML = d.infraIssues.length === 0
        ? `<div class="review-item">✅ All Fans, Lights & Cameras are working properly!</div>`
        : d.infraIssues.map(msg => `<div class="alert-item">⚠️ ${msg}</div>`).join("");

    document.getElementById("pgFoodReviewsList").innerHTML = d.recentReviews.length === 0
        ? `<div class="review-item">No food reviews submitted yet.</div>`
        : d.recentReviews.map(r => `
            <div class="review-item">
                <strong>${r.hostelerName} (Room ${r.roomNumber})</strong> — ${r.mealType} <strong>${"⭐".repeat(r.rating)}</strong>
                <div style="margin-top:3px;">"${r.comment}"</div>
            </div>`).join("");

    if (occChart) occChart.destroy();
    occChart = new Chart(document.getElementById("occupancyChart"), {
        type: "doughnut",
        data: { labels: ["Occupied Beds", "Vacant Beds"], datasets: [{ data: [d.occupiedBeds, d.vacantBeds], backgroundColor: ["#2563eb", "#16a34a"] }] }
    });

    if (feeChart) feeChart.destroy();
    feeChart = new Chart(document.getElementById("feeChart"), {
        type: "bar",
        data: { labels: ["Collected (₹)", "Pending (₹)"], datasets: [{ data: [d.totalCollected, d.totalPending], backgroundColor: ["#16a34a", "#ef4444"], borderRadius: 6 }] },
        options: { plugins: { legend: { display: false } } }
    });
}

// ================= 2. SHARING ROOMS & INFRA =================
async function loadBuilding() {
    const [fRes, rRes] = await Promise.all([
        fetch(`/api/building/floors?propertyId=${user.propertyId}`),
        fetch(`/api/building/rooms?propertyId=${user.propertyId}`)
    ]);
    allFloors = await fRes.json();
    allRooms = await rRes.json();

    document.getElementById("floorsGrid").innerHTML = allFloors.length === 0
        ? `<p style="color:#64748b;font-size:13px;">No floors added yet. Click "+ Add Floor"!</p>`
        : allFloors.map(f => `
            <div class="infra-card">
                <div class="card-header" style="margin-bottom:8px;">
                    <strong>🏢 ${f.floorName}</strong>
                    <div><button class="btn-secondary" onclick="openFloorModal(${f.id})">Edit</button> <button class="btn-danger-sm" onclick="deleteFloor(${f.id})">Del</button></div>
                </div>
                <div style="font-size:12.5px; line-height:1.7;">💡 Floor Lights: <strong>${f.workingFloorLights}/${f.totalFloorLights}</strong> | 📹 Cameras: <strong>${f.workingCameras}/${f.totalCameras}</strong></div>
            </div>`).join("");

    document.getElementById("roomsGrid").innerHTML = allRooms.length === 0
        ? `<p style="color:#64748b;font-size:13px;">Add a floor first, then click "+ Add Sharing Room".</p>`
        : allRooms.map(r => {
            let beds = "";
            for (let i = 0; i < r.bedCapacity; i++) beds += i < r.occupiedBeds ? `<span class="bed-dot bed-occ">Occupied</span>` : `<span class="bed-dot bed-vac">Vacant</span>`;
            return `
            <div class="infra-card">
                <div class="card-header" style="margin-bottom:6px;">
                    <strong>🚪 Room ${r.roomNumber}</strong>
                    <span class="badge badge-info">${r.sharingType || 'Sharing'}</span>
                </div>
                <div style="font-size:12px; color:#475569;">Rent: <strong>₹${r.monthlyFee}/bed</strong> | Beds: <strong>${r.occupiedBeds}/${r.bedCapacity}</strong></div>
                <div class="bed-dots">${beds}</div>
                <div style="font-size:12px; display:flex; justify-content:space-between; align-items:center;">
                    <span>🌀 ${r.workingFans}/${r.totalFans} | 💡 ${r.workingLights}/${r.totalLights}</span>
                    <div><button class="btn-secondary" onclick="openRoomModal(${r.id})">Edit</button> <button class="btn-danger-sm" onclick="deleteRoom(${r.id})">Del</button></div>
                </div>
            </div>`;
        }).join("");
}

function openFloorModal(id = null) {
    const f = id ? allFloors.find(x => x.id === id) : null;
    document.getElementById("floorModal").style.display = "flex";
    document.getElementById("floorModalTitle").innerText = f ? "Edit Floor" : "Add Floor";
    document.getElementById("flId").value = f ? f.id : "";
    document.getElementById("flName").value = f ? f.floorName : "";
    document.getElementById("flTotalLights").value = f ? f.totalFloorLights : 4;
    document.getElementById("flWorkLights").value = f ? f.workingFloorLights : 4;
    document.getElementById("flTotalCams").value = f ? f.totalCameras : 2;
    document.getElementById("flWorkCams").value = f ? f.workingCameras : 2;
}

async function saveFloor(e) {
    e.preventDefault();
    const id = document.getElementById("flId").value;
    const payload = {
        floorName: document.getElementById("flName").value,
        totalFloorLights: parseInt(document.getElementById("flTotalLights").value),
        workingFloorLights: parseInt(document.getElementById("flWorkLights").value),
        totalCameras: parseInt(document.getElementById("flTotalCams").value),
        workingCameras: parseInt(document.getElementById("flWorkCams").value),
        propertyId: user.propertyId
    };
    const res = await fetch(id ? `/api/building/floors/${id}` : "/api/building/floors", {
        method: id ? "PUT" : "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload)
    });
    if (res.ok) { showToast("Floor saved! 🏢"); closeModal("floorModal"); loadBuilding(); }
}

async function deleteFloor(id) {
    if (!confirm("Are you sure you want to delete this floor?")) return;
    await fetch(`/api/building/floors/${id}?propertyId=${user.propertyId}`, { method: "DELETE" });
    loadBuilding();
}

function onSharingTypeChange() {
    const s = document.getElementById("rmSharing").value;
    if (s === "Single Sharing") { document.getElementById("rmCapacity").value = 1; document.getElementById("rmFee").value = 12000; }
    else if (s === "Double Sharing") { document.getElementById("rmCapacity").value = 2; document.getElementById("rmFee").value = 8000; }
    else { document.getElementById("rmCapacity").value = 3; document.getElementById("rmFee").value = 6000; }
}

function openRoomModal(id = null) {
    if (allFloors.length === 0) { showToast("Please add at least one floor first.", true); return; }
    const r = id ? allRooms.find(x => x.id === id) : null;
    document.getElementById("rmFloorId").innerHTML = allFloors.map(f => `<option value="${f.id}">${f.floorName}</option>`).join("");
    document.getElementById("roomModal").style.display = "flex";
    document.getElementById("roomModalTitle").innerText = r ? "Edit Sharing Room" : "Add PG Sharing Room";
    document.getElementById("rmId").value = r ? r.id : "";
    document.getElementById("rmNumber").value = r ? r.roomNumber : "";
    if (r) {
        document.getElementById("rmFloorId").value = r.floorId;
        document.getElementById("rmSharing").value = r.sharingType || "Triple Sharing";
    }
    document.getElementById("rmCapacity").value = r ? r.bedCapacity : 3;
    document.getElementById("rmFee").value = r ? r.monthlyFee : 6000;
    document.getElementById("rmTotalFans").value = r ? r.totalFans : 2;
    document.getElementById("rmWorkFans").value = r ? r.workingFans : 2;
    document.getElementById("rmTotalLights").value = r ? r.totalLights : 2;
    document.getElementById("rmWorkLights").value = r ? r.workingLights : 2;
}

async function saveRoom(e) {
    e.preventDefault();
    const id = document.getElementById("rmId").value;
    const payload = {
        roomNumber: document.getElementById("rmNumber").value,
        floorId: parseInt(document.getElementById("rmFloorId").value),
        sharingType: document.getElementById("rmSharing").value,
        bedCapacity: parseInt(document.getElementById("rmCapacity").value),
        monthlyFee: parseFloat(document.getElementById("rmFee").value),
        totalFans: parseInt(document.getElementById("rmTotalFans").value),
        workingFans: parseInt(document.getElementById("rmWorkFans").value),
        totalLights: parseInt(document.getElementById("rmTotalLights").value),
        workingLights: parseInt(document.getElementById("rmWorkLights").value),
        propertyId: user.propertyId
    };
    const res = await fetch(id ? `/api/building/rooms/${id}` : "/api/building/rooms", {
        method: id ? "PUT" : "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload)
    });
    if (res.ok) { showToast("Sharing room saved! 🚪"); closeModal("roomModal"); loadBuilding(); }
}

async function deleteRoom(id) {
    if (!confirm("Are you sure you want to delete this room?")) return;
    await fetch(`/api/building/rooms/${id}?propertyId=${user.propertyId}`, { method: "DELETE" });
    loadBuilding();
}

// ================= 3. PG RESIDENTS & SHIFT PROTECTION =================
async function loadPgResidents() {
    const res = await fetch(`/api/pg/residents?propertyId=${user.propertyId}`);
    allResidents = await res.json();
    renderPgResidentsTable();
}

function renderPgResidentsTable() {
    const q = document.getElementById("resSearch").value.toLowerCase();
    const filtered = allResidents.filter(r =>
        r.fullName.toLowerCase().includes(q) || r.pgUniqueId.toLowerCase().includes(q) ||
        (r.companyName && r.companyName.toLowerCase().includes(q)) ||
        (r.roomNumber && r.roomNumber.toLowerCase().includes(q))
    );
    const tbody = document.getElementById("pgResidentsBody");
    if (filtered.length === 0) {
        tbody.innerHTML = `<tr><td colspan="9" style="text-align:center;color:#64748b;padding:24px;">No PG residents yet. Click "+ Admit PG Resident"!</td></tr>`;
        return;
    }
    tbody.innerHTML = filtered.map(r => `
        <tr>
            <td><span class="badge badge-info">${r.pgUniqueId}</span></td>
            <td><strong>${r.fullName}</strong><br><small>${r.phone} | ${r.email}</small></td>
            <td>${r.companyName}<br><span class="badge ${r.workShift === 'NIGHT_SHIFT' ? 'badge-warn' : 'badge-ok'}">${r.workShift.replace("_", " ")}</span></td>
            <td>Room <strong>${r.roomNumber}</strong><br><small>${r.sharingType}</small></td>
            <td><strong>₹${r.totalCycleFee}</strong> (${r.rentCycle})<br><small>${r.withFood ? '🍽️ With Food' : '🛏️ Room Only'}</small></td>
            <td>Dep: ₹${r.securityDeposit}<br><small>Adv: ₹${r.advancePaid}</small></td>
            <td><button class="btn-secondary" onclick="viewPgProof(${r.id})">🪪 View ID</button></td>
            <td>${r.accountActivated ? '<span class="badge badge-ok">Activated ✅</span>' : '<span class="badge badge-warn">Pending</span>'}</td>
            <td>${r.status === 'ACTIVE' ? `<button class="btn-danger-sm" onclick="vacatePgResident(${r.id})">Vacate</button>` : '<span class="badge badge-err">VACATED</span>'}</td>
        </tr>
    `).join("");
}

async function openPgResidentModal() {
    if (allRooms.length === 0) await loadBuilding();
    const vacant = allRooms.filter(r => r.occupiedBeds < r.bedCapacity);
    if (vacant.length === 0) { showToast("No vacant beds available! Please add a sharing room first.", true); return; }
    document.getElementById("pgRoomId").innerHTML = vacant.map(r => `<option value="${r.id}" data-fee="${r.monthlyFee}">Room ${r.roomNumber} - ${r.sharingType} (${r.bedCapacity - r.occupiedBeds} free - ₹${r.monthlyFee})</option>`).join("");
    onPgRoomSelect();
    document.getElementById("pgResidentModal").style.display = "flex";
}

function onPgRoomSelect() {
    const sel = document.getElementById("pgRoomId");
    const opt = sel.options[sel.selectedIndex];
    if (opt) document.getElementById("pgBaseRent").value = opt.getAttribute("data-fee");
    checkRoomShiftMatch();
}

async function checkRoomShiftMatch() {
    const roomId = document.getElementById("pgRoomId").value;
    const shift = document.getElementById("pgShift").value;
    if (!roomId) return;
    const res = await fetch(`/api/pg/rooms/check-shift?propertyId=${user.propertyId}&roomId=${roomId}&workShift=${shift}`);
    const d = await res.json();
    const box = document.getElementById("shiftWarningBox");
    box.style.display = "block";
    if (d.conflict) {
        box.style.background = "#fee2e2"; box.style.color = "#991b1b"; box.innerText = "⚠️ " + d.warning;
    } else {
        box.style.background = "#dcfce7"; box.style.color = "#166534"; box.innerText = "✅ " + d.warning;
    }
}

function toggleFoodFeeInput() {
    const withFood = document.getElementById("pgWithFood").value === "true";
    const feeInput = document.getElementById("pgFoodFee");
    feeInput.disabled = !withFood;
    feeInput.value = withFood ? 2500 : 0;
}

function fileToBase64(file) {
    return new Promise((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => resolve(reader.result);
        reader.onerror = reject;
        reader.readAsDataURL(file);
    });
}

async function admitPgResident(e) {
    e.preventDefault();
    const file = document.getElementById("pgIdProof").files[0];
    const fileData = file ? await fileToBase64(file) : "";

    const payload = {
        propertyId: user.propertyId,
        roomId: document.getElementById("pgRoomId").value,
        fullName: document.getElementById("pgName").value,
        email: document.getElementById("pgEmail").value,
        phone: document.getElementById("pgPhone").value,
        companyName: document.getElementById("pgCompany").value,
        workShift: document.getElementById("pgShift").value,
        rentCycle: document.getElementById("pgCycle").value,
        withFood: document.getElementById("pgWithFood").value === "true",
        baseRent: document.getElementById("pgBaseRent").value,
        foodFee: document.getElementById("pgFoodFee").value,
        securityDeposit: document.getElementById("pgDeposit").value,
        advancePaid: document.getElementById("pgAdvance").value,
        joinDate: document.getElementById("pgJoinDate").value,
        leaveDate: document.getElementById("pgLeaveDate").value,
        emergencyContactName: document.getElementById("pgEmergName").value,
        emergencyContactPhone: document.getElementById("pgEmergPhone").value,
        idProofName: file ? file.name : "",
        idProofData: fileData
    };

    const res = await fetch("/api/pg/residents", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) });
    const d = await res.json();
    if (res.ok) {
        alert(`🎉 PG Resident Admitted!\n\nUnique PG ID: ${d.pgUniqueId}\n(Share this ID with the resident to activate their PG Portal.)`);
        document.getElementById("pgResidentForm").reset();
        document.getElementById("pgJoinDate").value = new Date().toISOString().split("T")[0];
        closeModal("pgResidentModal");
        loadBuilding();
        loadPgResidents();
    } else {
        showToast(d.error || "Admission failed!", true);
    }
}

async function viewPgProof(id) {
    const res = await fetch(`/api/pg/residents/${id}/proof?propertyId=${user.propertyId}`);
    const d = await res.json();
    const viewer = !d.idProofData ? "<p>No ID proof uploaded.</p>" :
        (d.idProofData.startsWith("data:application/pdf")
            ? `<iframe src="${d.idProofData}" width="100%" height="300px"></iframe>`
            : `<img src="${d.idProofData}" style="max-width:100%; border-radius:8px;">`);
    document.getElementById("proofContent").innerHTML = `<p style="margin-bottom:10px;"><strong>${d.fullName}</strong> (${d.pgUniqueId}) — ${d.idProofName}</p>${viewer}`;
    document.getElementById("proofModal").style.display = "flex";
}

async function vacatePgResident(id) {
    if (!confirm("Are you sure you want to mark this resident as vacated?")) return;
    await fetch(`/api/pg/residents/${id}/vacate?propertyId=${user.propertyId}`, { method: "PATCH" });
    showToast("Resident vacated and bed is now free.");
    loadBuilding();
    loadPgResidents();
}

// ================= 4. PG FEES & ALERTS =================
async function loadPgFees() {
    const m = document.getElementById("feeMonthFilter").value;
    const y = document.getElementById("feeYearFilter").value;
    const res = await fetch(`/api/pg/fees?propertyId=${user.propertyId}&month=${m}&year=${y}`);
    const d = await res.json();
    allPgFees = d.records;

    document.getElementById("feePaidCount").innerText = d.paidCount;
    document.getElementById("feeUnpaidCount").innerText = d.unpaidCount;
    document.getElementById("feeCollectedSum").innerText = "₹" + d.totalCollected.toLocaleString();
    document.getElementById("feePendingSum").innerText = "₹" + d.totalPending.toLocaleString();

    const tbody = document.getElementById("pgFeesBody");
    tbody.innerHTML = d.records.length === 0
        ? `<tr><td colspan="11" style="text-align:center;color:#64748b;padding:22px;">No PG bills found. Click "⚡ Generate PG Bills"!</td></tr>`
        : d.records.map(f => {
            let badge = `<span class="badge badge-err">${f.status}</span>`;
            if (f.status === "PAID") badge = `<span class="badge badge-ok">PAID</span>`;
            else if (f.status === "PARTIAL") badge = `<span class="badge badge-warn">PARTIAL</span>`;
            else if (f.status === "CARRIED_FORWARD") badge = `<span class="badge badge-info">CARRIED FWD</span>`;
            const canAct = f.status === "PENDING" || f.status === "PARTIAL";
            return `
            <tr>
                <td><strong>${f.billNumber}</strong></td>
                <td><strong>${f.residentName}</strong><br><small>${f.pgUniqueId} | Room ${f.roomNumber}</small></td>
                <td>${f.cycleLabel}</td>
                <td>₹${f.roomRent}</td>
                <td>₹${f.foodCharge}</td>
                <td style="color:#dc2626">₹${f.previousDue}</td>
                <td><strong>₹${f.totalPayable}</strong></td>
                <td>₹${f.paidAmount} (${f.paymentMode})</td>
                <td><strong style="color:#dc2626">₹${f.pendingAmount}</strong></td>
                <td>${badge}</td>
                <td>
                    ${canAct ? `<button class="btn-primary-sm" style="padding:4px 8px;font-size:11px;" onclick="openPgPayModal(${f.id})">💳 Pay</button>
                    <button class="btn-danger-sm" onclick="triggerPgAlert(${f.id})">🔔 Alert</button>` : '-'}
                </td>
            </tr>`;
        }).join("");
}

async function generatePgBills() {
    const payload = {
        propertyId: user.propertyId,
        month: parseInt(document.getElementById("genMonth").value),
        year: parseInt(document.getElementById("genYear").value),
        cyclePeriod: document.getElementById("genCycle").value
    };
    const res = await fetch("/api/pg/fees/generate", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) });
    const d = await res.json();
    showToast(d.message || d.error);
    loadPgFees();
}

function openPgPayModal(id) {
    const f = allPgFees.find(x => x.id === id);
    if (!f) return;
    document.getElementById("payFeeId").value = f.id;
    document.getElementById("payResidentLabel").innerText = `${f.residentName} — Pending: ₹${f.pendingAmount}`;
    document.getElementById("payAmount").value = f.pendingAmount;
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
    const name = encodeURIComponent(propertyData.propertyName || "StayFlow PG");
    const upiUrl = `upi://pay?pa=${upi}&pn=${name}&am=${amt}&cu=INR`;

    const qrDiv = document.getElementById("upiQrCanvas");
    qrDiv.innerHTML = "";
    new QRCode(qrDiv, { text: upiUrl, width: 160, height: 160 });
    document.getElementById("upiIdHint").innerText = `UPI: ${upi} | Amount: ₹${amt}`;
}

async function submitPgPayment() {
    const id = document.getElementById("payFeeId").value;
    const payload = {
        propertyId: user.propertyId,
        amount: parseFloat(document.getElementById("payAmount").value),
        paymentMode: document.getElementById("payMode").value
    };
    const res = await fetch(`/api/pg/fees/${id}/pay`, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) });
    if (res.ok) { showToast("Payment recorded successfully! ✅"); closeModal("payModal"); loadPgFees(); }
}

async function triggerPgAlert(id) {
    const res = await fetch(`/api/pg/fees/${id}/alert?propertyId=${user.propertyId}`, { method: "POST" });
    const d = await res.json();
    document.getElementById("alertEmailStatus").innerHTML = `📧 Resident Email (${d.residentEmail}): <strong>${d.emailed ? 'Sent ✅' : 'Logged (Configure Gmail SMTP for live mail)'}</strong>`;
    document.getElementById("alertPreviewText").innerText = d.alertText;
    const msg = encodeURIComponent(d.alertText);
    document.getElementById("waResBtn").href = `https://wa.me/91${d.residentPhone}?text=${msg}`;
    document.getElementById("waEmergBtn").href = `https://wa.me/91${d.emergencyPhone || d.residentPhone}?text=${msg}`;
    document.getElementById("alertModal").style.display = "flex";
}

// ================= 5. VISITORS GATE ENTRY =================
async function loadVisitorsView() {
    if (allResidents.length === 0) await loadPgResidents();
    const active = allResidents.filter(r => r.status === "ACTIVE");
    document.getElementById("visResidentId").innerHTML = active.map(r => `<option value="${r.id}">${r.fullName} (Room ${r.roomNumber})</option>`).join("");

    const res = await fetch(`/api/pg/visitors?propertyId=${user.propertyId}`);
    const list = await res.json();
    document.getElementById("visitorsTableBody").innerHTML = list.length === 0
        ? `<tr><td colspan="6" style="text-align:center;color:#64748b;padding:20px;">No visitor entries logged yet.</td></tr>`
        : list.map(v => `
        <tr>
            <td><strong>${v.visitorName}</strong><br><small>${v.visitorPhone} | ${v.purpose}</small></td>
            <td>${v.residentName}<br><small>Room ${v.roomNumber}</small></td>
            <td>${new Date(v.entryTime).toLocaleTimeString()}</td>
            <td>${v.allowedUntil}</td>
            <td><span class="badge ${v.status === 'INSIDE' ? 'badge-warn' : 'badge-ok'}">${v.status}</span></td>
            <td>${v.status === 'INSIDE' ? `<button class="btn-primary-sm" style="padding:4px 8px;font-size:11px;" onclick="markVisitorExit(${v.id})">Mark Exit</button>` : (v.exitTime ? new Date(v.exitTime).toLocaleTimeString() : 'Exited')}</td>
        </tr>`).join("");
}

async function logVisitor(e) {
    e.preventDefault();
    const payload = {
        propertyId: user.propertyId,
        residentId: document.getElementById("visResidentId").value,
        visitorName: document.getElementById("visName").value,
        visitorPhone: document.getElementById("visPhone").value,
        purpose: document.getElementById("visPurpose").value,
        allowedUntil: document.getElementById("visLimit").value
    };
    await fetch("/api/pg/visitors", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) });
    document.getElementById("visitorForm").reset();
    document.getElementById("visLimit").value = "09:00 PM";
    showToast("Visitor gate entry logged! 🪪");
    loadVisitorsView();
}

async function markVisitorExit(id) {
    await fetch(`/api/pg/visitors/${id}/exit?propertyId=${user.propertyId}`, { method: "PATCH" });
    showToast("Visitor exit recorded!");
    loadVisitorsView();
}

// ================= 6. WORKERS, MESS & SETTINGS =================
async function loadWorkersAndAttendance() {
    const res = await fetch(`/api/ops/workers?propertyId=${user.propertyId}`);
    allWorkers = await res.json();
    document.getElementById("workersTableBody").innerHTML = allWorkers.map(w => `
        <tr><td><strong>${w.fullName}</strong></td><td>${w.role}</td><td>${w.phone}</td><td>₹${w.monthlySalary}</td>
        <td><button class="btn-danger-sm" onclick="deleteWorker(${w.id})">Del</button></td></tr>`).join("");
    loadAttendance();
}

async function addWorker(e) {
    e.preventDefault();
    await fetch("/api/ops/workers", {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ fullName: document.getElementById("wkName").value, role: document.getElementById("wkRole").value, phone: document.getElementById("wkPhone").value, monthlySalary: parseFloat(document.getElementById("wkSalary").value), propertyId: user.propertyId })
    });
    document.getElementById("workerForm").reset();
    showToast("Worker added!");
    loadWorkersAndAttendance();
}

async function deleteWorker(id) {
    await fetch(`/api/ops/workers/${id}?propertyId=${user.propertyId}`, { method: "DELETE" });
    loadWorkersAndAttendance();
}

async function loadAttendance() {
    const date = document.getElementById("attDate").value;
    const res = await fetch(`/api/ops/attendance?propertyId=${user.propertyId}&date=${date}`);
    const attList = await res.json();
    document.getElementById("attendanceTableBody").innerHTML = allWorkers.map(w => {
        const rec = attList.find(a => a.workerId === w.id);
        const st = rec ? rec.status : "NOT MARKED";
        let badge = `<span class="badge badge-warn">${st}</span>`;
        if (st === "PRESENT") badge = `<span class="badge badge-ok">PRESENT</span>`;
        else if (st === "ABSENT") badge = `<span class="badge badge-err">ABSENT</span>`;
        return `<tr><td><strong>${w.fullName}</strong></td><td>${w.role}</td><td>${badge}</td><td>
            <button class="btn-primary-sm" style="padding:4px 7px;font-size:11px;background:#16a34a" onclick="markAtt(${w.id}, 'PRESENT')">P</button>
            <button class="btn-primary-sm" style="padding:4px 7px;font-size:11px;background:#f59e0b" onclick="markAtt(${w.id}, 'HALF_DAY')">H</button>
            <button class="btn-danger-sm" onclick="markAtt(${w.id}, 'ABSENT')">A</button></td></tr>`;
    }).join("");
}

async function markAtt(workerId, status) {
    await fetch("/api/ops/attendance", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ propertyId: user.propertyId, workerId, date: document.getElementById("attDate").value, status }) });
    showToast("Attendance marked: " + status);
    loadAttendance();
}

async function loadMessAndReviews() {
    const [mRes, rRes] = await Promise.all([fetch(`/api/ops/mess/today?propertyId=${user.propertyId}`), fetch(`/api/ops/reviews?propertyId=${user.propertyId}`)]);
    const menu = await mRes.json();
    if (menu && menu.breakfast) {
        document.getElementById("messBreakfast").value = menu.breakfast;
        document.getElementById("messLunch").value = menu.lunch;
        document.getElementById("messSnacks").value = menu.snacks;
        document.getElementById("messDinner").value = menu.dinner;
    }
    const revData = await rRes.json();
    document.getElementById("messAvgBadge").innerText = `Avg: ${revData.averageRating} ⭐ (${revData.totalReviews})`;
    document.getElementById("messReviewsBody").innerHTML = revData.reviews.length === 0 ? `<div class="review-item">No reviews yet!</div>` :
        revData.reviews.map(r => `<div class="review-item"><strong>${r.hostelerName} (Room ${r.roomNumber})</strong> • ${r.mealType} ${"⭐".repeat(r.rating)}<br>"${r.comment}"</div>`).join("");
}

async function saveMessMenu(e) {
    e.preventDefault();
    await fetch("/api/ops/mess", {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ menuDate: document.getElementById("messDate").value, breakfast: document.getElementById("messBreakfast").value, lunch: document.getElementById("messLunch").value, snacks: document.getElementById("messSnacks").value, dinner: document.getElementById("messDinner").value, propertyId: user.propertyId })
    });
    showToast("Mess menu published! 🍽️");
}

async function loadSettings() {
    const res = await fetch(`/api/portal/property/${user.propertyId}`);
    propertyData = await res.json();
    document.getElementById("setPgName").value = propertyData.propertyName || "";
    document.getElementById("setPhone").value = propertyData.phone || "";
    document.getElementById("setAddress").value = propertyData.address || "";
    document.getElementById("setUpiId").value = propertyData.upiId || "";
    document.getElementById("setDueDay").value = propertyData.dueDayOfMonth || 5;
}

async function saveSettings(e) {
    e.preventDefault();
    const res = await fetch(`/api/portal/property/${user.propertyId}`, {
        method: "PUT", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ propertyName: document.getElementById("setPgName").value, phone: document.getElementById("setPhone").value, address: document.getElementById("setAddress").value, upiId: document.getElementById("setUpiId").value, dueDayOfMonth: document.getElementById("setDueDay").value })
    });
    if (res.ok) {
        propertyData = await res.json();
        user.propertyName = propertyData.propertyName;
        localStorage.setItem("stayflowUser", JSON.stringify(user));
        document.getElementById("sidebarPgName").innerText = propertyData.propertyName;
        showToast("PG Settings Saved! 💾");
    }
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