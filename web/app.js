const CLINIC_SLOTS = [
  "09:00", "09:30", "10:00", "10:30",
  "11:00", "11:30", "12:00", "14:00",
  "14:30", "15:00", "15:30", "16:00"
];

const todayIso = () => new Date().toISOString().split("T")[0];

const state = {
  patients: [],
  occupiedSlots: [],
  currentSlide: 0
};

// ---------------- Theme Toggle ----------------

function applyTheme(theme) {
  document.documentElement.setAttribute("data-theme", theme);
  localStorage.setItem("healora-theme", theme);
  const icon = document.getElementById("themeIcon");
  const label = document.getElementById("themeLabel");
  if (theme === "dark") {
    icon.textContent = "☀️";
    label.textContent = "Light";
  } else {
    icon.textContent = "🌙";
    label.textContent = "Dark";
  }
}

function initTheme() {
  const saved = localStorage.getItem("healora-theme") || "light";
  applyTheme(saved);
  document.getElementById("themeToggle").addEventListener("click", () => {
    const current = document.documentElement.getAttribute("data-theme");
    applyTheme(current === "dark" ? "light" : "dark");
  });
}

// ---------------- Horizontal Showcase Navigation ----------------

function goToSlide(slideId) {
  const track = document.getElementById("showcaseTrack");
  const target = document.getElementById(slideId);
  if (!track || !target) return;

  window.scrollTo({ top: 0, behavior: "smooth" });
  track.scrollTo({ left: target.offsetLeft, behavior: "smooth" });
  const idx = Number(target.dataset.index || 0);
  updateSlideIndicators(idx);
}

function updateSlideIndicators(index) {
  state.currentSlide = index;
  const dots = document.querySelectorAll("#slideDots .dot-btn");
  dots.forEach((dot, i) => dot.classList.toggle("active", i === index));

  const slideId = `slide-${index + 1}`;
  document.querySelectorAll(".nav-link[data-target]").forEach((btn) => {
    btn.classList.toggle("active", btn.dataset.target === slideId);
  });
}

function initNavigation() {
  const track = document.getElementById("showcaseTrack");

  document.querySelectorAll("[data-target]").forEach((el) => {
    el.addEventListener("click", () => goToSlide(el.dataset.target));
  });

  document.querySelectorAll("[data-scroll]").forEach((el) => {
    el.addEventListener("click", () => {
      const target = document.querySelector(el.dataset.scroll);
      if (target) {
        target.scrollIntoView({ behavior: "smooth", block: "start" });
      }
    });
  });

  document.getElementById("brandLink").addEventListener("click", (e) => {
    e.preventDefault();
    goToSlide("slide-1");
  });

  document.getElementById("prevSlideBtn").addEventListener("click", () => {
    const prev = state.currentSlide <= 0 ? 5 : state.currentSlide - 1;
    goToSlide(`slide-${prev + 1}`);
  });

  document.getElementById("nextSlideBtn").addEventListener("click", () => {
    const next = state.currentSlide >= 5 ? 0 : state.currentSlide + 1;
    goToSlide(`slide-${next + 1}`);
  });

  let scrollTimer = null;
  track.addEventListener("scroll", () => {
    clearTimeout(scrollTimer);
    scrollTimer = setTimeout(() => {
      if (track.clientWidth > 0) {
        const idx = Math.round(track.scrollLeft / track.clientWidth);
        updateSlideIndicators(Math.max(0, Math.min(5, idx)));
      }
    }, 60);
  });
}

// ---------------- Typewriter & Micro-Statement Effects ----------------

