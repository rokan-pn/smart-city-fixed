// ==================== CONFIG ====================
const API_URL = '/api';

// PWA Service Worker
if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => {
        navigator.serviceWorker.register('/sw.js').catch(() => {});
    });
}

// ==================== AUTH HELPERS ====================
function getToken() { return localStorage.getItem('token'); }
function getRole()  { return localStorage.getItem('role'); }
function getName()  { return localStorage.getItem('name'); }

// Safe fetch - no Content-Type override for FormData
async function apiFetch(endpoint, options = {}) {
    const headers = { 'Authorization': 'Bearer ' + getToken() };
    if (!(options.body instanceof FormData)) {
        headers['Content-Type'] = 'application/json';
    }
    const res = await fetch(API_URL + endpoint, {
        ...options,
        headers: { ...headers, ...options.headers }
    });
    return res;
}

// ==================== LOGIN ====================
async function login() {
    const email    = document.getElementById('email').value.trim();
    const password = document.getElementById('password').value;
    const errDiv   = document.getElementById('loginError');
    const btn      = document.getElementById('loginBtn');

    if (!email || !password) {
        showError(errDiv, 'تکایە هەموو خانەکان پڕ بکەرەوە');
        return;
    }

    setLoading(btn, true);
    errDiv.classList.add('d-none');

    try {
        const res = await fetch(API_URL + '/auth/login', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ email, password })
        });

        const data = await res.json();

        if (res.ok) {
            localStorage.setItem('token', data.token);
            localStorage.setItem('role',  data.role);
            localStorage.setItem('name',  data.name);
            localStorage.setItem('email', data.email);
            window.location.href = 'dashboard.html';
        } else {
            showError(errDiv, data.message || 'ئیمەیڵ یان پاسۆرد هەڵەیە');
        }
    } catch (err) {
        showError(errDiv, 'کێشەی پەیوەندی. تکایە دووبارە هەوڵ بدەرەوە.');
    } finally {
        setLoading(btn, false);
    }
}

// ==================== REGISTER ====================
async function register() {
    const name     = document.getElementById('regName').value.trim();
    const email    = document.getElementById('regEmail').value.trim();
    const password = document.getElementById('regPassword').value;
    const role     = document.getElementById('regRole').value;
    const errDiv   = document.getElementById('registerError');
    const sucDiv   = document.getElementById('registerSuccess');
    const btn      = document.getElementById('registerBtn');

    if (!name || !email || !password) {
        showError(errDiv, 'تکایە هەموو خانەکان پڕ بکەرەوە');
        return;
    }

    setLoading(btn, true);
    errDiv.classList.add('d-none');
    sucDiv.classList.add('d-none');

    try {
        const res = await fetch(API_URL + '/auth/signup', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ name, email, password, role })
        });

        const data = await res.json();

        if (res.ok) {
            sucDiv.textContent = data.message || 'تۆمارکردن سەرکەوتوو بوو! تکایە بچۆ ژوورەوە.';
            sucDiv.classList.remove('d-none');
            document.getElementById('regName').value = '';
            document.getElementById('regEmail').value = '';
            document.getElementById('regPassword').value = '';
        } else {
            showError(errDiv, data.message || 'تۆمارکردن شکستی هێنا');
        }
    } catch (err) {
        showError(errDiv, 'کێشەی پەیوەندی. تکایە دووبارە هەوڵ بدەرەوە.');
    } finally {
        setLoading(btn, false);
    }
}

// ==================== LOGOUT ====================
function logout() {
    localStorage.clear();
    window.location.href = '/';
}

// ==================== DASHBOARD INIT ====================
var map;
var markers = [];

