const user = JSON.parse(localStorage.getItem("stayflowUser"));
if (!user || user.role !== "OWNER") {
    window.location.href = "index.html";
}

let propertyData = {};
let allFloors = [];
let allRooms = [];
let allHostelers = [];
let allFees = [];
let allWorkers = [];
let occChart = null;
let feeChart = null;

document.addEventListener("DOMContentLoaded", () => {
    document.getElementById("sidebarHostelName").innerText = user.propertyName || "My Hostel";
    document.getElementById("userNameDisplay").innerText = user.fullName;
    document.getElementById("userAvatar").innerText = user.fullName.charAt(0).toUpperCase();
    document.getElementById("liveDate").innerText = new Date().toDateString();

    const todayStr = new Date().toISOString().split("T")[0];
    document.getElementById("attDate").value = todayStr;
    document.getElementById("messDate").value = todayStr;
    document.getElementById("hsJoinDate").value = todayStr;

    const currentMonth = new Date().getMonth() + 1;
    document.getElementById("genMonth").value = currentMonth;

    loadSettings();
    loadDashboard();
});

function logout() {
    localStorage.removeItem("stayflowUser");
    window.location.href = "index.html";
}

function showToast(msg, isError = false) {
    const t = document.getElementById("toastBox");
    t.innerText = msg;
    t.style.background = isError ? "#dc2626" : "#0f172a";
    t.style.display = "block";
    setTimeout(() => t.style.display = "none", 3200);
}

function closeModal(id) { document.getElementById(id).style.display = "none"; }

function switchView(view) {
    document.querySelectorAll(".view-section").forEach(v => v.classList.remove("active"));
    document.querySelectorAll(".nav-item").forEach(n => n.classList.remove("active"));
    document.getElementById("view-" + view).classList.add("active");
    document.querySelector(`.nav-item[data-view="${view}"]`).classList.add("active");

    const titles = {
        dashboard: "Executive Hostel Overview",
        building: "Building Architecture & Infrastructure",
        hostelers: "Hostelers, Family & Real ID Proofs",
        fees: "Monthly Fees, Carry-Forward Dues & Alerts",
        workers: "Workers & Daily Attendance",
        mess: "Daily Mess Menu & Food Reviews",
        settings: "Hostel Profile & UPI Settings"
    };
    document.getElementById("pageTitle").innerText = titles[view];

    if (view === "dashboard") loadDashboard();
    if (view === "building") loadBuilding();
    if (view === "hostelers") { loadBuilding(); loadHostelers(); }
    if (view === "fees") loadFees();
    if (view === "workers") loadWorkersAndAttendance();
    if (view === "mess") loadMessAndReviews();
    if (view === "settings") loadSettings();
}