function initTypewriter() {
  const el = document.getElementById("heroTypewriter");
  if (!el) return;
  if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;

  const words = [
    "Scheduling.",
    "Caring.",
    "Planning.",
    "Tracking.",
    "Coordination.",
    "Attention."
  ];

  let wordIdx = 0;
  let charIdx = words[0].length;
  let deleting = true;

  function tick() {
    const current = words[wordIdx];
    if (deleting) {
      charIdx--;
      el.textContent = current.slice(0, charIdx);
      if (charIdx <= 0) {
        deleting = false;
        wordIdx = (wordIdx + 1) % words.length;
        setTimeout(tick, 320);
        return;
      }
      setTimeout(tick, 55);
    } else {
      charIdx++;
      el.textContent = current.slice(0, charIdx);
      if (charIdx >= current.length) {
        deleting = true;
        setTimeout(tick, 1700);
        return;
      }
      setTimeout(tick, 85);
    }
  }

  setTimeout(tick, 1800);
}

// ---------------- Ambient Aurora & Floating Bokeh Effect ----------------

function initAmbientAuroraEffect() {
  const wrapper = document.getElementById("home");
  const canvas = document.getElementById("ambientCanvas");
  if (!wrapper || !canvas) return;
  if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;

  const ctx = canvas.getContext("2d");
  const GLASS_SELECTOR = ".visual-card, .step-card, .feature-card, .check-item, .preview-table-card";

  const pointer = { x: -999, y: -999, active: false, smoothX: 0, smoothY: 0 };
  const particles = Array.from({ length: 22 }, () => ({
    x: Math.random(),
    y: Math.random(),
    vx: (Math.random() - 0.5) * 0.00035,
    vy: (Math.random() - 0.5) * 0.00035,
    radius: 18 + Math.random() * 44,
    phase: Math.random() * Math.PI * 2,
    speed: 0.0008 + Math.random() * 0.0012,
    tone: Math.random() > 0.5 ? "primary" : "accent"
  }));

  function resize() {
    const rect = wrapper.getBoundingClientRect();
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    canvas.width = rect.width * dpr;
    canvas.height = rect.height * dpr;
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  }

  wrapper.addEventListener("pointermove", (e) => {
    const rect = wrapper.getBoundingClientRect();
    pointer.x = e.clientX - rect.left;
    pointer.y = e.clientY - rect.top;
    if (!pointer.active) {
      pointer.smoothX = pointer.x;
      pointer.smoothY = pointer.y;
      pointer.active = true;
    }
  });

  wrapper.addEventListener("pointerleave", () => {
    pointer.active = false;
  });

  function applyOutsideBoxesClip(wrapperRect) {
    ctx.beginPath();
    ctx.rect(0, 0, wrapperRect.width, wrapperRect.height);
    const boxes = wrapper.querySelectorAll(GLASS_SELECTOR);
    boxes.forEach((box) => {
      const b = box.getBoundingClientRect();
      if (b.width <= 0 || b.height <= 0) return;
      const x = b.left - wrapperRect.left;
      const y = b.top - wrapperRect.top;
      if (x + b.width < 0 || x > wrapperRect.width) return;
      const r = 16;
      if (typeof ctx.roundRect === "function") {
        ctx.roundRect(x, y, b.width, b.height, r);
      } else {
        ctx.rect(x, y, b.width, b.height);
      }
    });
    ctx.clip("evenodd");
  }

  function render(now) {
    const wrapperRect = wrapper.getBoundingClientRect();
    const w = wrapperRect.width;
    const h = wrapperRect.height;
    ctx.clearRect(0, 0, w, h);

    const isDark = document.documentElement.getAttribute("data-theme") === "dark";
    const primaryRgb = isDark ? "116, 198, 157" : "64, 145, 108";   // mint-leaf / sea-green
    const accentRgb = isDark ? "204, 227, 222" : "107, 144, 128";   // frozen-water / jungle-teal

    ctx.save();
    applyOutsideBoxesClip(wrapperRect);

    // 1. Soft drifting bioluminescent bokeh orbs
    for (const p of particles) {
      p.x += p.vx;
      p.y += p.vy;
      if (p.x < -0.1) p.x = 1.1;
      if (p.x > 1.1) p.x = -0.1;
      if (p.y < -0.1) p.y = 1.1;
      if (p.y > 1.1) p.y = -0.1;

      const px = p.x * w;
      const py = p.y * h;
      const pulse = 0.65 + 0.35 * Math.sin(now * p.speed + p.phase);
      const alpha = (isDark ? 0.14 : 0.18) * pulse;
      const rgb = p.tone === "primary" ? primaryRgb : accentRgb;

      const grad = ctx.createRadialGradient(px, py, 0, px, py, p.radius);
      grad.addColorStop(0, `rgba(${rgb}, ${alpha.toFixed(3)})`);
      grad.addColorStop(0.55, `rgba(${rgb}, ${(alpha * 0.45).toFixed(3)})`);
      grad.addColorStop(1, `rgba(${rgb}, 0)`);
      ctx.fillStyle = grad;
      ctx.beginPath();
      ctx.arc(px, py, p.radius, 0, Math.PI * 2);
      ctx.fill();
    }

    // 2. Smooth cursor-following aurora spotlight outside glass boxes
    if (pointer.active) {
      pointer.smoothX += (pointer.x - pointer.smoothX) * 0.12;
      pointer.smoothY += (pointer.y - pointer.smoothY) * 0.12;

      const glowRadius = 210;
      const glowAlpha = isDark ? 0.20 : 0.22;
      const spot = ctx.createRadialGradient(
        pointer.smoothX, pointer.smoothY, 0,
        pointer.smoothX, pointer.smoothY, glowRadius
      );
      spot.addColorStop(0, `rgba(${primaryRgb}, ${glowAlpha})`);
      spot.addColorStop(0.5, `rgba(${accentRgb}, ${(glowAlpha * 0.45).toFixed(3)})`);
      spot.addColorStop(1, `rgba(${primaryRgb}, 0)`);

      ctx.fillStyle = spot;
      ctx.beginPath();
      ctx.arc(pointer.smoothX, pointer.smoothY, glowRadius, 0, Math.PI * 2);
      ctx.fill();
    }

    ctx.restore();
    requestAnimationFrame(render);
  }

  resize();
  window.addEventListener("resize", resize);
  requestAnimationFrame(render);
}

