document.addEventListener("DOMContentLoaded", () => {
    loadDashboard();

    async function loadDashboard() {
        const recentBody = document.getElementById("recentEmployeesBody");
        const deptBody = document.getElementById("departmentSummaryBody");

        try {
            const data = await window.EMS.emsFetch("api/dashboard");

            document.getElementById("totalEmployeesValue").textContent = data.totalEmployees ?? 0;
            document.getElementById("activeEmployeesValue").textContent = data.activeEmployees ?? 0;
            document.getElementById("totalDepartmentsValue").textContent = data.totalDepartments ?? 0;

            const recent = data.recentEmployees || [];
            if (recent.length === 0) {
                recentBody.innerHTML =
                    '<tr><td colspan="6" class="empty-state">No employees found. Add your first employee from the Employees page.</td></tr>';
            } else {
                recentBody.innerHTML = recent.map((emp) => `
                    <tr>
                        <td><span class="code-pill">${window.EMS.escapeHtml(emp.empCode)}</span></td>
                        <td>
                            <div class="emp-cell-main">${window.EMS.escapeHtml(emp.fullName)}</div>
                            <div class="emp-cell-sub">${window.EMS.escapeHtml(emp.email)}</div>
                        </td>
                        <td>${window.EMS.escapeHtml(emp.departmentName)}</td>
                        <td>${window.EMS.escapeHtml(emp.designation)}</td>
                        <td>${window.EMS.escapeHtml(emp.joiningDate)}</td>
                        <td>${window.EMS.statusBadgeHtml(emp.status)}</td>
                    </tr>
                `).join("");
            }

            const departments = data.departments || [];
            if (departments.length === 0) {
                deptBody.innerHTML = '<p class="emp-cell-sub">No departments configured yet.</p>';
            } else {
                const maxCount = Math.max(1, ...departments.map((d) => d.employeeCount || 0));
                deptBody.innerHTML = '<div class="dept-bar-list">' + departments.map((dept) => {
                    const count = dept.employeeCount || 0;
                    const pct = Math.round((count / maxCount) * 100);
                    return `
                        <div>
                            <div class="dept-bar-item-header">
                                <span>${window.EMS.escapeHtml(dept.name)} (${window.EMS.escapeHtml(dept.code)})</span>
                                <span>${count}</span>
                            </div>
                            <div class="dept-bar-track">
                                <div class="dept-bar-fill" style="width: ${pct}%"></div>
                            </div>
                        </div>
                    `;
                }).join("") + "</div>";
            }
        } catch (err) {
            if (err.message !== "Unauthorized") {
                window.EMS.showToast(err.message || "Failed to load dashboard.", "error");
                recentBody.innerHTML =
                    '<tr><td colspan="6" class="empty-state">Unable to load dashboard data.</td></tr>';
            }
        }
    }
});