document.addEventListener('DOMContentLoaded', function() {
    if (!document.getElementById('map')) return;

    const token = getToken();
    if (!token) { window.location.href = '/'; return; }

    const name = getName();
    const role = getRole();
    const nameEl    = document.getElementById('userName');
    const avatarEl  = document.getElementById('userAvatar');
    const roleBadge = document.getElementById('userRoleBadge');

    if (nameEl)    nameEl.textContent = name || 'کاربەر';
    if (avatarEl)  avatarEl.textContent = (name || 'U').charAt(0).toUpperCase();
    if (roleBadge) {
        const roleMap = {
            'CITIZEN':     '🏠 هاوڵاتی',
            'EMPLOYEE':    '👔 کارمەند',
            'MANAGER':     '👑 بەڕێوەبەر',
            'SUPER_ADMIN': '⚡ ئەدمین'
        };
        roleBadge.textContent = roleMap[role] || role;
    }

    // Show role-specific UI
    if (role === 'CITIZEN') {
        const ca = document.getElementById('citizenActions');
        const mh = document.getElementById('mapHint');
        if (ca) ca.style.display = 'block';
        if (mh) mh.style.display = 'inline';
    }
    if (role === 'MANAGER' || role === 'SUPER_ADMIN') {
        const ma = document.getElementById('managerActions');
        if (ma) ma.style.display = 'block';
        loadEmployees();
    }

    // Init map
    map = L.map('map').setView([36.19, 44.01], 13);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        attribution: '© OpenStreetMap'
    }).addTo(map);

    // Map click for citizen
    var selectedMarker;
    map.on('click', function(e) {
        if (getRole() !== 'CITIZEN') return;
        if (selectedMarker) map.removeLayer(selectedMarker);
        selectedMarker = L.marker(e.latlng, {
            icon: L.divIcon({ className: 'selected-marker', html: '<i class="fas fa-map-marker-alt" style="color:#e74c3c;font-size:28px;"></i>' })
        }).addTo(map);
        const locEl = document.getElementById('compLoc');
        if (locEl) locEl.value = e.latlng.lat.toFixed(5) + '، ' + e.latlng.lng.toFixed(5);
        window.selectedLat = e.latlng.lat;
        window.selectedLng = e.latlng.lng;
    });

    loadStats();
    loadComplaints();
    loadPendingComplaints();
});

// ==================== STATS ====================
async function loadStats() {
    try {
        const res = await apiFetch('/complaints/stats');
        if (!res.ok) return;
        const data = await res.json();
        const set = (id, val) => { const el = document.getElementById(id); if (el) el.textContent = val ?? '-'; };
        set('statTotal',    data.TOTAL);
        set('statPending',  data.PENDING);
        set('statProgress', data.IN_PROGRESS);
        set('statResolved', data.RESOLVED);
    } catch (e) {}
}