// ================= 1. EXECUTIVE DASHBOARD =================
async function loadDashboard() {
    const m = document.getElementById("dashMonthFilter").value;
    const y = document.getElementById("dashYearFilter").value;
    const res = await fetch(`/api/portal/owner-dashboard/${user.propertyId}?month=${m}&year=${y}`);
    const d = await res.json();

    document.getElementById("kpiBeds").innerText = `${d.occupiedBeds} / ${d.totalBeds}`;
    document.getElementById("kpiBedsSub").innerText = `${d.vacantBeds} Vacant Beds (${d.totalRooms} Rooms)`;
    document.getElementById("kpiCollected").innerText = `₹${d.totalCollected.toLocaleString()}`;
    document.getElementById("kpiPaidCount").innerText = `${d.paidCount} Hostelers Paid`;
    document.getElementById("kpiPending").innerText = `₹${d.totalPending.toLocaleString()}`;
    document.getElementById("kpiUnpaidCount").innerText = `${d.unpaidCount} Unpaid Hostelers`;
    document.getElementById("kpiWorkers").innerText = `${d.presentWorkers} / ${d.totalWorkers} Staff`;
    document.getElementById("kpiFoodRating").innerText = `⭐ ${d.avgFoodRating} / 5 Mess Rating`;

    document.getElementById("infraFansVal").innerText = `${d.workingFans}/${d.totalFans} Working`;
    document.getElementById("infraLightsVal").innerText = `${d.workingRoomLights}/${d.totalRoomLights} Working`;
    document.getElementById("infraFloorLightsVal").innerText = `${d.workingFloorLights}/${d.totalFloorLights} Working`;
    document.getElementById("infraCamerasVal").innerText = `${d.workingCameras}/${d.totalCameras} Active`;

    const infraBox = document.getElementById("infraAlertsList");
    infraBox.innerHTML = d.infraIssues.length === 0
        ? `<div class="review-item">✅ All Fans, Lights & Cameras are working properly!</div>`
        : d.infraIssues.map(msg => `<div class="alert-item">⚠️ ${msg}</div>`).join("");

    const revBox = document.getElementById("ownerFoodReviewsList");
    revBox.innerHTML = d.recentReviews.length === 0
        ? `<div class="review-item">No hosteler food reviews submitted yet.</div>`
        : d.recentReviews.map(r => `
            <div class="review-item">
                <strong>${r.hostelerName} (Room ${r.roomNumber})</strong> — ${r.mealType} <strong>${"⭐".repeat(r.rating)}</strong>
                <div style="color:#475569; margin-top:3px;">"${r.comment}"</div>
            </div>
        `).join("");

    if (occChart) occChart.destroy();
    occChart = new Chart(document.getElementById("occupancyChart"), {
        type: "doughnut",
        data: {
            labels: ["Occupied Beds", "Vacant Beds"],
            datasets: [{ data: [d.occupiedBeds, d.vacantBeds], backgroundColor: ["#2563eb", "#16a34a"] }]
        }
    });

    if (feeChart) feeChart.destroy();
    feeChart = new Chart(document.getElementById("feeChart"), {
        type: "bar",
        data: {
            labels: ["Collected (₹)", "Pending Due (₹)"],
            datasets: [{ label: "Amount", data: [d.totalCollected, d.totalPending], backgroundColor: ["#16a34a", "#ef4444"], borderRadius: 6 }]
        },
        options: { plugins: { legend: { display: false } } }
    });
}

// ================= 2. BUILDING & INFRASTRUCTURE =================
async function loadBuilding() {
    const [fRes, rRes] = await Promise.all([
        fetch(`/api/building/floors?propertyId=${user.propertyId}`),
        fetch(`/api/building/rooms?propertyId=${user.propertyId}`)
    ]);
    allFloors = await fRes.json();
    allRooms = await rRes.json();

    document.getElementById("floorsGrid").innerHTML = allFloors.length === 0
        ? `<p style="color:#64748b;font-size:13px;">No floors added yet. Click "+ Add Floor" to get started!</p>`
        : allFloors.map(f => `
            <div class="infra-card">
                <div class="card-header" style="margin-bottom:8px;">
                    <strong>🏢 ${f.floorName}</strong>
                    <div>
                        <button class="btn-secondary" onclick="openFloorModal(${f.id})">Edit</button>
                        <button class="btn-danger-sm" onclick="deleteFloor(${f.id})">Del</button>
                    </div>
                </div>
                <div style="font-size:12.5px; line-height:1.7;">
                    💡 Floor Lights: <strong>${f.workingFloorLights}/${f.totalFloorLights}</strong> working<br>
                    📹 CCTV Cameras: <strong>${f.workingCameras}/${f.totalCameras}</strong> active
                </div>
            </div>
        `).join("");

    document.getElementById("roomsGrid").innerHTML = allRooms.length === 0
        ? `<p style="color:#64748b;font-size:13px;">Please add a floor first, then click "+ Add Room".</p>`
        : allRooms.map(r => {
            let bedsHtml = "";
            for (let i = 0; i < r.bedCapacity; i++) {
                bedsHtml += i < r.occupiedBeds ? `<span class="bed-dot bed-occ">Occupied</span>` : `<span class="bed-dot bed-vac">Vacant</span>`;
            }
            return `
            <div class="infra-card">
                <div class="card-header" style="margin-bottom:6px;">
                    <strong>🚪 Room ${r.roomNumber} (${r.floorName || ''})</strong>
                    <div>
                        <button class="btn-secondary" onclick="openRoomModal(${r.id})">Edit</button>
                        <button class="btn-danger-sm" onclick="deleteRoom(${r.id})">Del</button>
                    </div>
                </div>
                <div style="font-size:12px; color:#475569;">Fee: <strong>₹${r.monthlyFee}/mo</strong> | Beds: <strong>${r.occupiedBeds}/${r.bedCapacity}</strong></div>
                <div class="bed-dots">${bedsHtml}</div>
                <div style="font-size:12px; margin-top:4px;">
                    🌀 Fans: <strong>${r.workingFans}/${r.totalFans}</strong> | 💡 Lights: <strong>${r.workingLights}/${r.totalLights}</strong>
                </div>
            </div>`;
        }).join("");
}

