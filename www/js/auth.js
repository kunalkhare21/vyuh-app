(function () {
    "use strict";

    const form = document.getElementById("authForm");
    const nameField = document.getElementById("nameField");
    const workspaceField = document.getElementById("workspaceField");
    const error = document.getElementById("authError");
    const submit = document.getElementById("authSubmit");
    const serverUrlInput = document.getElementById("apiBaseInput");
    const toggleServerBtn = document.getElementById("toggleServerConfig");
    const serverConfigBox = document.getElementById("serverConfigBox");
    let mode = "login";

    if (serverUrlInput && window.VyuhApi) {
        serverUrlInput.value = VyuhApi.getApiBase();
    }

    if (toggleServerBtn && serverConfigBox) {
        toggleServerBtn.addEventListener("click", function () {
            serverConfigBox.hidden = !serverConfigBox.hidden;
        });
    }

    function setMode(nextMode) {
        mode = nextMode;
        const signingUp = mode === "signup";
        nameField.hidden = !signingUp;
        nameField.querySelector("input").required = signingUp;
        if (workspaceField) {
            workspaceField.hidden = !signingUp;
            workspaceField.querySelector("input").required = signingUp;
        }
        document.getElementById("loginTab").classList.toggle("active", !signingUp);
        document.getElementById("signupTab").classList.toggle("active", signingUp);
        submit.textContent = signingUp ? "Create account" : "Login";
        form.elements.password.autocomplete = signingUp ? "new-password" : "current-password";
        error.hidden = true;
    }

    document.getElementById("loginTab").addEventListener("click", function () { setMode("login"); });
    document.getElementById("signupTab").addEventListener("click", function () { setMode("signup"); });

    form.addEventListener("submit", async function (event) {
        event.preventDefault();
        error.hidden = true;
        submit.disabled = true;

        const email = form.elements.email.value.trim().toLowerCase();
        const password = form.elements.password.value;

        try {
            if (!window.VyuhApi) {
                throw new Error("API client failed to load.");
            }
            if (serverUrlInput && serverUrlInput.value.trim()) {
                VyuhApi.setApiBase(serverUrlInput.value.trim());
            }

            if (mode === "signup") {
                const fullName = form.elements.name.value.trim();
                const workspaceName = form.elements.workspaceName
                    ? form.elements.workspaceName.value.trim()
                    : "My Workspace";
                if (!fullName) throw new Error("Enter your name to create an account.");
                if (!workspaceName) throw new Error("Enter a workspace name.");
                if (password.length < 8) throw new Error("Use a password with at least 8 characters.");

                const registered = await VyuhApi.auth.register(fullName, email, password, workspaceName);
                if (registered && registered.workspaceId) {
                    VyuhApi.setActiveWorkspaceId(registered.workspaceId);
                }
            }

            const loginRes = await VyuhApi.auth.login(email, password);
            if (!loginRes || !loginRes.accessToken) {
                throw new Error("Login did not return an access token.");
            }
            VyuhApi.setToken(loginRes.accessToken);

            const me = await VyuhApi.auth.me().catch(function () {
                return {
                    userId: loginRes.userId,
                    fullName: loginRes.fullName,
                    email: loginRes.email
                };
            });
            VyuhApi.setCachedUser(me);

            const workspaces = await VyuhApi.workspaces.list().catch(function () { return []; });
            localStorage.setItem(VyuhApi.KEYS.workspaces, JSON.stringify(workspaces || []));
            if (Array.isArray(workspaces) && workspaces.length) {
                const savedWsId = VyuhApi.getActiveWorkspaceId();
                const valid = workspaces.some(function (ws) { return Number(ws.id) === Number(savedWsId); });
                if (!valid) {
                    VyuhApi.setActiveWorkspaceId(workspaces[0].id);
                }
            }

            window.location.replace("home.html");
        } catch (submitError) {
            console.error("Sign-in error:", submitError);
            error.textContent = submitError.message || "Could not complete sign-in. Please try again.";
            error.hidden = false;
        } finally {
            submit.disabled = false;
        }
    });

    if (window.VyuhApi && VyuhApi.getToken()) {
        window.location.replace("home.html");
    }
})();