// ==================== LOAD COMPLAINTS ====================
async function loadComplaints() {
    const role   = getRole();
    const filter = document.getElementById('statusFilter')?.value || 'ALL';
    const params = filter !== 'ALL' ? `?status=${filter}` : '';

    let endpoint;
    if      (role === 'CITIZEN')  endpoint = '/complaints/my'       + params;
    else if (role === 'EMPLOYEE') endpoint = '/complaints/assigned'  + params;
    else                          endpoint = '/complaints/all'       + params;

    const table = document.getElementById('complaintTable');

    try {
        const res = await apiFetch(endpoint);
        if (!res.ok) { if (res.status === 401) logout(); return; }
        const data = await res.json();

        // Clear map markers
        markers.forEach(m => map.removeLayer(m));
        markers = [];

        if (!data.length) {
            table.innerHTML = `<tr><td colspan="7" class="text-center py-5 text-muted">
                <i class="fas fa-inbox fa-2x d-block mb-2"></i>هیچ سکاڵایەک نەدۆزرایەوە
            </td></tr>`;
            return;
        }

        table.innerHTML = data.map(c => `
            <tr>
                <td><span class="complaint-id">#${c.id}</span></td>
                <td>
                    <div class="complaint-title">${escHtml(c.title)}</div>
                    <div class="complaint-desc">${escHtml((c.description || '').substring(0, 60))}${(c.description || '').length > 60 ? '...' : ''}</div>
                </td>
                <td><span class="status-badge status-${(c.status||'').toLowerCase()}">${statusLabel(c.status)}</span></td>
                <td class="complaint-date">${formatDate(c.createdAt)}</td>

<td>
    ${c.videoUrl
        ? `<video src="${c.videoUrl}" style="width:80px;height:48px;object-fit:cover;border-radius:6px;" controls></video>`
        : c.imageUrl
        ? `<a href="${c.imageUrl}" target="_blank">
             <img src="${c.imageUrl}" alt="وێنە" style="width:48px;height:48px;object-fit:cover;border-radius:6px;border:1px solid #ddd;">
           </a>`
        : '<span class="text-muted">-</span>'}
</td>


                <td>
                    ${c.latitude ? `<button class="btn btn-sm btn-map" onclick="flyTo(${c.latitude},${c.longitude})">
                        <i class="fas fa-map-marker-alt"></i>
                    </button>` : '<span class="text-muted">-</span>'}
                </td>
                <td>
                    ${role !== 'CITIZEN'
                        ? `<button class="btn btn-sm btn-update" onclick="openStatusModal(${c.id})">
                             <i class="fas fa-edit me-1"></i>نوێکردن
                           </button>`
                        : `<span class="status-badge status-${(c.status||'').toLowerCase()}">${statusLabel(c.status)}</span>`}
                </td>
            </tr>
        `).join('');

        // Add to map
        data.forEach(c => {
            if (c.latitude && c.longitude) {
                const color = statusColor(c.status);
                const icon = L.divIcon({
                    className: '',
                    html: `<i class="fas fa-map-marker-alt" style="color:${color};font-size:26px;"></i>`,
                    iconSize: [26, 26],
                    iconAnchor: [13, 26]
                });
                const m = L.marker([c.latitude, c.longitude], { icon })
                    .addTo(map)
                    .bindPopup(`<b>${escHtml(c.title)}</b><br>
                        <span style="color:${color}">${statusLabel(c.status)}</span><br>
                        ${formatDate(c.createdAt)}
                        ${c.imageUrl ? `<br><img src="${c.imageUrl}" style="width:100px;margin-top:4px;border-radius:4px;">` : ''}`);
                markers.push(m);
            }
        });

        if (markers.length > 0) {
            const group = new L.featureGroup(markers);
            map.fitBounds(group.getBounds().pad(0.1));
        }

    } catch (err) {
        if (table) table.innerHTML = `<tr><td colspan="7" class="text-center text-danger py-3">
            <i class="fas fa-exclamation-triangle me-2"></i>کێشەی بارکردن
        </td></tr>`;
    }
}

function flyTo(lat, lng) {
    map.flyTo([lat, lng], 16, { duration: 1 });
}

// ==================== SUBMIT COMPLAINT ====================
async function submitComplaint() {
    const title  = document.getElementById('compTitle').value.trim();
    const desc   = document.getElementById('compDesc').value.trim();
    const img    = document.getElementById('compImg').files[0];
    const vid = document.getElementById('compVid')?.files[0];
    const errDiv = document.getElementById('submitError');
    const sucDiv = document.getElementById('submitSuccess');
    const btn    = document.getElementById('submitBtn');


    errDiv?.classList.add('d-none');
    sucDiv?.classList.add('d-none');

    if (!title) { showError(errDiv, 'ناونیشانی سکاڵا پێویستە'); return; }
    if (!window.selectedLat) { showError(errDiv, 'تکایە شوێنێک لەسەر نەخشە هەڵبژێرە'); return; }

    const formData = new FormData();
    formData.append('title',       title);
    formData.append('description', desc);
    formData.append('latitude',    window.selectedLat);
    formData.append('longitude',   window.selectedLng);
    if (img) formData.append('image', img);
    if (vid) formData.append('video', vid);
    
    setLoading(btn, true);

    try {
        const res  = await apiFetch('/complaints', { method: 'POST', body: formData });
        const data = await res.json();

        if (res.ok) {
            if (sucDiv) { sucDiv.textContent = data.message || 'سکاڵاکەت بەسەرکەوتوویی نێردرا!'; sucDiv.classList.remove('d-none'); }
            document.getElementById('compTitle').value = '';
            document.getElementById('compDesc').value  = '';
            document.getElementById('compImg').value   = '';
            document.getElementById('compLoc').value   = '';
            window.selectedLat = null;
            window.selectedLng = null;
            setTimeout(() => { loadComplaints(); loadStats(); }, 1000);
        } else {
            showError(errDiv, data.message || 'ناردن شکستی هێنا');
        }
    } catch (e) {
        showError(errDiv, 'کێشەی پەیوەندی');
    } finally {
        setLoading(btn, false);
    }
}