function openFloorModal(id = null) {
    const f = id ? allFloors.find(x => x.id === id) : null;
    document.getElementById("floorModal").style.display = "flex";
    document.getElementById("floorModalTitle").innerText = f ? "Edit Floor Infra" : "Add Floor";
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
    if (res.ok) { showToast("Floor saved successfully! 🏢"); closeModal("floorModal"); loadBuilding(); }
}

async function deleteFloor(id) {
    if (!confirm("Are you sure you want to delete this floor?")) return;
    await fetch(`/api/building/floors/${id}?propertyId=${user.propertyId}`, { method: "DELETE" });
    loadBuilding();
}

function openRoomModal(id = null) {
    if (allFloors.length === 0) { showToast("Please add at least one floor first.", true); return; }
    const r = id ? allRooms.find(x => x.id === id) : null;
    document.getElementById("rmFloorId").innerHTML = allFloors.map(f => `<option value="${f.id}">${f.floorName}</option>`).join("");
    document.getElementById("roomModal").style.display = "flex";
    document.getElementById("roomModalTitle").innerText = r ? "Edit Room & Infra" : "Add Room";
    document.getElementById("rmId").value = r ? r.id : "";
    document.getElementById("rmNumber").value = r ? r.roomNumber : "";
    if (r) document.getElementById("rmFloorId").value = r.floorId;
    document.getElementById("rmCapacity").value = r ? r.bedCapacity : 3;
    document.getElementById("rmFee").value = r ? r.monthlyFee : 6500;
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
    if (res.ok) { showToast("Room saved successfully! 🚪"); closeModal("roomModal"); loadBuilding(); }
}

async function deleteRoom(id) {
    if (!confirm("Are you sure you want to delete this room?")) return;
    await fetch(`/api/building/rooms/${id}?propertyId=${user.propertyId}`, { method: "DELETE" });
    loadBuilding();
}

// ================= 3. HOSTELERS & REAL ID PROOFS =================
async function loadHostelers() {
    const res = await fetch(`/api/hostelers?propertyId=${user.propertyId}`);
    allHostelers = await res.json();
    renderHostelersTable();
}

