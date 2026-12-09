document.addEventListener("DOMContentLoaded", () => {
    const searchInput = document.getElementById("searchInput");
    const departmentFilter = document.getElementById("departmentFilter");
    const statusFilter = document.getElementById("statusFilter");
    const resetFilterBtn = document.getElementById("resetFilterBtn");
    const addEmployeeBtn = document.getElementById("addEmployeeBtn");
    const employeesTableBody = document.getElementById("employeesTableBody");
    const employeeCountBadge = document.getElementById("employeeCountBadge");

    const employeeForm = document.getElementById("employeeForm");
    const employeeModalTitle = document.getElementById("employeeModalTitle");
    const saveEmployeeBtn = document.getElementById("saveEmployeeBtn");
    const empRecordIdInput = document.getElementById("empRecordId");
    const departmentSelect = document.getElementById("departmentId");

    const viewEmployeeBody = document.getElementById("viewEmployeeBody");
    const editFromViewBtn = document.getElementById("editFromViewBtn");
    const deleteEmployeeText = document.getElementById("deleteEmployeeText");
    const confirmDeleteEmployeeBtn = document.getElementById("confirmDeleteEmployeeBtn");

    let currentEmployees = [];
    let pendingDeleteId = null;
    let viewedEmployee = null;
    let searchTimer = null;

    loadDepartments().then(loadEmployees);

    searchInput.addEventListener("input", () => {
        clearTimeout(searchTimer);
        searchTimer = setTimeout(loadEmployees, 250);
    });

    departmentFilter.addEventListener("change", loadEmployees);
    statusFilter.addEventListener("change", loadEmployees);

    resetFilterBtn.addEventListener("click", () => {
        searchInput.value = "";
        departmentFilter.value = "";
        statusFilter.value = "";
        loadEmployees();
    });

    addEmployeeBtn.addEventListener("click", () => {
        employeeForm.reset();
        empRecordIdInput.value = "";
        document.getElementById("status").value = "Active";
        employeeModalTitle.textContent = "Add New Employee";
        saveEmployeeBtn.textContent = "Add Employee";
        window.EMS.openModal("employeeModal");
    });

    employeeForm.addEventListener("submit", async (e) => {
        e.preventDefault();
        const formData = new FormData(employeeForm);
        const params = new URLSearchParams();
        for (const [k, v] of formData.entries()) {
            params.append(k, String(v).trim());
        }

        const isEdit = Boolean(empRecordIdInput.value);
        saveEmployeeBtn.disabled = true;
        saveEmployeeBtn.textContent = isEdit ? "Updating..." : "Saving...";

        try {
            const data = await window.EMS.emsFetch("api/employees", {
                method: isEdit ? "PUT" : "POST",
                headers: { "Content-Type": "application/x-www-form-urlencoded" },
                body: params.toString()
            });
            window.EMS.closeModal("employeeModal");
            window.EMS.showToast(data.message || "Employee saved.", "success");
            await loadEmployees();
        } catch (err) {
            if (err.message !== "Unauthorized") {
                window.EMS.showToast(err.message, "error");
            }
        } finally {
            saveEmployeeBtn.disabled = false;
            saveEmployeeBtn.textContent = isEdit ? "Update Employee" : "Add Employee";
        }
    });

    editFromViewBtn.addEventListener("click", () => {
        if (!viewedEmployee) return;
        window.EMS.closeModal("viewEmployeeModal");
        openEditModal(viewedEmployee);
    });

    confirmDeleteEmployeeBtn.addEventListener("click", async () => {
        if (!pendingDeleteId) return;
        confirmDeleteEmployeeBtn.disabled = true;
        confirmDeleteEmployeeBtn.textContent = "Deleting...";

        try {
            const data = await window.EMS.emsFetch("api/employees?id=" + encodeURIComponent(pendingDeleteId), {
                method: "DELETE"
            });
            window.EMS.closeModal("deleteEmployeeModal");
            window.EMS.showToast(data.message || "Employee deleted.", "success");
            pendingDeleteId = null;
            await loadEmployees();
        } catch (err) {
            if (err.message !== "Unauthorized") {
                window.EMS.showToast(err.message, "error");
            }
        } finally {
            confirmDeleteEmployeeBtn.disabled = false;
            confirmDeleteEmployeeBtn.textContent = "Delete";
        }
    });

    async function loadDepartments() {
        try {
            const data = await window.EMS.emsFetch("api/departments");
            const departments = data.departments || [];
            const optionsHtml = departments.map((d) =>
                `<option value="${d.id}">${window.EMS.escapeHtml(d.name)} (${window.EMS.escapeHtml(d.code)})</option>`
            ).join("");

            departmentFilter.innerHTML = '<option value="">All Departments</option>' + optionsHtml;
            departmentSelect.innerHTML = '<option value="">Select Department</option>' + optionsHtml;
        } catch (err) {
            if (err.message !== "Unauthorized") {
                window.EMS.showToast("Failed to load departments.", "error");
            }
        }
    }

    async function loadEmployees() {
        const query = new URLSearchParams();
        if (searchInput.value.trim()) query.set("search", searchInput.value.trim());
        if (departmentFilter.value) query.set("departmentId", departmentFilter.value);
        if (statusFilter.value) query.set("status", statusFilter.value);

        const url = "api/employees" + (query.toString() ? "?" + query.toString() : "");
        try {
            const data = await window.EMS.emsFetch(url);
            currentEmployees = data.employees || [];
            employeeCountBadge.textContent = currentEmployees.length;
            renderEmployeesTable(currentEmployees);
        } catch (err) {
            if (err.message !== "Unauthorized") {
                window.EMS.showToast(err.message || "Failed to load employees.", "error");
                employeesTableBody.innerHTML =
                    '<tr><td colspan="9" class="empty-state">Unable to load employee records.</td></tr>';
            }
        }
    }

    function renderEmployeesTable(list) {
        if (list.length === 0) {
            employeesTableBody.innerHTML =
                '<tr><td colspan="9" class="empty-state">No employee records match your current search or filters.</td></tr>';
            return;
        }

        employeesTableBody.innerHTML = list.map((emp) => `
            <tr>
                <td><span class="code-pill">${window.EMS.escapeHtml(emp.empCode)}</span></td>
                <td>
                    <div class="emp-cell-main">${window.EMS.escapeHtml(emp.fullName)}</div>
                    <div class="emp-cell-sub">${window.EMS.escapeHtml(emp.email)}</div>
                </td>
                <td>${window.EMS.escapeHtml(emp.departmentName)}</td>
                <td>${window.EMS.escapeHtml(emp.designation)}</td>
                <td>${window.EMS.escapeHtml(emp.phone)}</td>
                <td>${window.EMS.formatCurrency(emp.salary)}</td>
                <td>${window.EMS.escapeHtml(emp.joiningDate)}</td>
                <td>${window.EMS.statusBadgeHtml(emp.status)}</td>
                <td>
                    <div class="action-group">
                        <button type="button" class="btn btn-sm btn-secondary" data-action="view" data-id="${emp.id}">View</button>
                        <button type="button" class="btn btn-sm btn-icon-soft" data-action="edit" data-id="${emp.id}">Edit</button>
                        <button type="button" class="btn btn-sm btn-danger-soft" data-action="delete" data-id="${emp.id}">Delete</button>
                    </div>
                </td>
            </tr>
        `).join("");

        employeesTableBody.querySelectorAll("button[data-action]").forEach((btn) => {
            btn.addEventListener("click", () => {
                const id = Number(btn.getAttribute("data-id"));
                const emp = currentEmployees.find((item) => item.id === id);
                if (!emp) return;

                const action = btn.getAttribute("data-action");
                if (action === "view") {
                    openViewModal(emp);
                } else if (action === "edit") {
                    openEditModal(emp);
                } else if (action === "delete") {
                    pendingDeleteId = emp.id;
                    deleteEmployeeText.textContent =
                        `Are you sure you want to delete ${emp.fullName} (${emp.empCode})? This action cannot be undone.`;
                    window.EMS.openModal("deleteEmployeeModal");
                }
            });
        });
    }

    function openEditModal(emp) {
        empRecordIdInput.value = emp.id;
        document.getElementById("empCode").value = emp.empCode || "";
        document.getElementById("fullName").value = emp.fullName || "";
        document.getElementById("email").value = emp.email || "";
        document.getElementById("phone").value = emp.phone || "";
        document.getElementById("gender").value = emp.gender || "";
        document.getElementById("dateOfBirth").value = emp.dateOfBirth || "";
        document.getElementById("departmentId").value = String(emp.departmentId || "");
        document.getElementById("designation").value = emp.designation || "";
        document.getElementById("salary").value = emp.salary ?? "";
        document.getElementById("joiningDate").value = emp.joiningDate || "";
        document.getElementById("status").value = emp.status || "Active";
        document.getElementById("address").value = emp.address || "";

        employeeModalTitle.textContent = "Update Employee Details";
        saveEmployeeBtn.textContent = "Update Employee";
        window.EMS.openModal("employeeModal");
    }

    function openViewModal(emp) {
        viewedEmployee = emp;
        viewEmployeeBody.innerHTML = `
            <div class="detail-grid">
                <div class="detail-item"><label>Employee ID</label><p>${window.EMS.escapeHtml(emp.empCode)}</p></div>
                <div class="detail-item"><label>Full Name</label><p>${window.EMS.escapeHtml(emp.fullName)}</p></div>
                <div class="detail-item"><label>Email</label><p>${window.EMS.escapeHtml(emp.email)}</p></div>
                <div class="detail-item"><label>Phone Number</label><p>${window.EMS.escapeHtml(emp.phone)}</p></div>
                <div class="detail-item"><label>Gender</label><p>${window.EMS.escapeHtml(emp.gender)}</p></div>
                <div class="detail-item"><label>Date of Birth</label><p>${window.EMS.escapeHtml(emp.dateOfBirth)}</p></div>
                <div class="detail-item"><label>Department</label><p>${window.EMS.escapeHtml(emp.departmentName)} (${window.EMS.escapeHtml(emp.departmentCode)})</p></div>
                <div class="detail-item"><label>Designation</label><p>${window.EMS.escapeHtml(emp.designation)}</p></div>
                <div class="detail-item"><label>Salary</label><p>${window.EMS.formatCurrency(emp.salary)}</p></div>
                <div class="detail-item"><label>Joining Date</label><p>${window.EMS.escapeHtml(emp.joiningDate)}</p></div>
                <div class="detail-item"><label>Employment Status</label><p>${window.EMS.statusBadgeHtml(emp.status)}</p></div>
                <div class="detail-item" style="grid-column: 1 / -1;"><label>Address</label><p>${window.EMS.escapeHtml(emp.address)}</p></div>
            </div>
        `;
        window.EMS.openModal("viewEmployeeModal");
    }
});
