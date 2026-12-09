/* Shared utilities, auth session check, sidebar toggle, modal helpers, and toast notifications */
(function () {
    "use strict";

    function escapeHtml(value) {
        if (value === null || value === undefined) {
            return "";
        }
        return String(value)
            .replace(/&/g, "&amp;")
            .replace(/</g, "&lt;")
            .replace(/>/g, "&gt;")
            .replace(/"/g, "&quot;")
            .replace(/'/g, "&#39;");
    }

    function showToast(message, type = "info") {
        const container = document.getElementById("toastContainer");
        if (!container) return;

        const toast = document.createElement("div");
        toast.className = "toast " + type;
        toast.innerHTML = "<span>" + escapeHtml(message) + "</span>";
        container.appendChild(toast);

        setTimeout(() => {
            toast.remove();
        }, 3800);
    }

    async function emsFetch(url, options = {}) {
        const response = await fetch(url, {
            credentials: "same-origin",
            ...options
        });

        if (response.status === 401) {
            window.location.href = "login.html?error=unauthorized";
            throw new Error("Unauthorized");
        }

        const data = await response.json().catch(() => ({
            success: false,
            message: "Unexpected server response."
        }));

        if (!response.ok || data.success === false) {
            throw new Error(data.message || "Request failed.");
        }
        return data;
    }

    function formatCurrency(amount) {
        const num = Number(amount);
        if (Number.isNaN(num)) return "$0.00";
        return new Intl.NumberFormat("en-US", {
            style: "currency",
            currency: "USD"
        }).format(num);
    }

    function statusBadgeHtml(status) {
        const clean = escapeHtml(status || "Active");
        const slug = String(status || "Active").toLowerCase().replace(/\s+/g, "-");
        return '<span class="status-badge status-' + escapeHtml(slug) + '">' + clean + "</span>";
    }

    function openModal(modalId) {
        const modal = document.getElementById(modalId);
        if (modal) modal.classList.add("open");
    }

    function closeModal(modalId) {
        const modal = document.getElementById(modalId);
        if (modal) modal.classList.remove("open");
    }

    function initShell() {
        const sidebar = document.getElementById("sidebar");
        const overlay = document.getElementById("sidebarOverlay");
        const toggleBtn = document.getElementById("menuToggleBtn");

        function closeSidebar() {
            if (sidebar) sidebar.classList.remove("open");
            if (overlay) overlay.classList.remove("open");
        }

        if (toggleBtn && sidebar) {
            toggleBtn.addEventListener("click", () => {
                sidebar.classList.toggle("open");
                if (overlay) overlay.classList.toggle("open");
            });
        }
        if (overlay) {
            overlay.addEventListener("click", closeSidebar);
        }

        document.querySelectorAll("[data-close-modal]").forEach((btn) => {
            btn.addEventListener("click", () => closeModal(btn.getAttribute("data-close-modal")));
        });

        document.querySelectorAll(".modal-backdrop").forEach((backdrop) => {
            backdrop.addEventListener("click", (e) => {
                if (e.target === backdrop) {
                    backdrop.classList.remove("open");
                }
            });
        });

        document.addEventListener("keydown", (e) => {
            if (e.key === "Escape") {
                document.querySelectorAll(".modal-backdrop.open").forEach((m) => m.classList.remove("open"));
            }
        });

        const logoutBtn = document.getElementById("logoutBtn");
        if (logoutBtn) {
            logoutBtn.addEventListener("click", async () => {
                try {
                    await fetch("api/logout", {
                        method: "POST",
                        credentials: "same-origin"
                    });
                } finally {
                    window.location.href = "login.html?logout=1";
                }
            });
        }

        verifySession();
    }

    async function verifySession() {
        try {
            const res = await fetch("api/login", { credentials: "same-origin" });
            const data = await res.json();
            if (!data.authenticated) {
                window.location.href = "login.html?error=unauthorized";
                return;
            }
            const nameEl = document.getElementById("adminDisplayName");
            const avatarEl = document.getElementById("adminAvatar");
            const displayName = data.fullName || data.username || "Administrator";
            if (nameEl) nameEl.textContent = displayName;
            if (avatarEl) avatarEl.textContent = displayName.charAt(0).toUpperCase();
        } catch (err) {
            // Handled cleanly on subsequent API calls
        }
    }

    window.EMS = {
        escapeHtml,
        showToast,
        emsFetch,
        formatCurrency,
        statusBadgeHtml,
        openModal,
        closeModal
    };

    document.addEventListener("DOMContentLoaded", initShell);
})();
