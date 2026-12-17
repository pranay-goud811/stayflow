const user = JSON.parse(localStorage.getItem("stayflowUser"));
if (!user || user.role !== "OWNER") {
    window.location.href = "index.html";
}

let propertyData = {};
let allFloors = [];
let allRooms = [];
let allResidents = [];
let allClFees = [];
let matchedRoomsCache = [];
let occChart = null;
let feeChart = null;

document.addEventListener("DOMContentLoaded", () => {
    document.getElementById("sidebarClName").innerText = user.propertyName || "Co-Living";
    document.getElementById("userNameDisplay").innerText = user.fullName;
    document.getElementById("userAvatar").innerText = user.fullName.charAt(0).toUpperCase();
    document.getElementById("liveDate").innerText = new Date().toDateString();

    const todayStr = new Date().toISOString().split("T")[0];
    document.getElementById("clJoinDate").value = todayStr;
    document.getElementById("amFilterDate").value = todayStr;
    document.getElementById("evDate").value = todayStr;
    document.getElementById("genMonth").value = new Date().getMonth() + 1;

    loadSettings();
    loadClDashboard();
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

function switchClView(view) {
    document.querySelectorAll(".view-section").forEach(v => v.classList.remove("active"));
    document.querySelectorAll(".nav-item").forEach(n => n.classList.remove("active"));
    document.getElementById("view-" + view).classList.add("active");
    document.querySelector(`.nav-item[data-view="${view}"]`).classList.add("active");

    const titles = {
        dashboard: "Co-Living Executive Overview",
        building: "Suites & Infrastructure",
        residents: "Members & Smart Roommate Matching",
        events: "Community Events & RSVPs",
        amenities: "Shared Amenities Slot Schedule",
        tickets: "Maintenance Requests & Photo Tracker",
        fees: "Monthly Rent & Alerts",
        settings: "Property & UPI Settings"
    };
    document.getElementById("pageTitle").innerText = titles[view];

    if (view === "dashboard") loadClDashboard();
    if (view === "building") loadBuilding();
    if (view === "residents") { loadBuilding(); loadClResidents(); }
    if (view === "events") loadEvents();
    if (view === "amenities") loadAmenitySchedule();
    if (view === "tickets") loadTickets();
    if (view === "fees") loadClFees();
    if (view === "settings") loadSettings();
}

// ================= 1. DASHBOARD =================
async function loadClDashboard() {
    const m = document.getElementById("dashMonthFilter").value;
    const y = document.getElementById("dashYearFilter").value;
    const res = await fetch(`/api/coliving/owner-dashboard/${user.propertyId}?month=${m}&year=${y}`);
    const d = await res.json();

    document.getElementById("kpiBeds").innerText = `${d.occupiedBeds} / ${d.totalBeds}`;
    document.getElementById("kpiBedsSub").innerText = `${d.vacantBeds} Vacant Beds (${d.totalRooms} Suites)`;
    document.getElementById("kpiCollected").innerText = `₹${d.totalCollected.toLocaleString()}`;
    document.getElementById("kpiPaidCount").innerText = `${d.paidCount} Paid`;
    document.getElementById("kpiPending").innerText = `₹${d.totalPending.toLocaleString()}`;
    document.getElementById("kpiUnpaidCount").innerText = `${d.unpaidCount} Unpaid`;
    document.getElementById("kpiTickets").innerText = `${d.openTickets} Open`;
    document.getElementById("kpiLifestyleMeta").innerText = `${d.eventsCount} Events | ${d.todayBookings} Bookings Today`;

    document.getElementById("dashTicketsList").innerHTML = d.recentTickets.length === 0
        ? `<div class="review-item">✅ No maintenance tickets raised yet!</div>`
        : d.recentTickets.map(t => `
            <div class="review-item">
                <strong>${t.ticketNumber} (${t.category})</strong> — ${t.residentName} (Room ${t.roomNumber})
                <span class="badge ${t.status === 'RESOLVED' ? 'badge-ok' : 'badge-warn'}" style="float:right;">${t.status}</span>
                <div style="color:#475569; margin-top:4px;">${t.description}</div>
            </div>`).join("");

    if (occChart) occChart.destroy();
    occChart = new Chart(document.getElementById("occupancyChart"), {
        type: "doughnut",
        data: { labels: ["Occupied Beds", "Vacant Beds"], datasets: [{ data: [d.occupiedBeds, d.vacantBeds], backgroundColor: ["#4f46e5", "#16a34a"] }] }
    });

    if (feeChart) feeChart.destroy();
    feeChart = new Chart(document.getElementById("feeChart"), {
        type: "bar",
        data: { labels: ["Collected (₹)", "Pending (₹)"], datasets: [{ data: [d.totalCollected, d.totalPending], backgroundColor: ["#16a34a", "#ef4444"], borderRadius: 6 }] },
        options: { plugins: { legend: { display: false } } }
    });
}

// ================= 2. BUILDING & SUITES =================
async function loadBuilding() {
    const [fRes, rRes] = await Promise.all([
        fetch(`/api/building/floors?propertyId=${user.propertyId}`),
        fetch(`/api/building/rooms?propertyId=${user.propertyId}`)
    ]);
    allFloors = await fRes.json();
    allRooms = await rRes.json();

    document.getElementById("floorsGrid").innerHTML = allFloors.length === 0
        ? `<p style="color:#64748b;font-size:13px;">No floors added yet. Click "+ Add Floor".</p>`
        : allFloors.map(f => `
            <div class="infra-card">
                <div class="card-header" style="margin-bottom:8px;">
                    <strong>🏢 ${f.floorName}</strong>
                    <div><button class="btn-secondary" onclick="openFloorModal(${f.id})">Edit</button> <button class="btn-danger-sm" onclick="deleteFloor(${f.id})">Del</button></div>
                </div>
                <div style="font-size:12.5px;">💡 Lights: <strong>${f.workingFloorLights}/${f.totalFloorLights}</strong> | 📹 Cameras: <strong>${f.workingCameras}/${f.totalCameras}</strong></div>
            </div>`).join("");

    document.getElementById("roomsGrid").innerHTML = allRooms.length === 0
        ? `<p style="color:#64748b;font-size:13px;">Add a floor first, then click "+ Add Suite / Room".</p>`
        : allRooms.map(r => {
            let beds = "";
            for (let i = 0; i < r.bedCapacity; i++) beds += i < r.occupiedBeds ? `<span class="bed-dot bed-occ">Occupied</span>` : `<span class="bed-dot bed-vac">Vacant</span>`;
            return `
            <div class="infra-card">
                <div class="card-header" style="margin-bottom:6px;"><strong>🚪 Suite ${r.roomNumber}</strong><span class="badge badge-info">${r.sharingType}</span></div>
                <div style="font-size:12px; color:#475569;">Rent: <strong>₹${r.monthlyFee}/mo</strong> | Beds: <strong>${r.occupiedBeds}/${r.bedCapacity}</strong></div>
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

function openRoomModal(id = null) {
    if (allFloors.length === 0) { showToast("Please add at least one floor first.", true); return; }
    const r = id ? allRooms.find(x => x.id === id) : null;
    document.getElementById("rmFloorId").innerHTML = allFloors.map(f => `<option value="${f.id}">${f.floorName}</option>`).join("");
    document.getElementById("roomModal").style.display = "flex";
    document.getElementById("roomModalTitle").innerText = r ? "Edit Suite" : "Add Co-Living Suite / Room";
    document.getElementById("rmId").value = r ? r.id : "";
    document.getElementById("rmNumber").value = r ? r.roomNumber : "";
    if (r) { document.getElementById("rmFloorId").value = r.floorId; document.getElementById("rmSharing").value = r.sharingType; }
    document.getElementById("rmCapacity").value = r ? r.bedCapacity : 2;
    document.getElementById("rmFee").value = r ? r.monthlyFee : 11000;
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
    if (res.ok) { showToast("Suite saved! 🚪"); closeModal("roomModal"); loadBuilding(); }
}

async function deleteRoom(id) {
    if (!confirm("Are you sure you want to delete this suite?")) return;
    await fetch(`/api/building/rooms/${id}?propertyId=${user.propertyId}`, { method: "DELETE" });
    loadBuilding();
}

// ================= 3. RESIDENTS & SMART ROOMMATE MATCHING =================
async function loadClResidents() {
    const res = await fetch(`/api/coliving/residents?propertyId=${user.propertyId}`);
    allResidents = await res.json();
    renderClResidents();
}

function renderClResidents() {
    const q = document.getElementById("resSearch").value.toLowerCase();
    const filtered = allResidents.filter(r =>
        r.fullName.toLowerCase().includes(q) || r.colivingUniqueId.toLowerCase().includes(q) ||
        r.profession.toLowerCase().includes(q) || r.roomNumber.toLowerCase().includes(q)
    );
    const tbody = document.getElementById("clResidentsBody");
    if (filtered.length === 0) {
        tbody.innerHTML = `<tr><td colspan="8" style="text-align:center;color:#64748b;padding:24px;">No Co-Living members yet. Click "+ Admit & Match Member"!</td></tr>`;
        return;
    }
    tbody.innerHTML = filtered.map(r => `
        <tr>
            <td><span class="badge badge-info">${r.colivingUniqueId}</span></td>
            <td><strong>${r.fullName}</strong><br><small>${r.phone} | ${r.email}</small></td>
            <td>${r.age} yrs • <strong>${r.profession}</strong></td>
            <td>
                <span class="badge badge-info">${r.sleepSchedule}</span>
                <span class="badge badge-ok">${r.dietPreference}</span>
                <span class="badge badge-warn">${r.personality}</span>
            </td>
            <td>Suite <strong>${r.roomNumber}</strong><br><small>₹${r.monthlyFee}/mo</small></td>
            <td><button class="btn-secondary" onclick="viewClProof(${r.id})">🪪 View ID</button></td>
            <td>${r.accountActivated ? '<span class="badge badge-ok">Activated ✅</span>' : '<span class="badge badge-warn">Pending</span>'}</td>
            <td>${r.status === 'ACTIVE' ? `<button class="btn-danger-sm" onclick="vacateClResident(${r.id})">Vacate</button>` : '<span class="badge badge-err">VACATED</span>'}</td>
        </tr>
    `).join("");
}

async function openColivingResidentModal() {
    if (allRooms.length === 0) await loadBuilding();
    const vacant = allRooms.filter(r => r.occupiedBeds < r.bedCapacity);
    if (vacant.length === 0) { showToast("No vacant suites available. Please add a suite first.", true); return; }
    document.getElementById("colivingResidentModal").style.display = "flex";
    await findBestRoommateMatches();
}

async function findBestRoommateMatches() {
    const payload = {
        propertyId: user.propertyId,
        age: document.getElementById("clAge").value,
        sleepSchedule: document.getElementById("clSleep").value,
        dietPreference: document.getElementById("clDiet").value,
        smokingHabit: document.getElementById("clSmoke").value,
        personality: document.getElementById("clPers").value
    };
    const res = await fetch("/api/coliving/match-rooms", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) });
    matchedRoomsCache = await res.json();

    document.getElementById("clRoomId").innerHTML = matchedRoomsCache.map(m =>
        `<option value="${m.roomId}" data-fee="${m.monthlyFee}">Suite ${m.roomNumber} — ${m.matchScore}% Match (${m.vacantBeds} free - ₹${m.monthlyFee})</option>`
    ).join("");

    if (matchedRoomsCache.length > 0) {
        const top = matchedRoomsCache[0];
        document.getElementById("matchResultsBox").innerHTML =
            `🏆 <strong>Best Roommate Match Recommendation:</strong> Suite <strong>${top.roomNumber}</strong> (${top.matchScore}% Compatibility) — ${top.summary}`;
    }
    onClRoomChange();
}

function onClRoomChange() {
    const sel = document.getElementById("clRoomId");
    const opt = sel.options[sel.selectedIndex];
    if (opt) document.getElementById("clFee").value = opt.getAttribute("data-fee");
}

function fileToBase64(file) {
    return new Promise((resolve, reject) => {
        const reader = new FileReader();
        reader.onload = () => resolve(reader.result);
        reader.onerror = reject;
        reader.readAsDataURL(file);
    });
}

async function admitClResident(e) {
    e.preventDefault();
    const file = document.getElementById("clIdProof").files[0];
    const fileData = file ? await fileToBase64(file) : "";
    const payload = {
        propertyId: user.propertyId,
        roomId: document.getElementById("clRoomId").value,
        fullName: document.getElementById("clName").value,
        email: document.getElementById("clEmail").value,
        phone: document.getElementById("clPhone").value,
        age: document.getElementById("clAge").value,
        profession: document.getElementById("clProf").value,
        sleepSchedule: document.getElementById("clSleep").value,
        dietPreference: document.getElementById("clDiet").value,
        smokingHabit: document.getElementById("clSmoke").value,
        personality: document.getElementById("clPers").value,
        monthlyFee: document.getElementById("clFee").value,
        securityDeposit: document.getElementById("clDeposit").value,
        joinDate: document.getElementById("clJoinDate").value,
        idProofName: file ? file.name : "",
        idProofData: fileData
    };
    const res = await fetch("/api/coliving/residents", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) });
    const d = await res.json();
    if (res.ok) {
        alert(`🎉 Co-Living Member Admitted!\n\nUnique Co-Living ID: ${d.colivingUniqueId}\n(Share this ID with the member to activate their Co-Living Portal.)`);
        document.getElementById("clResidentForm").reset();
        document.getElementById("clJoinDate").value = new Date().toISOString().split("T")[0];
        closeModal("colivingResidentModal");
        loadBuilding();
        loadClResidents();
    } else {
        showToast(d.error || "Admission failed!", true);
    }
}

async function viewClProof(id) {
    const res = await fetch(`/api/coliving/residents/${id}/proof?propertyId=${user.propertyId}`);
    const d = await res.json();
    document.getElementById("proofModalTitle").innerText = "Identity Proof Preview";
    const viewer = !d.idProofData ? "<p>No ID proof uploaded.</p>" :
        (d.idProofData.startsWith("data:application/pdf")
            ? `<iframe src="${d.idProofData}" width="100%" height="300px"></iframe>`
            : `<img src="${d.idProofData}" style="max-width:100%; border-radius:8px;">`);
    document.getElementById("proofContent").innerHTML = `<p style="margin-bottom:10px;"><strong>${d.fullName}</strong> (${d.colivingUniqueId})</p>${viewer}`;
    document.getElementById("proofModal").style.display = "flex";
}

async function vacateClResident(id) {
    if (!confirm("Are you sure you want to mark this member as vacated?")) return;
    await fetch(`/api/coliving/residents/${id}/vacate?propertyId=${user.propertyId}`, { method: "PATCH" });
    showToast("Member vacated! Bed is now available.");
    loadBuilding();
    loadClResidents();
}

// ================= 4. COMMUNITY EVENTS =================
async function loadEvents() {
    const res = await fetch(`/api/coliving/events?propertyId=${user.propertyId}`);
    const list = await res.json();
    document.getElementById("eventsListBox").innerHTML = list.length === 0
        ? `<div class="review-item">No events published yet.</div>`
        : list.map(ev => `
            <div class="review-item">
                <div style="display:flex; justify-content:space-between; align-items:center;">
                    <strong>🎉 ${ev.title} (${ev.category})</strong>
                    <button class="btn-danger-sm" onclick="deleteEvent(${ev.id})">Delete</button>
                </div>
                <div style="font-size:12px; color:#475569; margin-top:4px;">📅 ${ev.eventDate} at ${ev.eventTime} | 📍 ${ev.venue}</div>
                <div style="font-size:12px; margin-top:4px;">👥 <strong>${ev.rsvpCount} Going:</strong> ${ev.rsvpNames || 'None yet'}</div>
            </div>`).join("");
}

async function createEvent(e) {
    e.preventDefault();
    const payload = {
        title: document.getElementById("evTitle").value,
        category: document.getElementById("evCat").value,
        venue: document.getElementById("evVenue").value,
        eventDate: document.getElementById("evDate").value,
        eventTime: document.getElementById("evTime").value,
        description: document.getElementById("evDesc").value,
        propertyId: user.propertyId
    };
    await fetch("/api/coliving/events", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) });
    document.getElementById("eventForm").reset();
    document.getElementById("evDate").value = new Date().toISOString().split("T")[0];
    showToast("Community event published! 🎉");
    loadEvents();
}

async function deleteEvent(id) {
    await fetch(`/api/coliving/events/${id}?propertyId=${user.propertyId}`, { method: "DELETE" });
    loadEvents();
}

// ================= 5. AMENITY SLOTS =================
async function loadAmenitySchedule() {
    const date = document.getElementById("amFilterDate").value;
    const res = await fetch(`/api/coliving/amenities?propertyId=${user.propertyId}&date=${date}`);
    const list = await res.json();
    document.getElementById("amenitiesBody").innerHTML = list.length === 0
        ? `<tr><td colspan="5" style="text-align:center;color:#64748b;padding:20px;">No amenity bookings for ${date}.</td></tr>`
        : list.map(b => `
        <tr>
            <td><strong>${b.amenityName}</strong></td>
            <td>${b.timeSlot}</td>
            <td>${b.residentName} (Suite ${b.roomNumber})</td>
            <td><span class="badge ${b.status === 'BOOKED' ? 'badge-ok' : 'badge-err'}">${b.status}</span></td>
            <td>${b.status === 'BOOKED' ? `<button class="btn-danger-sm" onclick="cancelAmenity(${b.id})">Cancel</button>` : '-'}</td>
        </tr>`).join("");
}

async function cancelAmenity(id) {
    await fetch(`/api/coliving/amenities/${id}/cancel?propertyId=${user.propertyId}`, { method: "PATCH" });
    loadAmenitySchedule();
}

// ================= 6. MAINTENANCE TICKETS =================
async function loadTickets() {
    const res = await fetch(`/api/coliving/tickets?propertyId=${user.propertyId}`);
    const list = await res.json();
    document.getElementById("ticketsBody").innerHTML = list.length === 0
        ? `<tr><td colspan="7" style="text-align:center;color:#64748b;padding:22px;">No maintenance tickets raised yet!</td></tr>`
        : list.map(t => `
        <tr>
            <td><strong>${t.ticketNumber}</strong></td>
            <td>${t.residentName}<br><small>Suite ${t.roomNumber}</small></td>
            <td><strong>${t.category}</strong><br><span class="badge ${t.priority === 'HIGH' ? 'badge-err' : 'badge-warn'}">${t.priority}</span></td>
            <td>${t.description}</td>
            <td>${t.hasPhoto ? `<button class="btn-secondary" onclick="viewTicketPhoto(${t.id})">📷 Photo</button>` : 'No Photo'}</td>
            <td>
                <select id="ticketStatus-${t.id}" style="margin-bottom:4px;">
                    <option value="OPEN" ${t.status === 'OPEN' ? 'selected' : ''}>OPEN</option>
                    <option value="IN_PROGRESS" ${t.status === 'IN_PROGRESS' ? 'selected' : ''}>IN PROGRESS</option>
                    <option value="RESOLVED" ${t.status === 'RESOLVED' ? 'selected' : ''}>RESOLVED</option>
                </select>
                <input type="text" id="ticketRemark-${t.id}" value="${t.ownerRemark || ''}" placeholder="Owner remark...">
            </td>
            <td><button class="btn-primary-sm" onclick="updateTicket(${t.id})">Save</button></td>
        </tr>`).join("");
}

async function viewTicketPhoto(id) {
    const res = await fetch(`/api/coliving/tickets/${id}/photo?propertyId=${user.propertyId}`);
    const d = await res.json();
    document.getElementById("proofModalTitle").innerText = `Ticket ${d.ticketNumber} Photo`;
    document.getElementById("proofContent").innerHTML = `<img src="${d.photoData}" style="max-width:100%; border-radius:8px;">`;
    document.getElementById("proofModal").style.display = "flex";
}

async function updateTicket(id) {
    const status = document.getElementById(`ticketStatus-${id}`).value;
    const ownerRemark = document.getElementById(`ticketRemark-${id}`).value;
    await fetch(`/api/coliving/tickets/${id}/status`, {
        method: "PATCH", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ propertyId: String(user.propertyId), status, ownerRemark })
    });
    showToast("Ticket status updated! 🛠️");
    loadTickets();
}

// ================= 7. FEES, ALERTS & SETTINGS =================
async function loadClFees() {
    const m = document.getElementById("feeMonthFilter").value;
    const y = document.getElementById("feeYearFilter").value;
    const res = await fetch(`/api/coliving/fees?propertyId=${user.propertyId}&month=${m}&year=${y}`);
    const d = await res.json();
    allClFees = d.records;

    document.getElementById("feePaidCount").innerText = d.paidCount;
    document.getElementById("feeUnpaidCount").innerText = d.unpaidCount;
    document.getElementById("feeCollectedSum").innerText = "₹" + d.totalCollected.toLocaleString();
    document.getElementById("feePendingSum").innerText = "₹" + d.totalPending.toLocaleString();

    document.getElementById("clFeesBody").innerHTML = d.records.length === 0
        ? `<tr><td colspan="10" style="text-align:center;color:#64748b;padding:22px;">No bills found. Click "⚡ Generate Monthly Bills"!</td></tr>`
        : d.records.map(f => {
            let badge = `<span class="badge badge-err">${f.status}</span>`;
            if (f.status === "PAID") badge = `<span class="badge badge-ok">PAID</span>`;
            else if (f.status === "PARTIAL") badge = `<span class="badge badge-warn">PARTIAL</span>`;
            else if (f.status === "CARRIED_FORWARD") badge = `<span class="badge badge-info">CARRIED FWD</span>`;
            const canAct = f.status === "PENDING" || f.status === "PARTIAL";
            return `
            <tr>
                <td><strong>${f.billNumber}</strong></td>
                <td><strong>${f.residentName}</strong><br><small>${f.colivingUniqueId} | Suite ${f.roomNumber}</small></td>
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

async function generateClBills() {
    const res = await fetch("/api/coliving/fees/generate", {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ propertyId: user.propertyId, month: parseInt(document.getElementById("genMonth").value), year: parseInt(document.getElementById("genYear").value) })
    });
    const d = await res.json();
    showToast(d.message || d.error);
    loadClFees();
}

function openPayModal(id) {
    const f = allClFees.find(x => x.id === id);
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
    const name = encodeURIComponent(propertyData.propertyName || "StayFlow Co-Living");
    const upiUrl = `upi://pay?pa=${upi}&pn=${name}&am=${amt}&cu=INR`;

    const qrDiv = document.getElementById("upiQrCanvas");
    qrDiv.innerHTML = "";
    new QRCode(qrDiv, { text: upiUrl, width: 160, height: 160 });
    document.getElementById("upiIdHint").innerText = `UPI: ${upi} | Amount: ₹${amt}`;
}

async function submitClPayment() {
    const id = document.getElementById("payFeeId").value;
    const res = await fetch(`/api/coliving/fees/${id}/pay`, {
        method: "POST", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ propertyId: user.propertyId, amount: parseFloat(document.getElementById("payAmount").value), paymentMode: document.getElementById("payMode").value })
    });
    if (res.ok) { showToast("Payment recorded! ✅"); closeModal("payModal"); loadClFees(); }
}

async function triggerAlert(id) {
    const res = await fetch(`/api/coliving/fees/${id}/alert?propertyId=${user.propertyId}`, { method: "POST" });
    const d = await res.json();
    document.getElementById("alertEmailStatus").innerHTML = `📧 Resident Email (${d.residentEmail}): <strong>${d.emailed ? 'Sent ✅' : 'Logged (Configure Gmail SMTP for live mail)'}</strong>`;
    document.getElementById("alertPreviewText").innerText = d.alertText;
    document.getElementById("waResBtn").href = `https://wa.me/91${d.residentPhone}?text=${encodeURIComponent(d.alertText)}`;
    document.getElementById("alertModal").style.display = "flex";
}

async function loadSettings() {
    const res = await fetch(`/api/portal/property/${user.propertyId}`);
    propertyData = await res.json();
    document.getElementById("setClName").value = propertyData.propertyName || "";
    document.getElementById("setPhone").value = propertyData.phone || "";
    document.getElementById("setAddress").value = propertyData.address || "";
    document.getElementById("setUpiId").value = propertyData.upiId || "";
    document.getElementById("setDueDay").value = propertyData.dueDayOfMonth || 5;
}

async function saveSettings(e) {
    e.preventDefault();
    const res = await fetch(`/api/portal/property/${user.propertyId}`, {
        method: "PUT", headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ propertyName: document.getElementById("setClName").value, phone: document.getElementById("setPhone").value, address: document.getElementById("setAddress").value, upiId: document.getElementById("setUpiId").value, dueDayOfMonth: document.getElementById("setDueDay").value })
    });
    if (res.ok) {
        propertyData = await res.json();
        user.propertyName = propertyData.propertyName;
        localStorage.setItem("stayflowUser", JSON.stringify(user));
        document.getElementById("sidebarClName").innerText = propertyData.propertyName;
        showToast("Settings saved! 💾");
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