// ---------------- Workspace Tabs ----------------

function switchWorkspaceTab(tabId) {
  document.querySelectorAll(".ws-tab").forEach((btn) => {
    const isActive = btn.dataset.tab === tabId;
    btn.classList.toggle("active", isActive);
    btn.setAttribute("aria-selected", String(isActive));
  });
  document.querySelectorAll(".ws-panel").forEach((panel) => {
    panel.classList.toggle("active", panel.id === tabId);
  });
}

function initWorkspaceTabs() {
  document.querySelectorAll(".ws-tab").forEach((btn) => {
    btn.addEventListener("click", () => switchWorkspaceTab(btn.dataset.tab));
  });
}

// ---------------- Toast Notifications ----------------

function showToast(message, type = "success") {
  const container = document.getElementById("toastContainer");
  const toast = document.createElement("div");
  toast.className = `toast toast-${type}`;
  toast.textContent = message;
  container.appendChild(toast);

  setTimeout(() => {
    toast.remove();
  }, 4500);
}

// ---------------- API Helper ----------------

async function apiRequest(url, options = {}) {
  const response = await fetch(url, {
    headers: { "Content-Type": "application/json" },
    ...options
  });
  const data = await response.json();
  if (!response.ok) {
    const err = new Error(data.message || "Request failed.");
    err.status = response.status;
    err.errorType = data.error || "ERROR";
    throw err;
  }
  return data;
}

// ---------------- Data Loaders ----------------

