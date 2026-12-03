(() => {
    const registerForm = document.querySelector("#register-form");
    if (!registerForm) return;

    const registerMessage = document.querySelector("#register-message");
    const registerSubmit = document.querySelector("#register-submit");
    const emailInput = document.querySelector("#register-email");
    const passwordInput = document.querySelector("#register-password");
    const confirmationInput = document.querySelector("#confirm-password");
    const verificationPanel = document.querySelector("#verification-panel");
    const verificationForm = document.querySelector("#verification-form");
    const verificationMessage = document.querySelector("#verification-message");
    const verificationSubmit = document.querySelector("#verification-submit");
    const resendButton = document.querySelector("#resend-verification");
    const resendMessage = document.querySelector("#resend-message");
    const registrationSuccess = document.querySelector("#registration-success");
    const verifiedActions = document.querySelector("#verified-actions");
    let resendForExistingAccount = false;
    let registrationSubmitting = false;
    let verificationSubmitting = false;
    let resendSubmitting = false;

    function setMessage(element, message, type = "error") {
        element.textContent = message;
        element.className = `notice notice-${type}`;
    }

    function clearMessage(element) {
        element.textContent = "";
        element.className = "notice";
    }

    async function csrfPost(path, body) {
        const csrfResponse = await fetch("/api/csrf", {
            credentials: "same-origin",
            cache: "no-store"
        });
        if (!csrfResponse.ok) throw new Error("csrf-unavailable");

        const csrf = await csrfResponse.json();
        return fetch(path, {
            method: "POST",
            credentials: "same-origin",
            headers: {
                "Content-Type": "application/json",
                [csrf.headerName]: csrf.token
            },
            body: JSON.stringify(body)
        });
    }

    async function readProblem(response) {
        try {
            return await response.json();
        } catch {
            return {};
        }
    }

    function setBusy(button, busy, idleText, busyText) {
        button.disabled = busy;
        button.setAttribute("aria-busy", String(busy));
        button.textContent = busy ? busyText : idleText;
    }

    function validateConfirmation() {
        confirmationInput.setCustomValidity(
            confirmationInput.value && confirmationInput.value !== passwordInput.value
                ? "Passwords do not match."
                : ""
        );
    }

    function showRegistrationFieldErrors(fieldErrors) {
        const fieldNames = {
            displayName: "displayName",
            email: "register-email",
            password: "register-password",
            termsAccepted: "termsAccepted"
        };
        const messages = [];
        Object.entries(fieldErrors || {}).forEach(([fieldName, message]) => {
            const input = document.getElementById(fieldNames[fieldName]);
            if (input) input.setAttribute("aria-invalid", "true");
            if (typeof message === "string") messages.push(message);
        });
        return messages.length ? messages.join(" ") : "Check the highlighted fields and try again.";
    }

    function revealVerification(email, message, state = "sent") {
        registerForm.hidden = true;
        passwordInput.value = "";
        confirmationInput.value = "";
        verificationPanel.hidden = false;
        document.querySelector("#verification-email").value = email;
        document.querySelector("#verification-email-label").textContent = email;
        if (state === "delivery-failed" || state === "existing-account") {
            setMessage(registrationSuccess, message, "info");
        } else {
            setMessage(registrationSuccess, message, "success");
        }
        if (state !== "sent") {
            document.querySelector("#verification-title").textContent = state === "delivery-failed"
                ? "Your account is pending verification"
                : "This email already has an account";
            document.querySelector("#verification-form").hidden = true;
            resendButton.focus();
        } else {
            document.querySelector("#verification-code").focus();
        }
    }

    registerForm.addEventListener("input", event => {
        event.target.removeAttribute("aria-invalid");
        validateConfirmation();
        clearMessage(registerMessage);
    });

    document.querySelectorAll("[data-password-toggle]").forEach(button => {
        button.addEventListener("click", () => {
            const input = document.getElementById(button.dataset.passwordToggle);
            const reveal = input.type === "password";
            input.type = reveal ? "text" : "password";
            button.textContent = reveal ? "Hide" : "Show";
            button.setAttribute("aria-label", `${reveal ? "Hide" : "Show"} ${input.id === "register-password" ? "password" : "confirm password"}`);
            button.setAttribute("aria-pressed", String(reveal));
            input.focus();
        });
    });

    registerForm.addEventListener("submit", async event => {
        event.preventDefault();
        if (registrationSubmitting) return;
        validateConfirmation();
        if (!registerForm.reportValidity()) return;

        const formData = new FormData(registerForm);
        const request = {
            displayName: String(formData.get("displayName")).trim(),
            email: String(formData.get("email")).trim(),
            password: String(formData.get("password")),
            termsAccepted: formData.get("termsAccepted") === "on"
        };

        clearMessage(registerMessage);
        registrationSubmitting = true;
        setBusy(registerSubmit, true, "Create account", "Creating account…");
        try {
            const response = await csrfPost("/api/auth/v1/register", request);
            const result = await readProblem(response);
            if (response.status === 201) {
                const email = typeof result.email === "string" ? result.email : request.email;
                registerForm.reset();
                revealVerification(email, `Account created for ${email}. A verification code was sent to that address.`);
                return;
            }

            if (result.code === "EMAIL_DELIVERY_FAILED") {
                revealVerification(request.email,
                    `Your account was saved for ${request.email}, but PeerHour could not deliver the verification email. Check the mail configuration, then request a new code here.`,
                    "delivery-failed");
                return;
            }

            if (result.code === "EMAIL_ALREADY_REGISTERED") {
                resendForExistingAccount = true;
                revealVerification(request.email,
                    `An account with ${request.email} already exists. If it is awaiting verification, you can request a code. If it is already active, log in.`,
                    "existing-account");
            } else if (result.code === "EMAIL_NOT_CONFIGURED") {
                setMessage(registerMessage, "Registration is temporarily unavailable because verification email delivery is not configured. No account was created. Please try again after SMTP is configured.");
            } else if (result.code === "INVALID_REQUEST") {
                setMessage(registerMessage, showRegistrationFieldErrors(result.fieldErrors));
            } else if (response.status >= 500) {
                setMessage(registerMessage, "PeerHour could not complete registration right now. Please try again later.");
            } else {
                setMessage(registerMessage, "We could not complete registration. Check your details and try again.");
            }
            registerMessage.focus();
        } catch {
            setMessage(registerMessage, "PeerHour could not be reached. Check your connection and try again.");
            registerMessage.focus();
        } finally {
            setBusy(registerSubmit, false, "Create account", "Creating account…");
            registrationSubmitting = false;
        }
    });

    verificationForm.addEventListener("submit", async event => {
        event.preventDefault();
        if (verificationSubmitting) return;
        if (!verificationForm.reportValidity()) return;

        const email = document.querySelector("#verification-email").value;
        const code = document.querySelector("#verification-code").value.trim();
        clearMessage(verificationMessage);
        verificationSubmitting = true;
        setBusy(verificationSubmit, true, "Verify email", "Verifying…");
        try {
            const response = await csrfPost("/api/auth/v1/verify-email", { email, code });
            if (response.status === 204) {
                verificationForm.hidden = true;
                resendButton.hidden = true;
                setMessage(resendMessage, "Email verified. Your account is ready to use.", "success");
                verifiedActions.hidden = false;
                document.querySelector("#login-link").focus();
                return;
            }

            const problem = await readProblem(response);
            if (problem.code === "INVALID_VERIFICATION_CODE" || problem.code === "INVALID_REQUEST") {
                setMessage(verificationMessage, "That code is invalid or expired. Check the email or request a new code.");
            } else if (problem.code === "EMAIL_NOT_CONFIGURED" || problem.code === "EMAIL_DELIVERY_FAILED") {
                setMessage(verificationMessage, "PeerHour could not send a new verification email. Check mail configuration and try again later.");
            } else if (response.status === 429) {
                setMessage(verificationMessage, "Please wait before requesting another verification code.");
            } else {
                setMessage(verificationMessage, "We could not verify that code. Please try again.");
            }
            verificationMessage.focus();
        } catch {
            setMessage(verificationMessage, "PeerHour could not be reached. Check your connection and try again.");
            verificationMessage.focus();
        } finally {
            setBusy(verificationSubmit, false, "Verify email", "Verifying…");
            verificationSubmitting = false;
        }
    });

    resendButton.addEventListener("click", async () => {
        if (resendSubmitting) return;
        const email = document.querySelector("#verification-email").value;
        clearMessage(resendMessage);
        resendSubmitting = true;
        setBusy(resendButton, true, "Send a new code", "Sending…");
        try {
            const response = await csrfPost("/api/auth/v1/verification/resend", { email });
            if (response.status === 202) {
                const message = resendForExistingAccount
                    ? "If this account is still pending verification, a new code has been requested. If it is already active, log in."
                    : "A new verification code was sent. If it does not arrive, check your spam folder.";
                setMessage(resendMessage, message, "success");
                document.querySelector("#verification-form").hidden = false;
                document.querySelector("#verification-code").focus();
            } else {
                const problem = await readProblem(response);
                if (response.status === 429 || problem.code === "VERIFICATION_RESEND_LIMIT") {
                    setMessage(resendMessage, "Please wait before requesting another code.");
                } else if (problem.code === "EMAIL_NOT_CONFIGURED" || problem.code === "EMAIL_DELIVERY_FAILED") {
                    setMessage(resendMessage, "PeerHour could not send a verification email. Check mail configuration and try again later.");
                } else if (response.status >= 500) {
                    setMessage(resendMessage, "PeerHour could not process that request right now. Please try again later.");
                } else {
                    setMessage(resendMessage, "We could not request a new code. Please try again.");
                }
            }
        } catch {
            setMessage(resendMessage, "PeerHour could not be reached. Check your connection and try again.");
        } finally {
            setBusy(resendButton, false, "Send a new code", "Sending…");
            resendSubmitting = false;
        }
    });
})();
