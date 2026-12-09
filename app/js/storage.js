(function () {
    "use strict";

    const CACHE_KEYS = {
        projects: "vyuh_cache_projects",
        tasks: "vyuh_cache_tasks",
        events: "vyuh_cache_events",
        notifications: "vyuh_cache_notifications",
        profile: "productivity_profile"
    };

    const state = {
        initialized: false,
        initPromise: null,
        user: null,
        workspaces: [],
        activeWorkspaceId: null,
        members: [],
        projects: [],
        tasks: [],
        events: [],
        notifications: [],
        invitations: [],
        commentsMap: {}
    };

    function readJson(key, fallback) {
        try {
            const raw = localStorage.getItem(key);
            return raw ? JSON.parse(raw) : fallback;
        } catch (e) {
            return fallback;
        }
    }

    function writeJson(key, value) {
        try {
            localStorage.setItem(key, JSON.stringify(value));
            return true;
        } catch (e) {
            return false;
        }
    }

    function normalizeKey(value) {
        return String(value || "").trim().toUpperCase();
    }

    function statusToUiLabel(statusKey) {
        const key = normalizeKey(statusKey);
        if (!key || key === "OPEN" || key === "TODO" || key === "TO_DO" || key === "TO DO" || key === "BACKLOG") {
            return "To Do";
        }
        if (key === "IN_PROGRESS" || key === "IN PROGRESS" || key === "DOING") {
            return "In Progress";
        }
        if (key === "IN_REVIEW" || key === "IN REVIEW" || key === "REVIEW") {
            return "In Review";
        }
        if (key === "DONE" || key === "COMPLETE" || key === "COMPLETED" || key === "CLOSED") {
            return "Completed";
        }
        return String(statusKey || "To Do")
            .replace(/_/g, " ")
            .toLowerCase()
            .replace(/\b\w/g, function (c) { return c.toUpperCase(); });
    }

    function uiLabelToStatusKey(label) {
        const raw = String(label || "").trim();
        const lower = raw.toLowerCase();
        if (lower === "to do" || lower === "todo" || lower === "open") return "OPEN";
        if (lower === "in progress") return "IN_PROGRESS";
        if (lower === "in review") return "IN_REVIEW";
        if (lower === "complete" || lower === "completed" || lower === "done") return "DONE";
        return raw.toUpperCase().replace(/\s+/g, "_");
    }

    function priorityToUiLabel(priority) {
        const key = normalizeKey(priority);
        if (key === "LOW") return "Low";
        if (key === "HIGH") return "High";
        if (key === "CRITICAL" || key === "URGENT") return "Critical";
        return "Medium";
    }

    function uiPriorityToApi(priority) {
        const key = normalizeKey(priority);
        if (key === "LOW") return "LOW";
        if (key === "HIGH") return "HIGH";
        if (key === "CRITICAL" || key === "URGENT") return "CRITICAL";
        return "MEDIUM";
    }

    function suggestProjectKey(name) {
        const words = String(name || "").trim().toUpperCase().replace(/[^A-Z0-9\s]/g, "").split(/\s+/).filter(Boolean);
        let candidate = "";
        if (words.length >= 2) {
            candidate = words.map(function (w) { return w.charAt(0); }).join("").slice(0, 6);
        } else if (words.length === 1) {
            candidate = words[0].slice(0, 4);
        }
        candidate = candidate.replace(/[^A-Z0-9]/g, "");
        if (!/^[A-Z]/.test(candidate)) {
            candidate = "P" + candidate;
        }
        if (candidate.length < 2) {
            candidate = (candidate + "PRJ").slice(0, 3);
        }
        return candidate.slice(0, 10);
    }

    function memberNameById(userId) {
        if (!userId) return "Unassigned";
        const found = state.members.find(function (m) { return Number(m.userId) === Number(userId); });
        return found ? (found.fullName || found.email) : "User #" + userId;
    }

    function mapProject(raw) {
        const members = state.members.map(function (m) {
            return m.fullName || m.email || "?";
        });
        return Object.assign({}, raw, {
            id: raw.id,
            name: raw.name,
            projectKey: raw.projectKey,
            description: raw.description || "",
            priority: priorityToUiLabel(raw.priority),
            rawPriority: raw.priority || "MEDIUM",
            startDate: raw.startDate || "",
            dueDate: raw.dueDate || "",
            members: members
        });
    }

    function mapIssue(raw) {
        return Object.assign({}, raw, {
            id: raw.id,
            projectId: raw.projectId,
            issueKey: raw.issueKey,
            title: raw.summary,
            summary: raw.summary,
            description: raw.description || "",
            issueType: raw.issueType || "TASK",
            status: statusToUiLabel(raw.status),
            rawStatus: raw.status || "OPEN",
            priority: priorityToUiLabel(raw.priority),
            rawPriority: raw.priority || "MEDIUM",
            assigneeId: raw.assigneeId || null,
            assignee: raw.assigneeId ? memberNameById(raw.assigneeId) : "",
            reporterId: raw.reporterId || null,
            startDate: raw.startDate || "",
            dueDate: raw.dueDate || "",
            storyPoints: raw.storyPoints,
            acceptanceCriteria: raw.acceptanceCriteria || "",
            backlogRank: raw.backlogRank || "",
            sprintId: raw.sprintId || null,
            epicId: raw.epicId || null,
            parentIssueId: raw.parentIssueId || null,
            fixVersionId: raw.fixVersionId || null,
            affectedVersionId: raw.affectedVersionId || null,
            subtasks: Array.isArray(raw.subtasks) ? raw.subtasks : [],
            attachments: Array.isArray(raw.attachments) ? raw.attachments : []
        });
    }

    function mapEvent(raw) {
        return {
            id: raw.id,
            workspaceId: raw.workspaceId,
            projectId: raw.projectId || "",
            taskId: raw.issueId || "",
            issueId: raw.issueId || "",
            title: raw.title,
            date: raw.eventDate || raw.date || "",
            startTime: raw.startTime,
            endTime: raw.endTime,
            location: raw.location || "",
            color: raw.color || "lav"
        };
    }

    async function refreshAll() {
        if (!window.VyuhApi || !VyuhApi.getToken()) return state;

        const me = await VyuhApi.auth.me();
        state.user = me;
        VyuhApi.setCachedUser(me);

        const workspaces = await VyuhApi.workspaces.list();
        state.workspaces = Array.isArray(workspaces) ? workspaces : [];
        localStorage.setItem(VyuhApi.KEYS.workspaces, JSON.stringify(state.workspaces));

        const invitations = await VyuhApi.invitations.listMine().catch(function () { return []; });
        state.invitations = Array.isArray(invitations) ? invitations : [];

        let wsId = VyuhApi.getActiveWorkspaceId();
        const validWs = state.workspaces.some(function (ws) { return Number(ws.id) === Number(wsId); });
        if (!validWs) {
            const sharedWorkspace = state.workspaces.find(function (ws) {
                return ws.role === "MEMBER" || ws.role === "ADMIN";
            });
            wsId = sharedWorkspace ? sharedWorkspace.id : (state.workspaces.length ? state.workspaces[0].id : null);
            VyuhApi.setActiveWorkspaceId(wsId);
        }
        state.activeWorkspaceId = wsId;

        if (!wsId) {
            state.members = [];
            state.projects = [];
            state.tasks = [];
            state.events = [];
            state.notifications = [];
            emitAll();
            return state;
        }

        const results = await Promise.all([
            VyuhApi.workspaces.members(wsId).catch(function () { return []; }),
            VyuhApi.projects.list(wsId).catch(function () { return []; }),
            VyuhApi.issues.listWorkspace(wsId).catch(function () { return []; }),
            VyuhApi.events.list(wsId).catch(function () { return []; }),
            VyuhApi.notifications.list(wsId).catch(function () { return []; })
        ]);

        state.members = Array.isArray(results[0]) ? results[0] : [];
        localStorage.setItem(VyuhApi.KEYS.members, JSON.stringify(state.members));
        state.projects = (Array.isArray(results[1]) ? results[1] : []).map(mapProject);
        state.tasks = (Array.isArray(results[2]) ? results[2] : []).map(mapIssue);
        state.events = (Array.isArray(results[3]) ? results[3] : []).map(mapEvent);
        state.notifications = Array.isArray(results[4]) ? results[4] : [];

        writeJson(CACHE_KEYS.projects, state.projects);
        writeJson(CACHE_KEYS.tasks, state.tasks);
        writeJson(CACHE_KEYS.events, state.events);
        writeJson(CACHE_KEYS.notifications, state.notifications);

        state.initialized = true;
        emitAll();
        return state;
    }

    function emitAll() {
        window.dispatchEvent(new Event("projectsUpdated"));
        window.dispatchEvent(new Event("tasksUpdated"));
        window.dispatchEvent(new Event("eventsUpdated"));
        window.dispatchEvent(new Event("notificationsUpdated"));
        window.dispatchEvent(new CustomEvent("vyuhReady", { detail: state }));
    }

    async function refreshProjects() {
        const wsId = state.activeWorkspaceId || VyuhApi.getActiveWorkspaceId();
        if (!wsId) return [];
        const raw = await VyuhApi.projects.list(wsId);
        state.projects = (Array.isArray(raw) ? raw : []).map(mapProject);
        writeJson(CACHE_KEYS.projects, state.projects);
        window.dispatchEvent(new Event("projectsUpdated"));
        return state.projects;
    }

    async function refreshIssues() {
        const wsId = state.activeWorkspaceId || VyuhApi.getActiveWorkspaceId();
        if (!wsId) return [];
        const raw = await VyuhApi.issues.listWorkspace(wsId);
        state.tasks = (Array.isArray(raw) ? raw : []).map(mapIssue);
        writeJson(CACHE_KEYS.tasks, state.tasks);
        window.dispatchEvent(new Event("tasksUpdated"));
        return state.tasks;
    }

    async function refreshEvents() {
        const wsId = state.activeWorkspaceId || VyuhApi.getActiveWorkspaceId();
        if (!wsId) return [];
        const raw = await VyuhApi.events.list(wsId);
        state.events = (Array.isArray(raw) ? raw : []).map(mapEvent);
        writeJson(CACHE_KEYS.events, state.events);
        window.dispatchEvent(new Event("eventsUpdated"));
        return state.events;
    }

    async function refreshNotifications() {
        const wsId = state.activeWorkspaceId || VyuhApi.getActiveWorkspaceId();
        if (!wsId) return [];
        const [notifs, invites] = await Promise.all([
            VyuhApi.notifications.list(wsId).catch(function () { return []; }),
            VyuhApi.invitations.listMine().catch(function () { return []; })
        ]);
        state.notifications = Array.isArray(notifs) ? notifs : [];
        state.invitations = Array.isArray(invites) ? invites : [];
        writeJson(CACHE_KEYS.notifications, state.notifications);
        window.dispatchEvent(new Event("notificationsUpdated"));
        return state.notifications;
    }

    async function refreshMembers() {
        const wsId = state.activeWorkspaceId || VyuhApi.getActiveWorkspaceId();
        if (!wsId) return [];
        const members = await VyuhApi.workspaces.members(wsId);
        state.members = Array.isArray(members) ? members : [];
        localStorage.setItem(VyuhApi.KEYS.members, JSON.stringify(state.members));
        state.projects = state.projects.map(mapProject);
        state.tasks = state.tasks.map(mapIssue);
        emitAll();
        return state.members;
    }

    async function switchWorkspace(wsId) {
        VyuhApi.setActiveWorkspaceId(wsId);
        state.activeWorkspaceId = Number(wsId);
        await refreshAll();
        window.dispatchEvent(new CustomEvent("workspaceChanged", { detail: { workspaceId: state.activeWorkspaceId } }));
    }

    function init() {
        if (!state.initPromise) {
            state.initPromise = refreshAll().catch(function (err) {
                console.error("VyuhStore init error:", err);
                return state;
            });
        }
        return state.initPromise;
    }

    // Hydrate synchronous initial state from cache so initial render doesn't flash empty
    state.user = VyuhApi ? VyuhApi.getCachedUser() : null;
    state.activeWorkspaceId = VyuhApi ? VyuhApi.getActiveWorkspaceId() : null;
    state.workspaces = readJson(VyuhApi ? VyuhApi.KEYS.workspaces : "vyuh_workspaces", []);
    state.members = readJson(VyuhApi ? VyuhApi.KEYS.members : "vyuh_workspace_members", []);
    state.projects = readJson(CACHE_KEYS.projects, []);
    state.tasks = readJson(CACHE_KEYS.tasks, []);
    state.events = readJson(CACHE_KEYS.events, []);
    state.notifications = readJson(CACHE_KEYS.notifications, []);

    const Storage = {
        get: readJson,
        set: writeJson,
        getProjects: function () { return state.projects; },
        saveProjects: function (projects) {
            state.projects = Array.isArray(projects) ? projects : [];
            return writeJson(CACHE_KEYS.projects, state.projects);
        },
        getTasks: function () { return state.tasks; },
        saveTasks: function (tasks) {
            state.tasks = Array.isArray(tasks) ? tasks : [];
            return writeJson(CACHE_KEYS.tasks, state.tasks);
        },
        getEvents: function () { return state.events; },
        saveEvents: function (events) {
            state.events = Array.isArray(events) ? events : [];
            return writeJson(CACHE_KEYS.events, state.events);
        },
        getSettings: function () { return { initialDataCreated: true }; },
        saveSettings: function () { return true; },
        getTaskComments: function () { return state.commentsMap; },
        saveTaskComments: function (map) { state.commentsMap = map || {}; return true; },
        getProfile: function () {
            const u = state.user || (window.VyuhApi && VyuhApi.getCachedUser());
            if (u) {
                return {
                    userId: u.userId,
                    name: u.fullName || u.name || "",
                    email: u.email || "",
                    avatar: u.avatar || "",
                    role: u.role || "",
                    about: u.about || "",
                    reminder: String(u.reminder ?? 0),
                    dailySummary: Boolean(u.dailySummary)
                };
            }
            return readJson(CACHE_KEYS.profile, { name: "", email: "", avatar: "" });
        },
        saveProfile: function (profile) {
            return writeJson(CACHE_KEYS.profile, profile);
        },
        getNotifications: function () { return state.notifications; },
        saveNotifications: function (notifications) {
            state.notifications = Array.isArray(notifications) ? notifications : [];
            return writeJson(CACHE_KEYS.notifications, state.notifications);
        }
    };

    window.Storage = Storage;
    window.VyuhStore = {
        state: state,
        init: init,
        refreshAll: refreshAll,
        refreshProjects: refreshProjects,
        refreshIssues: refreshIssues,
        refreshEvents: refreshEvents,
        refreshNotifications: refreshNotifications,
        refreshMembers: refreshMembers,
        switchWorkspace: switchWorkspace,
        statusToUiLabel: statusToUiLabel,
        uiLabelToStatusKey: uiLabelToStatusKey,
        priorityToUiLabel: priorityToUiLabel,
        uiPriorityToApi: uiPriorityToApi,
        suggestProjectKey: suggestProjectKey,
        memberNameById: memberNameById,
        mapProject: mapProject,
        mapIssue: mapIssue,
        mapEvent: mapEvent,
        getActiveWorkspace: function () {
            return state.workspaces.find(function (w) {
                return Number(w.id) === Number(state.activeWorkspaceId);
            }) || null;
        }
    };
})();