function renderHostelersTable() {
    const q = document.getElementById("hostelerSearch").value.toLowerCase();
    const filtered = allHostelers.filter(h =>
        h.fullName.toLowerCase().includes(q) || h.hostelUniqueId.toLowerCase().includes(q) ||
        (h.roomNumber && h.roomNumber.toLowerCase().includes(q)) || h.phone.includes(q)
    );
    const tbody = document.getElementById("hostelersTableBody");
    if (filtered.length === 0) {
        tbody.innerHTML = `<tr><td colspan="8" style="text-align:center;color:#64748b;padding:24px;">No hostelers yet. Click "+ Admit New Hosteler"!</td></tr>`;
        return;
    }
    tbody.innerHTML = filtered.map(h => `
        <tr>
            <td><span class="badge badge-info">${h.hostelUniqueId}</span></td>
            <td><strong>${h.fullName}</strong><br><small>${h.phone} | ${h.email}</small></td>
            <td>Room <strong>${h.roomNumber}</strong><br><small>₹${h.monthlyFee}/mo</small></td>
            <td>Parent: ${h.parentName} (${h.parentPhone})<br><small>Guard: ${h.guardianName || '-'} ${h.guardianPhone || ''}</small></td>
            <td>In: ${h.joinDate}<br><small>Out: ${h.leaveDate || 'Active'}</small></td>
            <td><button class="btn-secondary" onclick="viewProofs(${h.id})">🪪 View IDs</button></td>
            <td>${h.accountActivated ? '<span class="badge badge-ok">Activated ✅</span>' : '<span class="badge badge-warn">Pending Signup</span>'}</td>
            <td>${h.status === 'ACTIVE' ? `<button class="btn-danger-sm" onclick="vacateHosteler(${h.id})">Vacate</button>` : '<span class="badge badge-err">VACATED</span>'}</td>
        </tr>
    `).join("");
}

async function openHostelerModal() {
    if (allRooms.length === 0) await loadBuilding();
    const vacantRooms = allRooms.filter(r => r.occupiedBeds < r.bedCapacity);
    if (vacantRooms.length === 0) { showToast("No vacant rooms available. Please add a room first.", true); return; }
    document.getElementById("hsRoomId").innerHTML = vacantRooms.map(r => `<option value="${r.id}" data-fee="${r.monthlyFee}">Room ${r.roomNumber} (${r.bedCapacity - r.occupiedBeds} beds free - ₹${r.monthlyFee})</option>`).join("");
    autoFillRoomFee();
    document.getElementById("hostelerModal").style.display = "flex";
}

function autoFillRoomFee() {
    const sel = document.getElementById("hsRoomId");
    const opt = sel.options[sel.selectedIndex];
    if (opt) document.getElementById("hsFee").value = opt.getAttribute("data-fee");
}

function fileToBase64(file) {
    return new Promise((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => resolve(reader.result);
        reader.onerror = reject;
        reader.readAsDataURL(file);
    });
}

async function admitHosteler(e) {
    e.preventDefault();
    const studFile = document.getElementById("hsStudProof").files[0];
    const parFile = document.getElementById("hsParentProof").files[0];

    const studData = studFile ? await fileToBase64(studFile) : "";
    const parData = parFile ? await fileToBase64(parFile) : "";

    const payload = {
        propertyId: user.propertyId,
        roomId: document.getElementById("hsRoomId").value,
        fullName: document.getElementById("hsName").value,
        email: document.getElementById("hsEmail").value,
        phone: document.getElementById("hsPhone").value,
        monthlyFee: document.getElementById("hsFee").value,
        joinDate: document.getElementById("hsJoinDate").value,
        leaveDate: document.getElementById("hsLeaveDate").value,
        parentName: document.getElementById("hsParentName").value,
        parentPhone: document.getElementById("hsParentPhone").value,
        parentEmail: document.getElementById("hsParentEmail").value,
        guardianName: document.getElementById("hsGuardName").value,
        guardianPhone: document.getElementById("hsGuardPhone").value,
        studentIdProofName: studFile ? studFile.name : "",
        studentIdProofData: studData,
        parentIdProofName: parFile ? parFile.name : "",
        parentIdProofData: parData
    };

    const res = await fetch("/api/hostelers", {
        method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload)
    });
    const data = await res.json();
    if (res.ok) {
        alert(`🎉 Hosteler Admitted Successfully!\n\nUnique Hostel ID: ${data.hostelUniqueId}\n(Share this ID with the student to activate their Hosteler Portal account.)`);
        document.getElementById("hostelerForm").reset();
        document.getElementById("hsJoinDate").value = new Date().toISOString().split("T")[0];
        closeModal("hostelerModal");
        loadBuilding();
        loadHostelers();
    } else {
        showToast(data.error || "Admission error!", true);
    }
}

