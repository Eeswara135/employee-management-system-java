document.addEventListener("DOMContentLoaded", () => {
    const form = document.getElementById("loginForm");
    const usernameInput = document.getElementById("username");
    const passwordInput = document.getElementById("password");
    const toggleBtn = document.getElementById("togglePasswordBtn");
    const submitBtn = document.getElementById("loginSubmitBtn");
    const alertBox = document.getElementById("loginAlert");

    function showAlert(message, type) {
        alertBox.textContent = message;
        alertBox.className = "alert-banner visible " + type;
    }

    // Show status messages from redirect query params
    const params = new URLSearchParams(window.location.search);
    if (params.get("error") === "unauthorized") {
        showAlert("Please log in to access the admin console.", "error");
    } else if (params.get("logout") === "1") {
        showAlert("You have been safely logged out.", "info");
    }

    // Redirect immediately if already authenticated
    fetch("api/login", { credentials: "same-origin" })
        .then((res) => res.json())
        .then((data) => {
            if (data.authenticated) {
                window.location.href = "dashboard.html";
            }
        })
        .catch(() => {});

    toggleBtn.addEventListener("click", () => {
        const isPassword = passwordInput.type === "password";
        passwordInput.type = isPassword ? "text" : "password";
        toggleBtn.textContent = isPassword ? "Hide" : "Show";
    });

    form.addEventListener("submit", async (e) => {
        e.preventDefault();
        alertBox.className = "alert-banner";

        const username = usernameInput.value.trim();
        const password = passwordInput.value;

        if (!username || !password) {
            showAlert("Username and password are required.", "error");
            return;
        }

        submitBtn.disabled = true;
        submitBtn.textContent = "Signing in...";

        try {
            const body = new URLSearchParams({ username, password });
            const response = await fetch("api/login", {
                method: "POST",
                credentials: "same-origin",
                headers: { "Content-Type": "application/x-www-form-urlencoded" },
                body: body.toString()
            });

            const data = await response.json().catch(() => ({
                success: false,
                message: "Unexpected server response."
            }));

            if (!response.ok || !data.success) {
                showAlert(data.message || "Invalid credentials.", "error");
                return;
            }

            window.location.href = "dashboard.html";
        } catch (err) {
            showAlert("Unable to reach server. Make sure Apache Tomcat and MySQL are running.", "error");
        } finally {
            submitBtn.disabled = false;
            submitBtn.textContent = "Sign In to Dashboard";
        }
    });
});
