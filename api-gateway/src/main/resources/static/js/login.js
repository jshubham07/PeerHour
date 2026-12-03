const loginForm = document.querySelector("#login-form");

if (loginForm) {
    const loginMessage = document.querySelector("#login-message");
    const passwordField = document.querySelector("#password");
    const submitButton = document.querySelector("#login-submit");

    async function readCsrfToken() {
        const response = await fetch("/api/csrf", {
            method: "GET",
            credentials: "same-origin",
            cache: "no-store",
            headers: { Accept: "application/json" }
        });
        if (!response.ok) {
            throw new Error("PeerHour could not prepare a secure sign-in request.");
        }
        const csrf = await response.json();
        if (!csrf.headerName || !csrf.token) {
            throw new Error("PeerHour could not prepare a secure sign-in request.");
        }
        return csrf;
    }

    loginForm.addEventListener("submit", async (event) => {
        event.preventDefault();
        loginMessage.textContent = "";

        if (!loginForm.reportValidity()) {
            return;
        }

        submitButton.disabled = true;
        submitButton.textContent = "Signing in…";

        try {
            const csrf = await readCsrfToken();
            const response = await fetch("/api/auth/v1/login", {
                method: "POST",
                credentials: "same-origin",
                cache: "no-store",
                headers: {
                    Accept: "application/json",
                    "Content-Type": "application/json",
                    [csrf.headerName]: csrf.token
                },
                body: JSON.stringify({
                    email: loginForm.elements.email.value.trim(),
                    password: passwordField.value
                })
            });
            const authentication = await response.json().catch(() => null);

            if (!response.ok) {
                passwordField.value = "";
                loginMessage.textContent = authentication?.detail || "Sign in failed. Please try again.";
                return;
            }

            const roles = authentication?.member?.roles;
            if (!Array.isArray(roles) || roles.length === 0) {
                passwordField.value = "";
                loginMessage.textContent = "PeerHour could not confirm your account access. Please try again.";
                return;
            }

            passwordField.value = "";
            window.location.assign(roles.includes("ADMIN") ? "/admin/dashboard" : "/user/dashboard");
        } catch {
            passwordField.value = "";
            loginMessage.textContent = "Sign in is temporarily unavailable. Please try again.";
        } finally {
            submitButton.disabled = false;
            submitButton.textContent = "Log in";
        }
    });
}