async function loadDashboard() {
  const data = await apiRequest("/api/dashboard");
  const doctors = data.doctors || [data.doctor];

  if (doctors.length > 1) {
    document.getElementById("doctorName").textContent = `${doctors.length} Clinic Doctors`;
    document.getElementById("doctorMeta").textContent = doctors.map((d) => d.doctorName).join(" • ");
  } else {
    document.getElementById("doctorName").textContent = data.doctor.doctorName;
    document.getElementById("doctorMeta").textContent =
      `${data.doctor.specialization} • ID: ${data.doctor.doctorId}`;
  }

  document.getElementById("heroDoctorName").textContent = data.doctor.doctorName;
  document.getElementById("heroDoctorSpec").textContent =
    `${data.doctor.specialization} • ID: ${data.doctor.doctorId}`;

  const docSelect = document.getElementById("bookingDoctor");
  const prevDoc = docSelect.value;
  docSelect.innerHTML = "";
  doctors.forEach((d) => {
    const opt = document.createElement("option");
    opt.value = d.doctorId;
    opt.textContent = `${d.doctorId} — ${d.doctorName} (${d.specialization})`;
    docSelect.appendChild(opt);
  });
  if (prevDoc && doctors.some((d) => d.doctorId === prevDoc)) {
    docSelect.value = prevDoc;
  }

  document.getElementById("statPatients").textContent = data.stats.totalPatients;
  document.getElementById("statTotalAppointments").textContent = data.stats.totalAppointments;
  document.getElementById("statTodayAppointments").textContent = data.stats.todayAppointments;
  document.getElementById("statCancelledAppointments").textContent = data.stats.cancelledAppointments;

  document.getElementById("heroStatPatients").textContent = data.stats.totalPatients;
  document.getElementById("heroStatToday").textContent = data.stats.todayAppointments;
  document.getElementById("heroStatTotal").textContent = data.stats.totalAppointments;
}

async function loadPatients() {
  const q = document.getElementById("patientSearchInput").value.trim();
  const patients = await apiRequest(`/api/patients?q=${encodeURIComponent(q)}`);
  if (!q) {
    state.patients = patients;
    populatePatientSelect(patients);
  }
  renderPatientsTable(patients);
}

async function loadAllPatientsForDropdown() {
  const patients = await apiRequest("/api/patients");
  state.patients = patients;
  populatePatientSelect(patients);
}

async function loadDailyAppointments() {
  const date = document.getElementById("dailyDatePicker").value || todayIso();
  const data = await apiRequest(`/api/appointments/daily?date=${encodeURIComponent(date)}`);
  renderDailyTable(data.date, data.appointments);

  // Keep Section 5 live showcase synced with today's appointments
  if (date === todayIso()) {
    renderShowcaseDailyPreview(data.appointments);
  } else {
    const todayData = await apiRequest(`/api/appointments/daily?date=${encodeURIComponent(todayIso())}`);
    renderShowcaseDailyPreview(todayData.appointments);
  }
}

async function loadSlotAvailability() {
  const date = document.getElementById("bookingDate").value;
  const doctorId = document.getElementById("bookingDoctor").value || "D001";
  if (!date) {
    state.occupiedSlots = [];
    renderSlotGrid();
    return;
  }
  const data = await apiRequest(
    `/api/appointments/daily?date=${encodeURIComponent(date)}&doctorId=${encodeURIComponent(doctorId)}`
  );
  state.occupiedSlots = data.occupiedSlots || [];
  const docLabel = document.getElementById("bookingDoctor").selectedOptions[0]?.textContent?.split(" (")[0] || doctorId;
  document.getElementById("slotBoxTitle").textContent = `Slot Availability (${docLabel})`;
  renderSlotGrid();
}

async function loadAllAppointments() {
  const q = document.getElementById("apptSearchInput").value.trim();
  const date = document.getElementById("apptFilterDate").value;
  const status = document.getElementById("apptFilterStatus").value;

  const params = new URLSearchParams();
  if (q) params.set("q", q);
  if (date) params.set("date", date);
  if (status && status !== "ALL") params.set("status", status);

  const appointments = await apiRequest(`/api/appointments?${params.toString()}`);
  renderAllAppointmentsTable(appointments);
}

async function refreshAll() {
  await Promise.all([
    loadDashboard(),
    loadAllPatientsForDropdown(),
    loadPatients(),
    loadDailyAppointments(),
    loadAllAppointments(),
    loadSlotAvailability()
  ]);
}

