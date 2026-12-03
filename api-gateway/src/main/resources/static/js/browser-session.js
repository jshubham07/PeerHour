const sessionMessage = document.querySelector("[data-session-message]");
const logoutButtons = document.querySelectorAll("[data-peerhour-logout]");
let refreshInProgress = false;

function showSessionMessage(message) {
    if (sessionMessage) {
        sessionMessage.textContent = message;
    }
}

async function getCsrfHeaders() {
    const csrfResponse = await fetch("/api/csrf", {
        method: "GET",
        credentials: "same-origin",
        cache: "no-store",
        headers: { Accept: "application/json" }
    });
    if (!csrfResponse.ok) {
        throw new Error("Security token unavailable.");
    }
    const csrf = await csrfResponse.json();
    return {
        Accept: "application/json",
        "Content-Type": "application/json",
        [csrf.headerName]: csrf.token
    };
}

async function refreshBrowserSession() {
    if (refreshInProgress) {
        return;
    }
    refreshInProgress = true;
    try {
        const response = await fetch("/api/auth/v1/refresh", {
            method: "POST",
            credentials: "same-origin",
            cache: "no-store",
            headers: await getCsrfHeaders()
        });
        if (response.status === 401) {
            window.location.assign("/login?expired=true");
            return;
        }
        if (!response.ok) {
            showSessionMessage("Your session could not be refreshed. Please retry shortly.");
            return;
        }
        await response.json();
        showSessionMessage("");
    } catch {
        showSessionMessage("Your session could not be refreshed. Please retry shortly.");
    } finally {
        refreshInProgress = false;
    }
}

refreshBrowserSession();
window.setInterval(refreshBrowserSession, 4 * 60 * 1000);

logoutButtons.forEach((logoutButton) => {
    logoutButton.addEventListener("click", async () => {
        logoutButtons.forEach((button) => { button.disabled = true; });
        showSessionMessage("Signing out…");
        try {
            const response = await fetch("/api/auth/v1/logout", {
                method: "POST",
                credentials: "same-origin",
                cache: "no-store",
                headers: await getCsrfHeaders()
            });
            if (response.status === 204) {
                window.location.assign("/login?signedOut=true");
                return;
            }
            showSessionMessage("Sign out failed. Please try again.");
        } catch {
            showSessionMessage("Sign out is temporarily unavailable. Please try again.");
        } finally {
            logoutButtons.forEach((button) => { button.disabled = false; });
        }
    });
});