async function viewProofs(id) {
    const res = await fetch(`/api/hostelers/${id}/proofs?propertyId=${user.propertyId}`);
    const d = await res.json();
    const renderDoc = (title, name, data) => {
        if (!data) return `<p>No ${title} uploaded.</p>`;
        const viewer = data.startsWith("data:application/pdf")
            ? `<iframe src="${data}" width="100%" height="260px"></iframe>`
            : `<img src="${data}" style="max-width:100%; border-radius:8px; border:1px solid #cbd5e1;">`;
        return `<div style="margin-bottom:16px;"><h4>${title} (${name})</h4><div style="margin-top:8px;">${viewer}</div></div>`;
    };
    document.getElementById("proofContent").innerHTML =
        `<p style="margin-bottom:12px;"><strong>${d.fullName}</strong> (${d.hostelUniqueId})</p>` +
        renderDoc("Student Identity Proof", d.studentIdProofName, d.studentIdProofData) +
        renderDoc("Parent Identity Proof", d.parentIdProofName, d.parentIdProofData);
    document.getElementById("proofModal").style.display = "flex";
}

async function vacateHosteler(id) {
    if (!confirm("Are you sure you want to mark this hosteler as vacated? Their bed will become available.")) return;
    await fetch(`/api/hostelers/${id}/vacate?propertyId=${user.propertyId}`, { method: "PATCH" });
    showToast("Hosteler vacated! Bed is now available.");
    loadBuilding();
    loadHostelers();
}

// ================= 4. FEES, CARRY-FORWARD & ALERTS =================
async function loadFees() {
    const m = document.getElementById("feeMonthFilter").value;
    const y = document.getElementById("feeYearFilter").value;
    const res = await fetch(`/api/fees?propertyId=${user.propertyId}&month=${m}&year=${y}`);
    const d = await res.json();
    allFees = d.records;

    document.getElementById("feePaidCount").innerText = d.paidCount;
    document.getElementById("feeUnpaidCount").innerText = d.unpaidCount;
    document.getElementById("feeCollectedSum").innerText = "₹" + d.totalCollected.toLocaleString();
    document.getElementById("feePendingSum").innerText = "₹" + d.totalPending.toLocaleString();

    const tbody = document.getElementById("feesTableBody");
    if (d.records.length === 0) {
        tbody.innerHTML = `<tr><td colspan="10" style="text-align:center;color:#64748b;padding:22px;">No bills found. Click "⚡ Generate Monthly Bills"!</td></tr>`;
        return;
    }

    tbody.innerHTML = d.records.map(f => {
        let badge = `<span class="badge badge-err">${f.status}</span>`;
        if (f.status === "PAID") badge = `<span class="badge badge-ok">PAID</span>`;
        else if (f.status === "PARTIAL") badge = `<span class="badge badge-warn">PARTIAL</span>`;
        else if (f.status === "CARRIED_FORWARD") badge = `<span class="badge badge-info">CARRIED FWD</span>`;

        const canAct = f.status === "PENDING" || f.status === "PARTIAL";
        return `
        <tr>
            <td><strong>${f.billNumber}</strong></td>
            <td><strong>${f.hostelerName}</strong><br><small>${f.hostelUniqueId} | Room ${f.roomNumber}</small></td>
            <td>${f.monthLabel}</td>
            <td>₹${f.currentMonthFee}</td>
            <td style="color:#dc2626">₹${f.previousDue}</td>
            <td><strong>₹${f.totalPayable}</strong></td>
            <td>₹${f.paidAmount} (${f.paymentMode})</td>
            <td><strong style="color:#dc2626">₹${f.pendingAmount}</strong></td>
            <td>${badge}</td>
            <td>
                ${canAct ? `<button class="btn-primary-sm" style="padding:4px 8px;font-size:11px;" onclick="openPayModal(${f.id})">💳 Pay</button>
                <button class="btn-danger-sm" onclick="triggerAlert(${f.id})">🔔 Alert</button>` : '-'}
            </td>
        </tr>`;
    }).join("");
}