// ---------------- Renderers ----------------

function populatePatientSelect(patients) {
  const select = document.getElementById("bookingPatient");
  const currentValue = select.value;
  select.innerHTML = `<option value="">-- Choose a registered patient --</option>`;

  patients.forEach((p) => {
    const opt = document.createElement("option");
    opt.value = p.patientId;
    opt.textContent = `${p.patientId} — ${p.name} (${p.age}y)`;
    select.appendChild(opt);
  });

  if (currentValue) {
    select.value = currentValue;
  }
}

function renderSlotGrid() {
  const grid = document.getElementById("slotGrid");
  const selectedTime = document.getElementById("bookingTime").value;
  grid.innerHTML = "";

  CLINIC_SLOTS.forEach((slot) => {
    const isOccupied = state.occupiedSlots.includes(slot);
    const btn = document.createElement("button");
    btn.type = "button";
    btn.className = "slot-chip";
    if (isOccupied) btn.classList.add("occupied");
    if (selectedTime === slot) btn.classList.add("selected");
    btn.textContent = slot;
    btn.title = isOccupied ? `Occupied at ${slot}` : `Available at ${slot}`;
    btn.addEventListener("click", () => {
      document.getElementById("bookingTime").value = slot;
      renderSlotGrid();
    });
    grid.appendChild(btn);
  });
}

function renderShowcaseDailyPreview(appointments) {
  const tbody = document.getElementById("showcaseDailyPreview");
  tbody.innerHTML = "";
  if (appointments.length === 0) {
    tbody.innerHTML = `<tr><td colspan="5" class="empty-cell">No appointments scheduled for today yet.</td></tr>`;
    return;
  }
  appointments.slice(0, 5).forEach((a) => {
    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td><strong>${escapeHtml(a.appointmentId)}</strong></td>
      <td>${escapeHtml(a.appointmentTime)}</td>
      <td>${escapeHtml(a.patientName)} (${escapeHtml(a.patientId)})</td>
      <td>${escapeHtml(a.reason)}</td>
      <td><span class="status-badge status-${a.status.toLowerCase()}">${a.status}</span></td>
    `;
    tbody.appendChild(tr);
  });
}

function renderDailyTable(date, appointments) {
  const tbody = document.getElementById("dailyTableBody");
  const scheduledCount = appointments.filter((a) => a.status === "SCHEDULED").length;
  const cancelledCount = appointments.filter((a) => a.status === "CANCELLED").length;
  document.getElementById("dailySummaryText").textContent =
    `${date} — ${scheduledCount} Scheduled, ${cancelledCount} Cancelled`;

  tbody.innerHTML = "";
  if (appointments.length === 0) {
    tbody.innerHTML = `<tr><td colspan="7" class="empty-cell">No appointments scheduled for ${date}.</td></tr>`;
    return;
  }

  appointments.forEach((a) => {
    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td><strong>${escapeHtml(a.appointmentId)}</strong></td>
      <td>${escapeHtml(a.appointmentTime)}</td>
      <td>${escapeHtml(a.patientName)} <span style="color:var(--muted)">(${escapeHtml(a.patientId)})</span></td>
      <td>${escapeHtml(a.doctorName)}</td>
      <td>${escapeHtml(a.reason)}</td>
      <td><span class="status-badge status-${a.status.toLowerCase()}">${a.status}</span></td>
      <td class="no-print">
        ${a.status === "SCHEDULED"
          ? `<button type="button" class="btn-danger-sm" onclick="cancelAppointment('${escapeHtml(a.appointmentId)}')">Cancel</button>`
          : "—"}
      </td>
    `;
    tbody.appendChild(tr);
  });
}

