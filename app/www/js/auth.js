(function () {
    "use strict";

    const form = document.getElementById("authForm");
    const error = document.getElementById("authError");
    const submit = document.getElementById("authSubmit");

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
                const sharedWorkspace = workspaces.find(function (ws) {
                    return ws.role === "MEMBER" || ws.role === "ADMIN";
                });
                if (!valid || (sharedWorkspace && Number(savedWsId) !== Number(sharedWorkspace.id))) {
                    VyuhApi.setActiveWorkspaceId(sharedWorkspace ? sharedWorkspace.id : workspaces[0].id);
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