async function generateMonthlyFees() {
    const payload = {
        propertyId: user.propertyId,
        month: parseInt(document.getElementById("genMonth").value),
        year: parseInt(document.getElementById("genYear").value)
    };
    const res = await fetch("/api/fees/generate", {
        method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload)
    });
    const d = await res.json();
    showToast(d.message || d.error);
    loadFees();
}

function openPayModal(id) {
    const f = allFees.find(x => x.id === id);
    if (!f) return;
    document.getElementById("payFeeId").value = f.id;
    document.getElementById("payHostelerLabel").innerText = `${f.hostelerName} — Pending: ₹${f.pendingAmount}`;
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
    const name = encodeURIComponent(propertyData.propertyName || "StayFlow Hostel");
    const upiUrl = `upi://pay?pa=${upi}&pn=${name}&am=${amt}&cu=INR`;

    const qrDiv = document.getElementById("upiQrCanvas");
    qrDiv.innerHTML = "";
    new QRCode(qrDiv, { text: upiUrl, width: 160, height: 160 });
    document.getElementById("upiIdHint").innerText = `UPI: ${upi} | Amount: ₹${amt}`;
}

async function submitPayment() {
    const id = document.getElementById("payFeeId").value;
    const payload = {
        propertyId: user.propertyId,
        amount: parseFloat(document.getElementById("payAmount").value),
        paymentMode: document.getElementById("payMode").value
    };
    const res = await fetch(`/api/fees/${id}/pay`, {
        method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload)
    });
    if (res.ok) { showToast("Payment Recorded! ✅"); closeModal("payModal"); loadFees(); }
}

async function triggerAlert(feeId) {
    const res = await fetch(`/api/fees/${feeId}/alert?propertyId=${user.propertyId}`, { method: "POST" });
    const d = await res.json();
    document.getElementById("alertEmailStatus").innerHTML =
        `📧 Student Email (${d.studentEmail}): <strong>${d.studentEmailed ? 'Sent ✅' : 'Logged (Configure Gmail SMTP in application.properties for live delivery)'}</strong><br>` +
        `📧 Parent Email (${d.parentEmail || 'N/A'}): <strong>${d.parentEmailed ? 'Sent ✅' : 'Logged'}</strong>`;
    document.getElementById("alertPreviewText").innerText = d.alertText;

    const encodedMsg = encodeURIComponent(d.alertText);
    document.getElementById("waStudentBtn").href = `https://wa.me/91${d.studentPhone}?text=${encodedMsg}`;
    document.getElementById("waParentBtn").href = `https://wa.me/91${d.parentPhone || d.studentPhone}?text=${encodedMsg}`;
    document.getElementById("alertModal").style.display = "flex";
}

// ================= 5. WORKERS & ATTENDANCE =================
async function loadWorkersAndAttendance() {
    const res = await fetch(`/api/ops/workers?propertyId=${user.propertyId}`);
    allWorkers = await res.json();
    document.getElementById("workersTableBody").innerHTML = allWorkers.map(w => `
        <tr>
            <td><strong>${w.fullName}</strong></td><td>${w.role}</td><td>${w.phone}</td><td>₹${w.monthlySalary}</td>
            <td><button class="btn-danger-sm" onclick="deleteWorker(${w.id})">Del</button></td>
        </tr>
    `).join("");
    loadAttendance();
}

