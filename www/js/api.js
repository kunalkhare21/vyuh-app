(function () {
    "use strict";

    const KEYS = {
        apiBase: "vyuh_api_base",
        token: "vyuh_token",
        user: "vyuh_user",
        workspaceId: "vyuh_workspace_id",
        workspaces: "vyuh_workspaces",
        members: "vyuh_workspace_members",
        legacySession: "productivity_session",
        legacyProfile: "productivity_profile"
    };

    const DEFAULT_API_BASE = "https://f21bzl9j-8080.inc1.devtunnels.ms/api";

    function normalizeBase(url) {
        let raw = String(url || "").trim().replace(/\/+$/, "");
        if (!raw) return DEFAULT_API_BASE;
        if (/^http:\/\/localhost:8080(?:\/|$)/i.test(raw)) {
            raw = DEFAULT_API_BASE;
        }
        return raw.endsWith("/api") ? raw : raw + "/api";
    }

    function getApiBase() {
        try {
            return normalizeBase(localStorage.getItem(KEYS.apiBase) || DEFAULT_API_BASE);
        } catch (e) {
            return DEFAULT_API_BASE;
        }
    }

    function setApiBase(url) {
        const normalized = normalizeBase(url);
        localStorage.setItem(KEYS.apiBase, normalized);
        return normalized;
    }

    function getToken() {
        try {
            return localStorage.getItem(KEYS.token) || "";
        } catch (e) {
            return "";
        }
    }

    function setToken(token) {
        if (token) {
            localStorage.setItem(KEYS.token, token);
        } else {
            localStorage.removeItem(KEYS.token);
        }
    }

    function getCachedUser() {
        try {
            return JSON.parse(localStorage.getItem(KEYS.user) || "null");
        } catch (e) {
            return null;
        }
    }

    function setCachedUser(user) {
        if (!user) {
            localStorage.removeItem(KEYS.user);
            localStorage.removeItem(KEYS.legacySession);
            return;
        }
        localStorage.setItem(KEYS.user, JSON.stringify(user));
        localStorage.setItem(KEYS.legacySession, JSON.stringify({
            userId: user.userId,
            email: user.email
        }));
        localStorage.setItem(KEYS.legacyProfile, JSON.stringify({
            userId: user.userId,
            name: user.fullName || "",
            email: user.email || "",
            avatar: user.avatar || "",
            role: user.role || "",
            about: user.about || "",
            reminder: String(user.reminder ?? 0),
            dailySummary: Boolean(user.dailySummary)
        }));
    }

    function getActiveWorkspaceId() {
        try {
            const raw = localStorage.getItem(KEYS.workspaceId);
            const id = raw ? Number(raw) : null;
            return Number.isFinite(id) && id > 0 ? id : null;
        } catch (e) {
            return null;
        }
    }

    function setActiveWorkspaceId(workspaceId) {
        if (workspaceId) {
            localStorage.setItem(KEYS.workspaceId, String(workspaceId));
        } else {
            localStorage.removeItem(KEYS.workspaceId);
        }
    }

    function clearSession() {
        localStorage.removeItem(KEYS.token);
        localStorage.removeItem(KEYS.user);
        localStorage.removeItem(KEYS.workspaceId);
        localStorage.removeItem(KEYS.workspaces);
        localStorage.removeItem(KEYS.members);
        localStorage.removeItem(KEYS.legacySession);
    }

    function extractErrorMessage(data, status) {
        if (!data) return "Request failed (" + status + ")";
        if (typeof data === "string") return data || "Request failed (" + status + ")";
        if (data.message) return data.message;
        if (data.detail) return data.detail;
        if (Array.isArray(data.errors) && data.errors.length) {
            return data.errors.map(function (err) {
                return err.defaultMessage || err.message || String(err);
            }).join(". ");
        }
        if (data.error) return data.error + " (" + status + ")";
        return "Request failed (" + status + ")";
    }

    async function request(path, options) {
        const opts = options || {};
        const method = opts.method || "GET";
        const headers = Object.assign({}, opts.headers || {});
        const token = getToken();

        if (token && !opts.skipAuth) {
            headers["Authorization"] = "Bearer " + token;
        }

        let body = opts.body;
        if (body !== undefined && body !== null && !(body instanceof FormData) && typeof body !== "string") {
            headers["Content-Type"] = headers["Content-Type"] || "application/json";
            body = JSON.stringify(body);
        }

        let response;
        try {
            response = await fetch(getApiBase() + path, {
                method: method,
                headers: headers,
                body: body
            });
        } catch (networkError) {
            throw new Error("Cannot reach Vyuh backend at " + getApiBase() + ". Check the API URL and network; if using a Dev Tunnel, it must allow browser preflight requests.");
        }

        if (response.status === 401 && !opts.skipAuthRedirect) {
            clearSession();
            const page = window.location.pathname.split("/").pop();
            if (page !== "auth.html") {
                window.location.replace("auth.html");
            }
            throw new Error("Session expired. Please sign in again.");
        }

        if (response.status === 204) {
            return null;
        }

        const contentType = response.headers.get("content-type") || "";
        let payload = null;
        if (contentType.includes("application/json")) {
            payload = await response.json().catch(function () { return null; });
        } else {
            const text = await response.text().catch(function () { return ""; });
            if (text) {
                try {
                    payload = JSON.parse(text);
                } catch (e) {
                    payload = text;
                }
            }
        }

        if (!response.ok) {
            const err = new Error(extractErrorMessage(payload, response.status));
            err.status = response.status;
            err.payload = payload;
            throw err;
        }

        return payload;
    }

    async function downloadBlob(path) {
        const headers = {};
        const token = getToken();
        if (token) headers["Authorization"] = "Bearer " + token;

        const response = await fetch(getApiBase() + path, {
            method: "GET",
            headers: headers
        });
        if (response.status === 401) {
            clearSession();
            window.location.replace("auth.html");
            throw new Error("Session expired.");
        }
        if (!response.ok) {
            throw new Error("Download failed (" + response.status + ")");
        }
        return await response.blob();
    }

    function qs(params) {
        const search = new URLSearchParams();
        Object.keys(params || {}).forEach(function (key) {
            const val = params[key];
            if (val !== undefined && val !== null && val !== "") {
                search.set(key, String(val));
            }
        });
        const str = search.toString();
        return str ? "?" + str : "";
    }

    const VyuhApi = {
        KEYS: KEYS,
        getApiBase: getApiBase,
        setApiBase: setApiBase,
        getToken: getToken,
        setToken: setToken,
        getCachedUser: getCachedUser,
        setCachedUser: setCachedUser,
        getActiveWorkspaceId: getActiveWorkspaceId,
        setActiveWorkspaceId: setActiveWorkspaceId,
        clearSession: clearSession,
        request: request,
        downloadBlob: downloadBlob,

        health: function () {
            return request("/health", { skipAuth: true, skipAuthRedirect: true });
        },

        auth: {
            login: function (email, password) {
                return request("/auth/login", {
                    method: "POST",
                    skipAuth: true,
                    skipAuthRedirect: true,
                    body: { email: email, password: password }
                });
            },
            register: function (fullName, email, password, workspaceName) {
                return request("/auth/register", {
                    method: "POST",
                    skipAuth: true,
                    skipAuthRedirect: true,
                    body: {
                        fullName: fullName,
                        email: email,
                        password: password,
                        workspaceName: workspaceName
                    }
                });
            },
            me: function () {
                return request("/auth/me");
            },
            updateMe: function (payload) {
                return request("/auth/me", { method: "PUT", body: payload });
            }
        },

        workspaces: {
            list: function () { return request("/workspaces"); },
            get: function (wsId) { return request("/workspaces/" + wsId); },
            create: function (name) { return request("/workspaces", { method: "POST", body: { name: name } }); },
            rename: function (wsId, name) { return request("/workspaces/" + wsId, { method: "PUT", body: { name: name } }); },
            delete: function (wsId) { return request("/workspaces/" + wsId, { method: "DELETE" }); },
            members: function (wsId) { return request("/workspaces/" + wsId + "/members"); },
            addMember: function (wsId, email) { return request("/workspaces/" + wsId + "/members", { method: "POST", body: { email: email } }); },
            updateMemberRole: function (wsId, userId, role) {
                return request("/workspaces/" + wsId + "/members/" + userId + "/role", { method: "PATCH", body: { role: role } });
            },
            removeMember: function (wsId, userId) { return request("/workspaces/" + wsId + "/members/" + userId, { method: "DELETE" }); }
        },

        invitations: {
            listMine: function () { return request("/workspaces/invitations"); },
            listWorkspace: function (wsId) { return request("/workspaces/" + wsId + "/invitations"); },
            invite: function (wsId, email, role) {
                return request("/workspaces/" + wsId + "/invitations", { method: "POST", body: { email: email, role: role || "MEMBER" } });
            },
            accept: function (invitationId) { return request("/workspaces/invitations/" + invitationId + "/accept", { method: "POST" }); },
            decline: function (invitationId) { return request("/workspaces/invitations/" + invitationId + "/decline", { method: "POST" }); },
            revoke: function (wsId, invitationId) { return request("/workspaces/" + wsId + "/invitations/" + invitationId, { method: "DELETE" }); }
        },

        adminPermissions: {
            get: function (wsId) { return request("/workspaces/" + wsId + "/admin-permissions"); },
            update: function (wsId, payload) { return request("/workspaces/" + wsId + "/admin-permissions", { method: "PUT", body: payload }); }
        },

        projects: {
            list: function (wsId) { return request("/workspaces/" + wsId + "/projects"); },
            get: function (wsId, projectId) { return request("/workspaces/" + wsId + "/projects/" + projectId); },
            create: function (wsId, payload) { return request("/workspaces/" + wsId + "/projects", { method: "POST", body: payload }); },
            update: function (wsId, projectId, payload) { return request("/workspaces/" + wsId + "/projects/" + projectId, { method: "PUT", body: payload }); },
            delete: function (wsId, projectId) { return request("/workspaces/" + wsId + "/projects/" + projectId, { method: "DELETE" }); },
            checklist: {
                list: function (wsId, projectId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/checklist"); },
                create: function (wsId, projectId, title, completed) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/checklist", { method: "POST", body: { title: title, completed: Boolean(completed) } });
                },
                update: function (wsId, projectId, itemId, payload) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/checklist/" + itemId, { method: "PATCH", body: payload });
                },
                delete: function (wsId, projectId, itemId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/checklist/" + itemId, { method: "DELETE" });
                }
            },
            attachments: {
                list: function (wsId, projectId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/attachments"); },
                upload: function (wsId, projectId, file) {
                    const form = new FormData();
                    form.append("file", file);
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/attachments", { method: "POST", body: form });
                },
                downloadBlob: function (wsId, projectId, attachmentId) {
                    return downloadBlob("/workspaces/" + wsId + "/projects/" + projectId + "/attachments/" + attachmentId + "/download");
                },
                delete: function (wsId, projectId, attachmentId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/attachments/" + attachmentId, { method: "DELETE" });
                }
            }
        },

        issues: {
            listWorkspace: function (wsId) { return request("/workspaces/" + wsId + "/issues"); },
            list: function (wsId, projectId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues"); },
            get: function (wsId, projectId, issueId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId); },
            create: function (wsId, projectId, payload) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues", { method: "POST", body: payload }); },
            update: function (wsId, projectId, issueId, payload) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId, { method: "PUT", body: payload }); },
            changeStatus: function (wsId, projectId, issueId, status) {
                return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/status", { method: "PATCH", body: { status: status } });
            },
            search: function (wsId, projectId, filters) {
                return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/search" + qs(filters));
            },
            exportCsvBlob: function (wsId, projectId, filters) {
                return downloadBlob("/workspaces/" + wsId + "/projects/" + projectId + "/issues/export" + qs(filters));
            },
            delete: function (wsId, projectId, issueId) {
                return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId, { method: "DELETE" });
            },
            checklist: {
                list: function (wsId, projectId, issueId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/checklist");
                },
                create: function (wsId, projectId, issueId, title, completed) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/checklist", {
                        method: "POST",
                        body: { title: title, completed: Boolean(completed) }
                    });
                },
                update: function (wsId, projectId, issueId, itemId, payload) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/checklist/" + itemId, {
                        method: "PATCH",
                        body: payload
                    });
                },
                delete: function (wsId, projectId, issueId, itemId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/checklist/" + itemId, {
                        method: "DELETE"
                    });
                }
            },
            comments: {
                list: function (wsId, projectId, issueId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/comments");
                },
                create: function (wsId, projectId, issueId, content, mentionedUserIds) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/comments", {
                        method: "POST",
                        body: { content: content, mentionedUserIds: mentionedUserIds || [] }
                    });
                },
                update: function (wsId, projectId, issueId, commentId, content, mentionedUserIds) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/comments/" + commentId, {
                        method: "PUT",
                        body: { content: content, mentionedUserIds: mentionedUserIds || [] }
                    });
                },
                delete: function (wsId, projectId, issueId, commentId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/comments/" + commentId, { method: "DELETE" });
                },
                attachments: {
                    list: function (wsId, projectId, issueId, commentId) {
                        return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/comments/" + commentId + "/attachments");
                    },
                    upload: function (wsId, projectId, issueId, commentId, file) {
                        const form = new FormData();
                        form.append("file", file);
                        return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/comments/" + commentId + "/attachments", {
                            method: "POST",
                            body: form
                        });
                    },
                    downloadBlob: function (wsId, projectId, issueId, commentId, attachmentId) {
                        return downloadBlob("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/comments/" + commentId + "/attachments/" + attachmentId + "/download");
                    },
                    delete: function (wsId, projectId, issueId, commentId, attachmentId) {
                        return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/comments/" + commentId + "/attachments/" + attachmentId, { method: "DELETE" });
                    }
                }
            },
            activity: {
                list: function (wsId, projectId, issueId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/activity");
                }
            },
            attachments: {
                list: function (wsId, projectId, issueId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/attachments");
                },
                upload: function (wsId, projectId, issueId, file) {
                    const form = new FormData();
                    form.append("file", file);
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/attachments", { method: "POST", body: form });
                },
                downloadBlob: function (wsId, projectId, issueId, attachmentId) {
                    return downloadBlob("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/attachments/" + attachmentId + "/download");
                },
                delete: function (wsId, projectId, issueId, attachmentId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/attachments/" + attachmentId, { method: "DELETE" });
                }
            },
            watchers: {
                list: function (wsId, projectId, issueId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/watchers");
                },
                toggle: function (wsId, projectId, issueId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/watchers/toggle", { method: "POST" });
                }
            },
            worklogs: {
                list: function (wsId, projectId, issueId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/worklogs");
                },
                create: function (wsId, projectId, issueId, minutesSpent, comment) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/worklogs", {
                        method: "POST",
                        body: { minutesSpent: minutesSpent, comment: comment || null }
                    });
                },
                update: function (wsId, projectId, issueId, worklogId, minutesSpent, comment) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/worklogs/" + worklogId, {
                        method: "PUT",
                        body: { minutesSpent: minutesSpent, comment: comment || null }
                    });
                },
                delete: function (wsId, projectId, issueId, worklogId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/worklogs/" + worklogId, { method: "DELETE" });
                }
            }
        },

        sprints: {
            list: function (wsId, projectId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/sprints"); },
            create: function (wsId, projectId, payload) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/sprints", { method: "POST", body: payload }); },
            update: function (wsId, projectId, sprintId, payload) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/sprints/" + sprintId, { method: "PUT", body: payload }); },
            delete: function (wsId, projectId, sprintId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/sprints/" + sprintId, { method: "DELETE" }); },
            start: function (wsId, projectId, sprintId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/sprints/" + sprintId + "/start", { method: "POST" }); },
            complete: function (wsId, projectId, sprintId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/sprints/" + sprintId + "/complete", { method: "POST" }); },
            report: function (wsId, projectId, sprintId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/sprints/" + sprintId + "/report"); },
            backlog: function (wsId, projectId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/backlog"); },
            issues: function (wsId, projectId, sprintId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/sprints/" + sprintId + "/issues"); },
            addIssue: function (wsId, projectId, sprintId, issueId) {
                return request("/workspaces/" + wsId + "/projects/" + projectId + "/sprints/" + sprintId + "/issues/" + issueId, { method: "POST" });
            },
            removeIssue: function (wsId, projectId, sprintId, issueId) {
                return request("/workspaces/" + wsId + "/projects/" + projectId + "/sprints/" + sprintId + "/issues/" + issueId, { method: "DELETE" });
            }
        },

        planning: {
            versions: {
                list: function (wsId, projectId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/planning/versions"); },
                create: function (wsId, projectId, payload) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/planning/versions", { method: "POST", body: payload }); },
                update: function (wsId, projectId, versionId, payload) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/planning/versions/" + versionId, { method: "PUT", body: payload }); },
                delete: function (wsId, projectId, versionId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/planning/versions/" + versionId, { method: "DELETE" }); }
            },
            roadmap: function (wsId, projectId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/planning/roadmap"); },
            issues: function (wsId, projectId, filters) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/planning/issues" + qs(filters)); },
            orderBacklog: function (wsId, projectId, issueIds) {
                return request("/workspaces/" + wsId + "/projects/" + projectId + "/planning/backlog/order", { method: "PUT", body: { issueIds: issueIds } });
            },
            updateIssuePlanning: function (wsId, projectId, issueId, payload) {
                return request("/workspaces/" + wsId + "/projects/" + projectId + "/planning/issues/" + issueId, { method: "PUT", body: payload });
            },
            dependencies: {
                list: function (wsId, projectId, issueId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/planning/issues/" + issueId + "/dependencies");
                },
                create: function (wsId, projectId, issueId, linkedIssueId, linkType) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/planning/issues/" + issueId + "/dependencies", {
                        method: "POST",
                        body: { linkedIssueId: linkedIssueId, linkType: linkType }
                    });
                },
                delete: function (wsId, projectId, dependencyId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/planning/dependencies/" + dependencyId, { method: "DELETE" });
                }
            },
            capacity: {
                get: function (wsId, projectId, sprintId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/planning/sprints/" + sprintId + "/capacity");
                },
                update: function (wsId, projectId, sprintId, capacities) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/planning/sprints/" + sprintId + "/capacity", {
                        method: "PUT",
                        body: { capacities: capacities }
                    });
                }
            }
        },

        kanban: {
            boards: {
                list: function (wsId, projectId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/kanban/boards"); },
                create: function (wsId, projectId, payload) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/kanban/boards", { method: "POST", body: payload }); },
                update: function (wsId, projectId, boardId, payload) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/kanban/boards/" + boardId, { method: "PUT", body: payload }); },
                duplicate: function (wsId, projectId, boardId, name) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/kanban/boards/" + boardId + "/duplicate", { method: "POST", body: { name: name } });
                },
                delete: function (wsId, projectId, boardId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/kanban/boards/" + boardId, { method: "DELETE" }); },
                select: function (wsId, projectId, boardId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/kanban/boards/" + boardId + "/select", { method: "POST" }); },
                moveIssue: function (wsId, projectId, boardId, issueId, statusId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/kanban/boards/" + boardId + "/issues/" + issueId + "/move", {
                        method: "POST",
                        body: { statusId: statusId }
                    });
                }
            },
            settings: {
                get: function (wsId, projectId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/kanban-settings"); },
                update: function (wsId, projectId, payload) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/kanban-settings", { method: "PUT", body: payload }); },
                updatePreference: function (wsId, projectId, swimlaneMode) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/kanban-settings/preference", { method: "PUT", body: { swimlaneMode: swimlaneMode } });
                }
            }
        },

        workflow: {
            get: function (wsId, projectId) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/workflow"); },
            createStatus: function (wsId, projectId, payload) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/workflow/statuses", { method: "POST", body: payload }); },
            updateStatus: function (wsId, projectId, statusId, payload) { return request("/workspaces/" + wsId + "/projects/" + projectId + "/workflow/statuses/" + statusId, { method: "PUT", body: payload }); },
            setStatusActive: function (wsId, projectId, statusId, active) {
                return request("/workspaces/" + wsId + "/projects/" + projectId + "/workflow/statuses/" + statusId + "/active", { method: "PATCH", body: { active: active } });
            },
            setInitialStatus: function (wsId, projectId, statusId) {
                return request("/workspaces/" + wsId + "/projects/" + projectId + "/workflow/statuses/" + statusId + "/initial", { method: "PUT" });
            },
            upsertTransition: function (wsId, projectId, payload) {
                return request("/workspaces/" + wsId + "/projects/" + projectId + "/workflow/transitions", { method: "PUT", body: payload });
            },
            saveTransitionRules: function (wsId, projectId, transitionId, payload) {
                return request("/workspaces/" + wsId + "/projects/" + projectId + "/workflow/transitions/" + transitionId + "/rules", { method: "PUT", body: payload });
            },
            approvals: {
                list: function (wsId, projectId, issueId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/workflow/approvals");
                },
                request: function (wsId, projectId, issueId, transitionId) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/workflow/transitions/" + transitionId + "/request-approval", { method: "POST" });
                },
                approve: function (wsId, projectId, issueId, runId, comment) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/workflow/approvals/" + runId + "/approve", {
                        method: "POST",
                        body: { comment: comment || null }
                    });
                },
                reject: function (wsId, projectId, issueId, runId, comment) {
                    return request("/workspaces/" + wsId + "/projects/" + projectId + "/issues/" + issueId + "/workflow/approvals/" + runId + "/reject", {
                        method: "POST",
                        body: { comment: comment }
                    });
                }
            }
        },

        notifications: {
            list: function (wsId) { return request("/workspaces/" + wsId + "/notifications"); },
            markRead: function (wsId, notificationId) { return request("/workspaces/" + wsId + "/notifications/" + notificationId + "/read", { method: "POST" }); },
            markUnread: function (wsId, notificationId) { return request("/workspaces/" + wsId + "/notifications/" + notificationId + "/unread", { method: "POST" }); },
            markAllRead: function (wsId) { return request("/workspaces/" + wsId + "/notifications/read-all", { method: "POST" }); },
            getPreferences: function (wsId) { return request("/workspaces/" + wsId + "/notification-preferences"); },
            updatePreferences: function (wsId, payload) { return request("/workspaces/" + wsId + "/notification-preferences", { method: "PUT", body: payload }); }
        },

        coffeeGames: {
            leaderboard: function (wsId) { return request("/workspaces/" + wsId + "/games/leaderboard"); },
            submitScore: function (wsId, gameKey, score) {
                return request("/workspaces/" + wsId + "/games/scores", {
                    method: "POST",
                    body: { gameKey: gameKey, score: score }
                });
            },
            challenges: function (wsId) { return request("/workspaces/" + wsId + "/games/challenges"); },
            createChallenge: function (wsId, opponentUserId, gameKey) {
                return request("/workspaces/" + wsId + "/games/challenges", {
                    method: "POST",
                    body: { opponentUserId: opponentUserId, gameKey: gameKey }
                });
            },
            submitChallengeScore: function (wsId, challengeId, score) {
                return request("/workspaces/" + wsId + "/games/challenges/" + challengeId + "/score", {
                    method: "POST",
                    body: { score: score }
                });
            },
            declineChallenge: function (wsId, challengeId) {
                return request("/workspaces/" + wsId + "/games/challenges/" + challengeId + "/decline", {
                    method: "POST"
                });
            }
        },

        workload: {
            get: function (wsId, filters) { return request("/workspaces/" + wsId + "/workload" + qs(filters)); }
        },

        events: {
            list: function (wsId, filters) { return request("/workspaces/" + wsId + "/events" + qs(filters)); },
            create: function (wsId, payload) { return request("/workspaces/" + wsId + "/events", { method: "POST", body: payload }); },
            update: function (wsId, eventId, payload) { return request("/workspaces/" + wsId + "/events/" + eventId, { method: "PUT", body: payload }); },
            delete: function (wsId, eventId) { return request("/workspaces/" + wsId + "/events/" + eventId, { method: "DELETE" }); }
        }
    };

    window.VyuhApi = VyuhApi;
})();
