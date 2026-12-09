document.addEventListener("DOMContentLoaded", () => {
    const departmentsTableBody = document.getElementById("departmentsTableBody");
    const departmentCountBadge = document.getElementById("departmentCountBadge");
    const addDepartmentBtn = document.getElementById("addDepartmentBtn");

    const departmentForm = document.getElementById("departmentForm");
    const departmentModalTitle = document.getElementById("departmentModalTitle");
    const saveDepartmentBtn = document.getElementById("saveDepartmentBtn");
    const deptRecordIdInput = document.getElementById("deptRecordId");

    const deleteDepartmentText = document.getElementById("deleteDepartmentText");
    const confirmDeleteDepartmentBtn = document.getElementById("confirmDeleteDepartmentBtn");

    let currentDepartments = [];
    let pendingDeleteId = null;

    loadDepartments();

    addDepartmentBtn.addEventListener("click", () => {
        departmentForm.reset();
        deptRecordIdInput.value = "";
        departmentModalTitle.textContent = "Add Department";
        saveDepartmentBtn.textContent = "Add Department";
        window.EMS.openModal("departmentModal");
    });

    departmentForm.addEventListener("submit", async (e) => {
        e.preventDefault();
        const formData = new FormData(departmentForm);
        const params = new URLSearchParams();
        for (const [k, v] of formData.entries()) {
            params.append(k, String(v).trim());
        }

        const isEdit = Boolean(deptRecordIdInput.value);
        saveDepartmentBtn.disabled = true;
        saveDepartmentBtn.textContent = isEdit ? "Updating..." : "Saving...";

        try {
            const data = await window.EMS.emsFetch("api/departments", {
                method: isEdit ? "PUT" : "POST",
                headers: { "Content-Type": "application/x-www-form-urlencoded" },
                body: params.toString()
            });
            window.EMS.closeModal("departmentModal");
            window.EMS.showToast(data.message || "Department saved.", "success");
            await loadDepartments();
        } catch (err) {
            if (err.message !== "Unauthorized") {
                window.EMS.showToast(err.message, "error");
            }
        } finally {
            saveDepartmentBtn.disabled = false;
            saveDepartmentBtn.textContent = isEdit ? "Update Department" : "Add Department";
        }
    });

    confirmDeleteDepartmentBtn.addEventListener("click", async () => {
        if (!pendingDeleteId) return;
        confirmDeleteDepartmentBtn.disabled = true;
        confirmDeleteDepartmentBtn.textContent = "Deleting...";

        try {
            const data = await window.EMS.emsFetch("api/departments?id=" + encodeURIComponent(pendingDeleteId), {
                method: "DELETE"
            });
            window.EMS.closeModal("deleteDepartmentModal");
            window.EMS.showToast(data.message || "Department deleted.", "success");
            pendingDeleteId = null;
            await loadDepartments();
        } catch (err) {
            if (err.message !== "Unauthorized") {
                window.EMS.showToast(err.message, "error");
            }
        } finally {
            confirmDeleteDepartmentBtn.disabled = false;
            confirmDeleteDepartmentBtn.textContent = "Delete";
        }
    });

    async function loadDepartments() {
        try {
            const data = await window.EMS.emsFetch("api/departments");
            currentDepartments = data.departments || [];
            departmentCountBadge.textContent = currentDepartments.length;
            renderDepartments(currentDepartments);
        } catch (err) {
            if (err.message !== "Unauthorized") {
                window.EMS.showToast(err.message || "Failed to load departments.", "error");
                departmentsTableBody.innerHTML =
                    '<tr><td colspan="5" class="empty-state">Unable to load departments.</td></tr>';
            }
        }
    }

    function renderDepartments(list) {
        if (list.length === 0) {
            departmentsTableBody.innerHTML =
                '<tr><td colspan="5" class="empty-state">No departments found. Click "+ Add Department" to create one.</td></tr>';
            return;
        }

        departmentsTableBody.innerHTML = list.map((dept) => `
            <tr>
                <td><span class="code-pill">${window.EMS.escapeHtml(dept.code)}</span></td>
                <td><div class="emp-cell-main">${window.EMS.escapeHtml(dept.name)}</div></td>
                <td>${window.EMS.escapeHtml(dept.description || "—")}</td>
                <td><strong>${dept.employeeCount ?? 0}</strong> employee(s)</td>
                <td>
                    <div class="action-group">
                        <button type="button" class="btn btn-sm btn-icon-soft" data-action="edit" data-id="${dept.id}">Edit</button>
                        <button type="button" class="btn btn-sm btn-danger-soft" data-action="delete" data-id="${dept.id}">Delete</button>
                    </div>
                </td>
            </tr>
        `).join("");

        departmentsTableBody.querySelectorAll("button[data-action]").forEach((btn) => {
            btn.addEventListener("click", () => {
                const id = Number(btn.getAttribute("data-id"));
                const dept = currentDepartments.find((d) => d.id === id);
                if (!dept) return;

                const action = btn.getAttribute("data-action");
                if (action === "edit") {
                    deptRecordIdInput.value = dept.id;
                    document.getElementById("deptCode").value = dept.code || "";
                    document.getElementById("deptName").value = dept.name || "";
                    document.getElementById("deptDescription").value = dept.description || "";
                    departmentModalTitle.textContent = "Update Department";
                    saveDepartmentBtn.textContent = "Update Department";
                    window.EMS.openModal("departmentModal");
                } else if (action === "delete") {
                    pendingDeleteId = dept.id;
                    deleteDepartmentText.textContent =
                        `Are you sure you want to delete the "${dept.name}" (${dept.code}) department?`;
                    window.EMS.openModal("deleteDepartmentModal");
                }
            });
        });
    }
});