// ==================== STATUS UPDATE ====================
function openStatusModal(id) {
    document.getElementById('modalComplaintId').value = id;
    const modal = new bootstrap.Modal(document.getElementById('statusModal'));
    modal.show();
}

async function setStatus(status) {
    const id = document.getElementById('modalComplaintId').value;
    try {
        await apiFetch(`/complaints/${id}/status?status=${status}`, { method: 'PUT' });
        bootstrap.Modal.getInstance(document.getElementById('statusModal')).hide();
        loadComplaints();
        loadStats();
        loadPendingComplaints();
    } catch (e) {}
}

// ==================== ASSIGN (MANAGER) ====================
async function loadEmployees() {
    try {
        const res = await apiFetch('/complaints/employees');
        if (!res.ok) return;
        const emps = await res.json();
        const sel  = document.getElementById('assignEmployeeId');
        if (sel) sel.innerHTML = emps.map(e => `<option value="${e.id}">${e.name}</option>`).join('');
    } catch (e) {}
}

async function loadPendingComplaints() {
    const role = getRole();
    if (role !== 'MANAGER' && role !== 'SUPER_ADMIN') return;
    try {
        const res  = await apiFetch('/complaints/all?status=PENDING');
        if (!res.ok) return;
        const data = await res.json();
        const sel  = document.getElementById('assignComplaintId');
        if (sel) {
            sel.innerHTML = data.length
                ? data.map(c => `<option value="${c.id}">#${c.id} - ${escHtml(c.title)}</option>`).join('')
                : '<option disabled>هیچ سکاڵایەکی چاوەڕوان نیە</option>';
        }
    } catch (e) {}
}

async function assignComplaint() {
    const complaintId = document.getElementById('assignComplaintId').value;
    const employeeId  = document.getElementById('assignEmployeeId').value;
    if (!complaintId || !employeeId) return;
    try {
        const res  = await apiFetch(`/complaints/${complaintId}/assign?employeeId=${employeeId}`, { method: 'PUT' });
        const data = await res.json();
        alert(data.message || 'دیاریکرا');
        loadComplaints();
        loadStats();
        loadPendingComplaints();
    } catch (e) {}
}

// ==================== HELPERS ====================
function showError(el, msg) {
    if (!el) return;
    el.textContent = msg;
    el.classList.remove('d-none');
}

function setLoading(btn, loading) {
    if (!btn) return;
    btn.disabled = loading;
    btn.querySelector('.btn-text')?.classList.toggle('d-none', loading);
    btn.querySelector('.btn-loader')?.classList.toggle('d-none', !loading);
}

function formatDate(dt) {
    if (!dt) return '-';
    return new Date(dt).toLocaleDateString('ku', { year: 'numeric', month: 'short', day: 'numeric' });
}

function statusLabel(s) {
    const m = { PENDING: '⏳ چاوەڕوانکردن', IN_PROGRESS: '🔄 دەستکاری', RESOLVED: '✅ چارەسەرکراو', REJECTED: '❌ ڕەتکراوە' };
    return m[s] || s;
}

function statusColor(s) {
    const m = { PENDING: '#f59e0b', IN_PROGRESS: '#3b82f6', RESOLVED: '#10b981', REJECTED: '#ef4444' };
    return m[s] || '#666';
}

function escHtml(str) {
    if (!str) return '';
    return str.replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;').replace(/"/g,'&quot;');
}