async function addWorker(e) {
    e.preventDefault();
    const payload = {
        fullName: document.getElementById("wkName").value,
        role: document.getElementById("wkRole").value,
        phone: document.getElementById("wkPhone").value,
        monthlySalary: parseFloat(document.getElementById("wkSalary").value),
        propertyId: user.propertyId
    };
    await fetch("/api/ops/workers", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) });
    document.getElementById("workerForm").reset();
    showToast("Worker added successfully! 👷");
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
        return `
        <tr>
            <td><strong>${w.fullName}</strong></td>
            <td>${w.role}</td>
            <td>${badge}</td>
            <td>
                <button class="btn-primary-sm" style="padding:4px 7px;font-size:11px;background:#16a34a" onclick="markAtt(${w.id}, 'PRESENT')">P</button>
                <button class="btn-primary-sm" style="padding:4px 7px;font-size:11px;background:#f59e0b" onclick="markAtt(${w.id}, 'HALF_DAY')">H</button>
                <button class="btn-danger-sm" onclick="markAtt(${w.id}, 'ABSENT')">A</button>
            </td>
        </tr>`;
    }).join("");
}

async function markAtt(workerId, status) {
    const date = document.getElementById("attDate").value;
    await fetch("/api/ops/attendance", {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ propertyId: user.propertyId, workerId, date, status })
    });
    showToast("Attendance marked: " + status);
    loadAttendance();
}

// ================= 6. MESS MENU & REVIEWS =================
async function loadMessAndReviews() {
    const [mRes, rRes] = await Promise.all([
        fetch(`/api/ops/mess/today?propertyId=${user.propertyId}`),
        fetch(`/api/ops/reviews?propertyId=${user.propertyId}`)
    ]);
    const menu = await mRes.json();
    if (menu && menu.breakfast) {
        document.getElementById("messBreakfast").value = menu.breakfast;
        document.getElementById("messLunch").value = menu.lunch;
        document.getElementById("messSnacks").value = menu.snacks;
        document.getElementById("messDinner").value = menu.dinner;
    }

    const revData = await rRes.json();
    document.getElementById("messAvgBadge").innerText = `Avg: ${revData.averageRating} ⭐ (${revData.totalReviews})`;
    document.getElementById("messReviewsBody").innerHTML = revData.reviews.length === 0
        ? `<div class="review-item">No reviews submitted yet!</div>`
        : revData.reviews.map(r => `
            <div class="review-item">
                <strong>${r.hostelerName} (Room ${r.roomNumber})</strong> • ${r.reviewDate} • ${r.mealType} <strong>${"⭐".repeat(r.rating)}</strong>
                <div style="margin-top:4px;">"${r.comment}"</div>
            </div>
        `).join("");
}

async function saveMessMenu(e) {
    e.preventDefault();
    const payload = {
        menuDate: document.getElementById("messDate").value,
        breakfast: document.getElementById("messBreakfast").value,
        lunch: document.getElementById("messLunch").value,
        snacks: document.getElementById("messSnacks").value,
        dinner: document.getElementById("messDinner").value,
        propertyId: user.propertyId
    };
    await fetch("/api/ops/mess", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) });
    showToast("Mess Menu Published! 🍽️");
}

// ================= 7. SETTINGS & CHATBOT =================
async function loadSettings() {
    const res = await fetch(`/api/portal/property/${user.propertyId}`);
    propertyData = await res.json();
    document.getElementById("setHostelName").value = propertyData.propertyName || "";
    document.getElementById("setPhone").value = propertyData.phone || "";
    document.getElementById("setAddress").value = propertyData.address || "";
    document.getElementById("setUpiId").value = propertyData.upiId || "";
    document.getElementById("setDueDay").value = propertyData.dueDayOfMonth || 5;
}

async function saveSettings(e) {
    e.preventDefault();
    const payload = {
        propertyName: document.getElementById("setHostelName").value,
        phone: document.getElementById("setPhone").value,
        address: document.getElementById("setAddress").value,
        upiId: document.getElementById("setUpiId").value,
        dueDayOfMonth: document.getElementById("setDueDay").value
    };
    const res = await fetch(`/api/portal/property/${user.propertyId}`, {
        method: "PUT", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload)
    });
    if (res.ok) {
        propertyData = await res.json();
        user.propertyName = propertyData.propertyName;
        localStorage.setItem("stayflowUser", JSON.stringify(user));
        document.getElementById("sidebarHostelName").innerText = propertyData.propertyName;
        showToast("Settings Saved! 💾");
    }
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