function renderAllAppointmentsTable(appointments) {
  const tbody = document.getElementById("allAppointmentsBody");
  tbody.innerHTML = "";
  if (appointments.length === 0) {
    tbody.innerHTML = `<tr><td colspan="9" class="empty-cell">No matching appointments found.</td></tr>`;
    return;
  }

  appointments.forEach((a) => {
    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td><strong>${escapeHtml(a.appointmentId)}</strong></td>
      <td>${escapeHtml(a.patientId)}</td>
      <td>${escapeHtml(a.patientName)}</td>
      <td>${escapeHtml(a.appointmentDate)}</td>
      <td>${escapeHtml(a.appointmentTime)}</td>
      <td>${escapeHtml(a.doctorName)}</td>
      <td>${escapeHtml(a.reason)}</td>
      <td><span class="status-badge status-${a.status.toLowerCase()}">${a.status}</span></td>
      <td>
        ${a.status === "SCHEDULED"
          ? `<button type="button" class="btn-danger-sm" onclick="cancelAppointment('${escapeHtml(a.appointmentId)}')">Cancel</button>`
          : "—"}
      </td>
    `;
    tbody.appendChild(tr);
  });
}

function renderPatientsTable(patients) {
  const tbody = document.getElementById("patientsTableBody");
  tbody.innerHTML = "";
  if (patients.length === 0) {
    tbody.innerHTML = `<tr><td colspan="5" class="empty-cell">No matching patients found.</td></tr>`;
    return;
  }

  patients.forEach((p) => {
    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td><strong>${escapeHtml(p.patientId)}</strong></td>
      <td>${escapeHtml(p.name)}</td>
      <td>${p.age}</td>
      <td>${escapeHtml(p.phoneNumber)}</td>
      <td>
        <button type="button" class="btn-book-sm" onclick="selectPatientForBooking('${escapeHtml(p.patientId)}')">
          Select to Book
        </button>
        <button type="button" class="btn-danger-sm" onclick="deletePatient('${escapeHtml(p.patientId)}')">
          Delete
        </button>
      </td>
    `;
    tbody.appendChild(tr);
  });
}

// ---------------- User Actions ----------------

async function handleRegisterPatient(event) {
  event.preventDefault();
  const name = document.getElementById("patientName").value.trim();
  const age = document.getElementById("patientAge").value.trim();
  const phoneNumber = document.getElementById("patientPhone").value.trim();
  const saveMode = document.querySelector('input[name="patientSaveMode"]:checked')?.value !== "false";

  try {
    const created = await apiRequest("/api/patients", {
      method: "POST",
      body: JSON.stringify({ name, age, phoneNumber, save: saveMode })
    });

    if (!saveMode) {
      showToast(`Not Saved (Validation Passed): ${created.name}, Age ${created.age}, Phone ${created.phoneNumber}.`, "warning");
      return;
    }

    document.getElementById("patientForm").reset();
    showToast(`Patient saved: ${created.name} (${created.patientId})`, "success");
    await refreshAll();
    document.getElementById("bookingPatient").value = created.patientId;
  } catch (err) {
    showToast(err.message, "error");
  }
}

async function handleBookAppointment(event) {
  event.preventDefault();
  const patientId = document.getElementById("bookingPatient").value;
  const doctorId = document.getElementById("bookingDoctor").value;
  const date = document.getElementById("bookingDate").value;
  const time = document.getElementById("bookingTime").value;
  const reason = document.getElementById("bookingReason").value.trim();
  const saveMode = document.querySelector('input[name="bookingSaveMode"]:checked')?.value !== "false";

  try {
    const created = await apiRequest("/api/appointments", {
      method: "POST",
      body: JSON.stringify({ patientId, doctorId, date, time, reason, save: saveMode })
    });

    if (!saveMode) {
      showToast(
        `Not Saved (Slot Available): ${created.doctorName} is free on ${created.appointmentDate} at ${created.appointmentTime}.`,
        "warning"
      );
      return;
    }

    document.getElementById("bookingReason").value = "";
    showToast(
      `Appointment ${created.appointmentId} saved with ${created.doctorName} on ${created.appointmentDate} at ${created.appointmentTime}.`,
      "success"
    );
    document.getElementById("dailyDatePicker").value = created.appointmentDate;
    await refreshAll();
  } catch (err) {
    const toastType = err.status === 409 ? "warning" : "error";
    showToast(err.message, toastType);
  }
}

