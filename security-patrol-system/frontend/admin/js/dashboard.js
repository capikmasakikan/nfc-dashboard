// API 
const API_URL = 'http://localhost:9090';

let adminUsername;
let allPatrols = [];

document.addEventListener('DOMContentLoaded', () => {
    checkAuth();
    loadAdminInfo();
    loadDashboardData();
    setupEventListeners();
});


function checkAuth() {
    const adminId = sessionStorage.getItem('adminId');
    adminUsername = sessionStorage.getItem('adminUsername');

    if (!adminId || !adminUsername) {
        window.location.href = 'login.html';
    }
}


function loadAdminInfo() {
    const fullName = sessionStorage.getItem('adminFullName') || adminUsername;
    document.getElementById('adminName').textContent = fullName;
}


function setupEventListeners() {
    document.getElementById('refreshBtn')
        .addEventListener('click', loadDashboardData);

    document.getElementById('logoutBtn')
        .addEventListener('click', handleLogout);
}

// Load dashboard data
async function loadDashboardData() {
    await Promise.all([
        loadStatistics(),
        loadRecentPatrols()
    ]);
}

// Load statistics
async function loadStatistics() {
    try {
        // Guards
        const guardsResponse = await fetch(`${API_URL}/api/guards`);
        const guards = await guardsResponse.json();
        document.getElementById('totalGuards').textContent = guards.length;

        // Checkpoints
        const checkpointsResponse = await fetch(`${API_URL}/api/checkpoints`);
        const checkpoints = await checkpointsResponse.json();
        document.getElementById('totalCheckpoints').textContent = checkpoints.length;

        // Patrols (ADMIN)
        const patrolsResponse = await fetch(`${API_URL}/api/patrols/admin`);
        const patrols = await patrolsResponse.json();
        document.getElementById('totalPatrols').textContent = patrols.length;

        // Today's patrols
        const today = new Date().toDateString();
        const todayPatrols = patrols.filter(p => {
            return new Date(p.scanTime).toDateString() === today;
        });
        document.getElementById('todayPatrols').textContent = todayPatrols.length;

    } catch (error) {
        console.error('Error loading statistics:', error);
    }
}

// Load patrol list
async function loadRecentPatrols() {
    try {
        document.getElementById('loading').style.display = 'block';
        document.getElementById('tableContainer').style.display = 'none';
        document.getElementById('noData').style.display = 'none';

        const response = await fetch(`${API_URL}/api/patrols/admin`);
        allPatrols = await response.json();

        document.getElementById('loading').style.display = 'none';

        if (allPatrols.length === 0) {
            document.getElementById('noData').style.display = 'block';
        } else {
            displayPatrols(allPatrols); 
            document.getElementById('tableContainer').style.display = 'block';
        }

    } catch (error) {
        console.error('Error loading patrols:', error);
        document.getElementById('loading').style.display = 'none';
        alert('Error loading patrol data');
    }
}

// show patrol table
function displayPatrols(patrols) {
    const tbody = document.getElementById('patrolsTableBody');
    tbody.innerHTML = '';

    patrols.forEach(patrol => {
        const row = document.createElement('tr');
        const scanTime = new Date(patrol.scanTime);

        row.innerHTML = `
            <td>${patrol.patrolId}</td>
            <td><strong>${patrol.guardName ?? '-'}</strong></td>
            <td>${patrol.checkpointName ?? '-'}</td>
            <td>${patrol.building ?? '-'}</td>
            <td>${patrol.floor ?? '-'}</td>
            <td>${scanTime.toLocaleString()}</td>
        `;

        tbody.appendChild(row);
    });
}

// Live search filter
document.getElementById('searchInput').addEventListener('input', function () {
    const keyword = this.value.toLowerCase();

    const filtered = allPatrols.filter(patrol =>
        (patrol.guardName ?? '').toLowerCase().includes(keyword) ||
        (patrol.checkpointName ?? '').toLowerCase().includes(keyword)
    );

    displayPatrols(filtered);
});

// Date filter
function applyDateFilter() {
    const start = document.getElementById('startDate').value;
    const end = document.getElementById('endDate').value;

    let filtered = allPatrols;

    if (start) {
        const startDate = new Date(start);
        filtered = filtered.filter(p =>
            new Date(p.scanTime) >= startDate
        );
    }

    if (end) {
        const endDate = new Date(end);
        endDate.setHours(23, 59, 59, 999); // include whole day
        filtered = filtered.filter(p =>
            new Date(p.scanTime) <= endDate
        );
    }

    displayPatrols(filtered);
}

function resetFilters() {
    document.getElementById('startDate').value = '';
    document.getElementById('endDate').value = '';
    document.getElementById('searchInput').value = '';

    displayPatrols(allPatrols);
}

// Export to CSV
function exportCSV() {
    if (allPatrols.length === 0) {
        alert("No patrol data to export");
        return;
    }

    // CSV header
    let csv = "Patrol ID,Guard,Checkpoint,Building,Floor,Scan Time\n";

    // Use currently displayed rows (filtered)
    const rows = document.querySelectorAll("#patrolsTableBody tr");

    rows.forEach(row => {
        const cols = row.querySelectorAll("td");
        const values = Array.from(cols).map(td =>
            `"${td.innerText.replace(/"/g, '""')}"`
        );
        csv += values.join(",") + "\n";
    });

    // Create file
    const blob = new Blob([csv], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);

    // Download
    const link = document.createElement("a");
    link.href = url;
    link.download = `patrol_report_${new Date().toISOString().slice(0,10)}.csv`;
    link.click();

    URL.revokeObjectURL(url);
}



function handleLogout() {
    if (confirm('Are you sure you want to logout?')) {
        sessionStorage.clear();
        window.location.href = 'login.html';
    }
}