async function cancelAppointment(appointmentId) {
  try {
    const updated = await apiRequest(`/api/appointments/${encodeURIComponent(appointmentId)}/cancel`, {
      method: "POST"
    });
    showToast(`Appointment ${updated.appointmentId} has been cancelled. Time slot is now free.`, "success");
    await refreshAll();
  } catch (err) {
    showToast(err.message, "error");
  }
}

async function deletePatient(patientId) {
  try {
    const removed = await apiRequest(`/api/patients/${encodeURIComponent(patientId)}`, {
      method: "DELETE"
    });
    const select = document.getElementById("bookingPatient");
    if (select.value === removed.patientId) {
      select.value = "";
    }
    showToast(`Patient ${removed.name} (${removed.patientId}) deleted.`, "success");
    await refreshAll();
  } catch (err) {
    showToast(err.message, "error");
  }
}

function selectPatientForBooking(patientId) {
  switchWorkspaceTab("tab-booking");
  const select = document.getElementById("bookingPatient");
  select.value = patientId;
  select.focus();
  showToast(`Selected patient ${patientId} in the booking form.`, "success");
}

function escapeHtml(text) {
  return String(text)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

// ---------------- Initialization ----------------

document.addEventListener("DOMContentLoaded", () => {
  initTheme();
  initNavigation();
  initTypewriter();
  initAmbientAuroraEffect();
  initWorkspaceTabs();

  const today = todayIso();
  document.getElementById("bookingDate").value = today;
  document.getElementById("bookingDate").min = today;
  document.getElementById("bookingTime").value = "10:00";
  document.getElementById("dailyDatePicker").value = today;

  document.getElementById("patientForm").addEventListener("submit", handleRegisterPatient);
  document.getElementById("bookingForm").addEventListener("submit", handleBookAppointment);

  document.getElementById("bookingDoctor").addEventListener("change", loadSlotAvailability);
  document.getElementById("bookingDate").addEventListener("change", loadSlotAvailability);
  document.getElementById("bookingTime").addEventListener("input", renderSlotGrid);

  document.getElementById("clearPatientBtn").addEventListener("click", () => {
    document.getElementById("patientForm").reset();
    showToast("Patient form cleared (nothing saved).", "warning");
  });

  document.getElementById("clearBookingBtn").addEventListener("click", () => {
    document.getElementById("bookingPatient").value = "";
    document.getElementById("bookingReason").value = "";
    document.getElementById("bookingDate").value = today;
    document.getElementById("bookingTime").value = "10:00";
    loadSlotAvailability();
    showToast("Booking form cleared (nothing saved).", "warning");
  });

  document.getElementById("dailyDatePicker").addEventListener("change", loadDailyAppointments);
  document.getElementById("todayBtn").addEventListener("click", () => {
    document.getElementById("dailyDatePicker").value = todayIso();
    loadDailyAppointments();
  });
  document.getElementById("printReportBtn").addEventListener("click", () => window.print());

  document.getElementById("apptSearchInput").addEventListener("input", loadAllAppointments);
  document.getElementById("apptFilterDate").addEventListener("change", loadAllAppointments);
  document.getElementById("apptFilterStatus").addEventListener("change", loadAllAppointments);
  document.getElementById("clearFiltersBtn").addEventListener("click", () => {
    document.getElementById("apptSearchInput").value = "";
    document.getElementById("apptFilterDate").value = "";
    document.getElementById("apptFilterStatus").value = "ALL";
    loadAllAppointments();
  });

  document.getElementById("patientSearchInput").addEventListener("input", loadPatients);

  refreshAll().catch((err) => showToast("Failed to load clinic data: " + err.message, "error"));
});
