/* =========================================================
   VYUH - INTEGRATED BACKEND UPGRADE
   Preserves the original purple UI & Plus Jakarta Sans font
   while exposing full Jira/Heera backend features.
   ========================================================= */

(function () {
    "use strict";

    document.addEventListener("DOMContentLoaded", initializeUpgrade);

    function initializeUpgrade() {
        if (!window.Storage || !window.VyuhApi) return;

        injectUpgradeStylesheet();
        createModalHost();
        updateDashboardStats();
        bindTaskDetails();
        bindSearch();
        bindNotifications();
        bindProfile();

        window.addEventListener("tasksUpdated", refreshUpgrade);
        window.addEventListener("projectsUpdated", refreshUpgrade);
        window.addEventListener("notificationsUpdated", updateNotificationDot);
        window.addEventListener("vyuhReady", refreshUpgrade);
    }

    function injectUpgradeStylesheet() {
        if (document.querySelector("[data-integrated-upgrade-css]")) return;
        const link = document.createElement("link");
        link.rel = "stylesheet";
        link.href = "css/integrated-upgrade.css";
        link.dataset.integratedUpgradeCss = "true";
        document.head.appendChild(link);
    }

    function createModalHost() {
        if (document.getElementById("puModalHost")) return;
        const host = document.createElement("div");
        host.id = "puModalHost";
        host.className = "pu-modal-host";
        host.innerHTML = `
            <div class="pu-modal-backdrop" data-pu-close></div>
            <section class="pu-modal" role="dialog" aria-modal="true">
                <button type="button" class="pu-modal-close" data-pu-close aria-label="Close">&#215;</button>
                <div class="pu-modal-content" id="puModalContent"></div>
            </section>
        `;
        document.body.appendChild(host);
        host.addEventListener("click", function (event) {
            if (event.target.closest("[data-pu-close]")) closeModal();
        });
        document.addEventListener("keydown", function (event) {
            if (event.key === "Escape") closeModal();
        });
    }

    function openModal(title, content) {
        createModalHost();
        const host = document.getElementById("puModalHost");
        const contentHost = document.getElementById("puModalContent");
        if (!host || !contentHost) return;
        contentHost.innerHTML = `<h2 class="pu-modal-title">${escapeHTML(title)}</h2>${content}`;
        host.classList.add("pu-visible");
        document.body.classList.add("pu-modal-open");
    }

    function closeModal() {
        const host = document.getElementById("puModalHost");
        if (host) host.classList.remove("pu-visible");
        document.body.classList.remove("pu-modal-open");
    }

    function getWsId() {
        return (window.VyuhStore && VyuhStore.state.activeWorkspaceId) || VyuhApi.getActiveWorkspaceId();
    }

    function getProjects() {
        return Storage.getProjects() || [];
    }

    function getTasks() {
        return Storage.getTasks() || [];
    }

    function getMembers() {
        return (window.VyuhStore && VyuhStore.state.members) || [];
    }

    function escapeHTML(value) {
        return String(value == null ? "" : value).replace(/[&<>"']/g, function (char) {
            return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;" }[char];
        });
    }

    function normalizeStatus(status) {
        return String(status || "").trim().toLowerCase();
    }

    function isCompleted(task) {
        const s = normalizeStatus(task.rawStatus || task.status);
        return s === "done" || s === "completed" || s === "complete" || s === "closed";
    }

    function startOfDay(date) {
        const result = new Date(date);
        result.setHours(0, 0, 0, 0);
        return result;
    }

    function parseTaskDate(value) {
        const parts = String(value).split("-").map(Number);
        if (parts.length !== 3 || parts.some(Number.isNaN)) return new Date(value);
        return new Date(parts[0], parts[1] - 1, parts[2]);
    }

    function sameDay(a, b) {
        return a.getFullYear() === b.getFullYear() &&
            a.getMonth() === b.getMonth() &&
            a.getDate() === b.getDate();
    }

    function formatDateTime(iso) {
        if (!iso) return "";
        const d = new Date(iso);
        return Number.isNaN(d.getTime()) ? String(iso) : d.toLocaleString();
    }

    function refreshUpgrade() {
        updateDashboardStats();
        updateNotificationDot();
    }

    function updateNotificationDot() {
        const dot = document.querySelector(".greet .circle-btn .dot");
        if (!dot) return;
        const notifs = Storage.getNotifications() || [];
        const invites = (window.VyuhStore && VyuhStore.state.invitations) || [];
        const unread = notifs.some(function (n) { return !n.read; }) ||
            invites.some(function (inv) { return inv.status === "PENDING"; });
        dot.style.display = unread ? "block" : "none";
    }

    /* ---------------- DASHBOARD STATS ---------------- */

    function updateDashboardStats() {
        const tasks = getTasks();
        const today = startOfDay(new Date());

        const completed = tasks.filter(isCompleted).length;
        const inProgress = tasks.filter(function (task) {
            const s = normalizeStatus(task.rawStatus || task.status);
            return s === "in_progress" || s === "in progress";
        }).length;
        const dueToday = tasks.filter(function (task) {
            if (!task.dueDate || isCompleted(task)) return false;
            const d = parseTaskDate(task.dueDate);
            return !Number.isNaN(d.getTime()) && sameDay(d, today);
        }).length;
        const upcoming = tasks.filter(function (task) {
            if (!task.dueDate || isCompleted(task)) return false;
            const d = parseTaskDate(task.dueDate);
            return !Number.isNaN(d.getTime()) && startOfDay(d) > today;
        }).length;

        const values = [dueToday, inProgress, completed, upcoming];
        document.querySelectorAll(".stats .stat").forEach(function (card, index) {
            const number = card.querySelector(".n");
            if (!number || values[index] === undefined) return;
            const small = number.querySelector("small");
            number.textContent = String(values[index]) + " ";
            if (small) number.appendChild(small);
        });
    }

    /* ---------------- ISSUE DETAILS MODAL ---------------- */

    function bindTaskDetails() {
        document.addEventListener("click", function (event) {
            const action = event.target.closest("[data-pu-task-open]");
            if (action) {
                event.preventDefault();
                openTaskDetails(action.dataset.puTaskOpen, action.dataset.puProjectId);
                return;
            }
            const taskCard = event.target.closest("[data-task-id]");
            if (!taskCard || event.target.closest("button, a, input, select, textarea")) return;
            const taskId = taskCard.dataset.taskId;
            if (taskId) openTaskDetails(taskId, taskCard.dataset.projectId);
        });
    }

    async function openTaskDetails(taskId, projectIdHint, activeTab) {
        const wsId = getWsId();
        if (!wsId) return;

        const cached = getTasks().find(function (t) { return String(t.id) === String(taskId); });
        const projectId = projectIdHint || (cached && cached.projectId);
        if (!projectId) return;

        const tab = activeTab || "overview";
        openModal("Issue details", '<p class="pu-muted">Loading issue details...</p>');

        try {
            const [issueRaw, workflow, checklist, comments, attachments, watchers, worklogs, dependencies, activity, approvals, versions] = await Promise.all([
                VyuhApi.issues.get(wsId, projectId, taskId),
                VyuhApi.workflow.get(wsId, projectId).catch(function () { return { statuses: [], transitions: [] }; }),
                VyuhApi.issues.checklist.list(wsId, projectId, taskId).catch(function () { return []; }),
                VyuhApi.issues.comments.list(wsId, projectId, taskId).catch(function () { return []; }),
                VyuhApi.issues.attachments.list(wsId, projectId, taskId).catch(function () { return []; }),
                VyuhApi.issues.watchers.list(wsId, projectId, taskId).catch(function () { return []; }),
                VyuhApi.issues.worklogs.list(wsId, projectId, taskId).catch(function () { return []; }),
                VyuhApi.planning.dependencies.list(wsId, projectId, taskId).catch(function () { return []; }),
                VyuhApi.issues.activity.list(wsId, projectId, taskId).catch(function () { return []; }),
                VyuhApi.workflow.approvals.list(wsId, projectId, taskId).catch(function () { return []; }),
                VyuhApi.planning.versions.list(wsId, projectId).catch(function () { return []; })
            ]);

            const issue = VyuhStore.mapIssue(issueRaw);
            const members = getMembers();
            const me = VyuhStore.state.user;
            const isWatching = watchers.some(function (w) { return me && Number(w.userId) === Number(me.userId); });
            const projectIssues = getTasks().filter(function (t) { return Number(t.projectId) === Number(projectId) && Number(t.id) !== Number(issue.id); });
            const epics = projectIssues.filter(function (t) { return t.issueType === "EPIC"; });

            const activeStatuses = (workflow.statuses || []).filter(function (s) { return s.active !== false; });
            const currentStatusObj = activeStatuses.find(function (s) { return s.statusKey === issue.rawStatus; });
            const availableTransitions = (workflow.transitions || []).filter(function (tr) {
                return tr.enabled && currentStatusObj && Number(tr.fromStatusId) === Number(currentStatusObj.id);
            });

            const totalMinutes = worklogs.reduce(function (sum, w) { return sum + (Number(w.minutesSpent) || 0); }, 0);

            const content = `
                <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;margin-bottom:10px;">
                    <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;">
                        <span class="vy-key">${escapeHTML(issue.issueKey || "#" + issue.id)}</span>
                        <span class="vy-type-badge t-${escapeHTML(String(issue.issueType || "TASK").toLowerCase())}">${escapeHTML(issue.issueType)}</span>
                        <span class="vy-type-badge">${escapeHTML(currentStatusObj ? currentStatusObj.name : issue.status)}</span>
                    </div>
                    <button type="button" class="vy-btn-sm ${isWatching ? "primary" : "soft"}" id="vyToggleWatch">
                        ${isWatching ? "Watching" : "Watch"} (${watchers.length})
                    </button>
                </div>

                <div class="vy-section-subtabs" id="vyIssueTabs">
                    <button type="button" class="${tab === "overview" ? "active" : ""}" data-issue-tab="overview">Overview</button>
                    <button type="button" class="${tab === "subtasks" ? "active" : ""}" data-issue-tab="subtasks">Checklist (${checklist.length})</button>
                    <button type="button" class="${tab === "comments" ? "active" : ""}" data-issue-tab="comments">Comments (${comments.length})</button>
                    <button type="button" class="${tab === "work" ? "active" : ""}" data-issue-tab="work">Files &amp; Work (${attachments.length + worklogs.length})</button>
                    <button type="button" class="${tab === "workflow" ? "active" : ""}" data-issue-tab="workflow">Approvals &amp; Log</button>
                </div>

                <div id="vyIssueTabBody">
                    ${tab === "overview" ? renderOverviewTab() : ""}
                    ${tab === "subtasks" ? renderSubtasksTab() : ""}
                    ${tab === "comments" ? renderCommentsTab() : ""}
                    ${tab === "work" ? renderWorkTab() : ""}
                    ${tab === "workflow" ? renderWorkflowTab() : ""}
                </div>
            `;

            openModal(issue.issueKey + " · " + issue.summary, content);
            bindIssueModalEvents(wsId, projectId, issue, workflow, versions, checklist, comments, attachments, worklogs, dependencies, approvals);

            function renderOverviewTab() {
                const statusOptions = activeStatuses.length
                    ? activeStatuses.map(function (s) {
                        return `<option value="${escapeHTML(s.statusKey)}" ${s.statusKey === issue.rawStatus ? "selected" : ""}>${escapeHTML(s.name)}</option>`;
                    }).join("")
                    : ["OPEN", "IN_PROGRESS", "IN_REVIEW", "DONE"].map(function (k) {
                        return `<option value="${k}" ${k === issue.rawStatus ? "selected" : ""}>${escapeHTML(VyuhStore.statusToUiLabel(k))}</option>`;
                    }).join("");

                return `
                    <label class="pu-field-label">Summary</label>
                    <input class="pu-input" id="puTaskTitle" value="${escapeHTML(issue.summary || "")}">

                    <label class="pu-field-label">Description</label>
                    <textarea class="pu-textarea" id="puTaskDescription">${escapeHTML(issue.description || "")}</textarea>

                    <div class="pu-two-columns">
                        <div>
                            <label class="pu-field-label">Issue Type</label>
                            <select class="pu-input" id="puTaskType">
                                ${["TASK", "BUG", "STORY", "EPIC", "SUB_TASK"].map(function (t) {
                                    return `<option value="${t}" ${issue.issueType === t ? "selected" : ""}>${t}</option>`;
                                }).join("")}
                            </select>
                        </div>
                        <div>
                            <label class="pu-field-label">Priority</label>
                            <select class="pu-input" id="puTaskPriority">
                                ${["LOW", "MEDIUM", "HIGH", "CRITICAL"].map(function (p) {
                                    return `<option value="${p}" ${issue.rawPriority === p ? "selected" : ""}>${escapeHTML(VyuhStore.priorityToUiLabel(p))}</option>`;
                                }).join("")}
                            </select>
                        </div>
                    </div>

                    <div class="pu-two-columns">
                        <div>
                            <label class="pu-field-label">Status</label>
                            <select class="pu-input" id="puTaskStatus">${statusOptions}</select>
                        </div>
                        <div>
                            <label class="pu-field-label">Assignee</label>
                            <select class="pu-input" id="puTaskAssignee">
                                <option value="">Unassigned</option>
                                ${members.map(function (m) {
                                    return `<option value="${m.userId}" ${Number(issue.assigneeId) === Number(m.userId) ? "selected" : ""}>${escapeHTML(m.fullName)} (${escapeHTML(m.email)})</option>`;
                                }).join("")}
                            </select>
                        </div>
                    </div>

                    <div class="pu-two-columns">
                        <div>
                            <label class="pu-field-label">Start date</label>
                            <input class="pu-input" type="date" id="puTaskStartDate" value="${escapeHTML(issue.startDate || "")}">
                        </div>
                        <div>
                            <label class="pu-field-label">Due date</label>
                            <input class="pu-input" type="date" id="puTaskDueDate" value="${escapeHTML(issue.dueDate || "")}">
                        </div>
                    </div>

                    <div class="pu-two-columns">
                        <div>
                            <label class="pu-field-label">Story points</label>
                            <input class="pu-input" type="number" step="0.5" min="0" id="puTaskPoints" value="${issue.storyPoints != null ? escapeHTML(issue.storyPoints) : ""}">
                        </div>
                        <div>
                            <label class="pu-field-label">Epic</label>
                            <select class="pu-input" id="puTaskEpic">
                                <option value="">None</option>
                                ${epics.map(function (ep) {
                                    return `<option value="${ep.id}" ${Number(issue.epicId) === Number(ep.id) ? "selected" : ""}>${escapeHTML(ep.issueKey)} · ${escapeHTML(ep.summary)}</option>`;
                                }).join("")}
                            </select>
                        </div>
                    </div>

                    <div class="pu-two-columns">
                        <div>
                            <label class="pu-field-label">Fix version</label>
                            <select class="pu-input" id="puFixVersion">
                                <option value="">None</option>
                                ${versions.map(function (v) {
                                    return `<option value="${v.id}" ${Number(issue.fixVersionId) === Number(v.id) ? "selected" : ""}>${escapeHTML(v.name)} (${escapeHTML(v.version)})</option>`;
                                }).join("")}
                            </select>
                        </div>
                        <div>
                            <label class="pu-field-label">Affected version</label>
                            <select class="pu-input" id="puAffectedVersion">
                                <option value="">None</option>
                                ${versions.map(function (v) {
                                    return `<option value="${v.id}" ${Number(issue.affectedVersionId) === Number(v.id) ? "selected" : ""}>${escapeHTML(v.name)} (${escapeHTML(v.version)})</option>`;
                                }).join("")}
                            </select>
                        </div>
                    </div>

                    <label class="pu-field-label">Acceptance criteria</label>
                    <textarea class="pu-textarea" id="puAcceptanceCriteria" placeholder="Definition of done / acceptance criteria">${escapeHTML(issue.acceptanceCriteria || "")}</textarea>

                    <button type="button" class="pu-primary-button" id="puSaveTask">Save issue changes</button>
                    <button type="button" class="pu-secondary-button" style="width:100%;color:#e0525c;background:#fde2e4;" id="puDeleteIssue">Delete issue</button>
                `;
            }

            function renderSubtasksTab() {
                return `
                    <h3 class="pu-section-title">Checklist items</h3>
                    <div id="puSubtaskList">
                        ${checklist.map(function (item) {
                            return `
                                <label class="pu-subtask-row">
                                    <input type="checkbox" data-checklist-toggle="${item.id}" ${item.completed ? "checked" : ""}>
                                    <span>${escapeHTML(item.title)}</span>
                                    <button type="button" class="pu-remove-subtask" data-checklist-remove="${item.id}" aria-label="Remove">&#215;</button>
                                </label>
                            `;
                        }).join("") || '<p class="pu-muted">No checklist items yet.</p>'}
                    </div>
                    <div class="pu-inline-form">
                        <input class="pu-input" id="puNewSubtask" placeholder="Add a checklist item">
                        <button type="button" class="pu-secondary-button" id="puAddSubtask">Add</button>
                    </div>
                `;
            }

            function renderCommentsTab() {
                return `
                    <h3 class="pu-section-title">Comments</h3>
                    <div class="pu-comment-list">
                        ${comments.map(function (c) {
                            const isMine = me && Number(c.authorId) === Number(me.userId);
                            return `
                                <div class="pu-comment" data-comment-id="${c.id}">
                                    <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:4px;">
                                        <strong style="font-size:12px;">${escapeHTML(c.authorName || "Member")}</strong>
                                        ${isMine ? `<div style="display:flex;gap:6px;">
                                            <button type="button" class="vy-btn-sm" data-edit-comment="${c.id}">Edit</button>
                                            <button type="button" class="vy-btn-sm danger" data-delete-comment="${c.id}">Del</button>
                                        </div>` : ""}
                                    </div>
                                    <p>${escapeHTML(c.content || "")}</p>
                                    <small>${escapeHTML(formatDateTime(c.createdAt))}</small>
                                    <div style="margin-top:6px;">
                                        <button type="button" class="vy-btn-sm soft" data-comment-files="${c.id}">Comment files</button>
                                        <div id="vyCommentFiles-${c.id}" style="margin-top:6px;"></div>
                                    </div>
                                </div>
                            `;
                        }).join("") || '<p class="pu-muted">No comments yet.</p>'}
                    </div>
                    <label class="pu-field-label">Mention member (optional)</label>
                    <select class="pu-input" id="puCommentMention">
                        <option value="">No @mention</option>
                        ${members.map(function (m) {
                            return `<option value="${m.userId}">${escapeHTML(m.fullName)} (@${escapeHTML(m.email)})</option>`;
                        }).join("")}
                    </select>
                    <textarea class="pu-textarea" id="puNewComment" placeholder="Write a comment..." style="margin-top:8px;"></textarea>
                    <button type="button" class="pu-primary-button" id="puAddComment">Post comment</button>
                `;
            }

            function renderWorkTab() {
                return `
                    <h3 class="pu-section-title">Attachments</h3>
                    <input class="pu-input" type="file" id="puAttachmentInput">
                    <p class="pu-muted">Supports PNG, JPEG, GIF, WebP, PDF, XLS/XLSX, TXT, CSV, JSON, XML up to 10 MB.</p>
                    <div class="pu-attachment-list">
                        ${attachments.map(function (f) {
                            return `
                                <div class="pu-attachment-row">
                                    <span><b>${escapeHTML(f.fileName)}</b> (${Math.max(1, Math.ceil((f.fileSize || 0) / 1024))} KB)</span>
                                    <div style="display:flex;gap:6px;">
                                        <button type="button" class="vy-btn-sm" data-download-att="${f.id}" data-att-name="${escapeHTML(f.fileName)}">Download</button>
                                        <button type="button" class="vy-btn-sm danger" data-remove-att="${f.id}">Delete</button>
                                    </div>
                                </div>
                            `;
                        }).join("") || '<p class="pu-muted">No attachments yet.</p>'}
                    </div>

                    <div class="pu-section-divider"></div>
                    <h3 class="pu-section-title">Worklogs · Total ${totalMinutes} min</h3>
                    ${worklogs.map(function (w) {
                        return `
                            <div class="vy-card">
                                <div class="vy-card-head">
                                    <span class="vy-card-title">${escapeHTML(w.authorName || "Member")} · ${w.minutesSpent} min</span>
                                    <button type="button" class="vy-btn-sm danger" data-delete-worklog="${w.id}">Delete</button>
                                </div>
                                <div class="vy-card-sub">${escapeHTML(w.comment || "Logged work")} · ${escapeHTML(formatDateTime(w.createdAt))}</div>
                            </div>
                        `;
                    }).join("") || '<p class="pu-muted">No work logged yet.</p>'}
                    <div class="pu-two-columns" style="margin-top:8px;">
                        <input class="pu-input" type="number" min="1" max="1440" id="puWorkMinutes" placeholder="Minutes (1-1440)">
                        <input class="pu-input" id="puWorkNote" placeholder="Work note">
                    </div>
                    <button type="button" class="pu-secondary-button" style="width:100%;" id="puAddWorklog">Log time</button>

                    <div class="pu-section-divider"></div>
                    <h3 class="pu-section-title">Dependencies</h3>
                    ${dependencies.map(function (dep) {
                        return `
                            <div class="pu-attachment-row">
                                <span><b>${escapeHTML(dep.linkType)}</b> ${escapeHTML(dep.linkedIssueKey || "#" + dep.linkedIssueId)} · ${escapeHTML(dep.linkedIssueSummary || "")}</span>
                                <button type="button" class="vy-btn-sm danger" data-delete-dep="${dep.id}">Remove</button>
                            </div>
                        `;
                    }).join("") || '<p class="pu-muted">No issue links.</p>'}
                    <div class="pu-two-columns" style="margin-top:8px;">
                        <select class="pu-input" id="puDepType">
                            <option value="BLOCKS">BLOCKS</option>
                            <option value="BLOCKED_BY">BLOCKED_BY</option>
                            <option value="RELATES_TO">RELATES_TO</option>
                        </select>
                        <select class="pu-input" id="puDepTarget">
                            <option value="">Select issue...</option>
                            ${projectIssues.map(function (pi) {
                                return `<option value="${pi.id}">${escapeHTML(pi.issueKey)} · ${escapeHTML(pi.summary)}</option>`;
                            }).join("")}
                        </select>
                    </div>
                    <button type="button" class="pu-secondary-button" style="width:100%;" id="puAddDep">Add dependency</button>
                `;
            }

            function renderWorkflowTab() {
                return `
                    <h3 class="pu-section-title">Workflow transitions &amp; approvals</h3>
                    ${availableTransitions.length ? `
                        <div class="vy-btn-row" style="margin-bottom:10px;">
                            ${availableTransitions.map(function (tr) {
                                const target = (workflow.statuses || []).find(function (s) { return Number(s.id) === Number(tr.toStatusId); });
                                const needsApproval = tr.rules && Array.isArray(tr.rules.approvalStages) && tr.rules.approvalStages.length > 0;
                                return `
                                    <button type="button" class="vy-btn-sm ${needsApproval ? "soft" : "primary"}"
                                        data-transition-key="${escapeHTML(target ? target.statusKey : "")}"
                                        data-transition-id="${tr.id}"
                                        data-needs-approval="${needsApproval ? "1" : "0"}">
                                        ${needsApproval ? "Request approval: " : "Move to "}${escapeHTML(target ? target.name : tr.name)}
                                    </button>
                                `;
                            }).join("")}
                        </div>
                    ` : '<p class="pu-muted">No outgoing transitions configured from current status.</p>'}

                    ${approvals.map(function (run) {
                        return `
                            <div class="vy-card">
                                <div class="vy-card-head">
                                    <span class="vy-card-title">${escapeHTML(run.targetStatusName || "Transition")} · ${escapeHTML(run.status)}</span>
                                    <span class="vy-key">Stage ${run.currentStageOrder || 1}</span>
                                </div>
                                ${(run.steps || []).map(function (st) {
                                    return `<div class="vy-card-sub">Stage ${st.stageOrder}: ${escapeHTML(st.status)} ${st.decisionComment ? "— " + escapeHTML(st.decisionComment) : ""}</div>`;
                                }).join("")}
                                ${run.status === "PENDING" ? `
                                    <div class="vy-btn-row">
                                        <button type="button" class="vy-btn-sm primary" data-approve-run="${run.id}">Approve</button>
                                        <button type="button" class="vy-btn-sm danger" data-reject-run="${run.id}">Reject</button>
                                    </div>
                                ` : ""}
                            </div>
                        `;
                    }).join("")}

                    <div class="pu-section-divider"></div>
                    <h3 class="pu-section-title">Activity history (${activity.length})</h3>
                    ${activity.map(function (act) {
                        return `
                            <div class="pu-comment">
                                <p><b>${escapeHTML(act.actorName || "User")}</b> · ${escapeHTML(act.actionType || "")} ${act.fieldName ? "(" + escapeHTML(act.fieldName) + ")" : ""}</p>
                                ${act.oldValue || act.newValue ? `<p style="font-size:12px;color:#7b7894;">${escapeHTML(act.oldValue || "—")} → ${escapeHTML(act.newValue || "—")}</p>` : ""}
                                <small>${escapeHTML(formatDateTime(act.createdAt))}</small>
                            </div>
                        `;
                    }).join("") || '<p class="pu-muted">No activity recorded yet.</p>'}
                `;
            }
        } catch (err) {
            openModal("Issue details", `<p class="pu-muted">${escapeHTML(err.message || "Could not load issue.")}</p>`);
        }
    }

    function bindIssueModalEvents(wsId, projectId, issue, workflow, versions, checklist, comments, attachments, worklogs, dependencies, approvals) {
        const host = document.getElementById("puModalContent");
        if (!host) return;

        host.querySelectorAll("[data-issue-tab]").forEach(function (btn) {
            btn.addEventListener("click", function () {
                openTaskDetails(issue.id, projectId, btn.dataset.issueTab);
            });
        });

        const watchBtn = host.querySelector("#vyToggleWatch");
        if (watchBtn) {
            watchBtn.addEventListener("click", async function () {
                await VyuhApi.issues.watchers.toggle(wsId, projectId, issue.id);
                openTaskDetails(issue.id, projectId, "overview");
            });
        }

        const saveBtn = host.querySelector("#puSaveTask");
        if (saveBtn) {
            saveBtn.addEventListener("click", async function () {
                try {
                    const summary = host.querySelector("#puTaskTitle").value.trim();
                    if (!summary) { alert("Summary is required."); return; }
                    const newStatus = host.querySelector("#puTaskStatus").value;
                    const assigneeVal = host.querySelector("#puTaskAssignee").value;
                    const pointsVal = host.querySelector("#puTaskPoints").value;
                    const epicVal = host.querySelector("#puTaskEpic").value;
                    const startDate = host.querySelector("#puTaskStartDate").value || null;
                    const dueDate = host.querySelector("#puTaskDueDate").value || null;
                    const fixVersionId = host.querySelector("#puFixVersion").value ? Number(host.querySelector("#puFixVersion").value) : null;
                    const affectedVersionId = host.querySelector("#puAffectedVersion").value ? Number(host.querySelector("#puAffectedVersion").value) : null;

                    await VyuhApi.issues.update(wsId, projectId, issue.id, {
                        summary: summary,
                        description: host.querySelector("#puTaskDescription").value.trim(),
                        issueType: host.querySelector("#puTaskType").value,
                        priority: host.querySelector("#puTaskPriority").value,
                        assigneeId: assigneeVal ? Number(assigneeVal) : null,
                        epicId: epicVal ? Number(epicVal) : null,
                        parentIssueId: issue.parentIssueId || null,
                        storyPoints: pointsVal !== "" ? Number(pointsVal) : null,
                        acceptanceCriteria: host.querySelector("#puAcceptanceCriteria").value.trim(),
                        backlogRank: issue.backlogRank || null
                    });

                    await VyuhApi.planning.updateIssuePlanning(wsId, projectId, issue.id, {
                        fixVersionId: fixVersionId,
                        affectedVersionId: affectedVersionId,
                        startDate: startDate,
                        dueDate: dueDate
                    });

                    if (newStatus !== issue.rawStatus) {
                        await VyuhApi.issues.changeStatus(wsId, projectId, issue.id, newStatus);
                    }

                    await VyuhStore.refreshIssues();
                    openTaskDetails(issue.id, projectId, "overview");
                } catch (err) {
                    alert(err.message || "Could not save issue.");
                }
            });
        }

        const delBtn = host.querySelector("#puDeleteIssue");
        if (delBtn) {
            delBtn.addEventListener("click", async function () {
                if (!confirm("Delete issue " + issue.issueKey + "?")) return;
                try {
                    await VyuhApi.issues.delete(wsId, projectId, issue.id);
                    await VyuhStore.refreshIssues();
                    closeModal();
                } catch (err) {
                    alert(err.message || "Could not delete issue.");
                }
            });
        }

        const addSubtaskBtn = host.querySelector("#puAddSubtask");
        if (addSubtaskBtn) {
            addSubtaskBtn.addEventListener("click", async function () {
                const input = host.querySelector("#puNewSubtask");
                const title = input.value.trim();
                if (!title) return;
                await VyuhApi.issues.checklist.create(wsId, projectId, issue.id, title, false);
                openTaskDetails(issue.id, projectId, "subtasks");
            });
        }

        host.querySelectorAll("[data-checklist-toggle]").forEach(function (cb) {
            cb.addEventListener("change", async function () {
                await VyuhApi.issues.checklist.update(wsId, projectId, issue.id, cb.dataset.checklistToggle, { completed: cb.checked });
                openTaskDetails(issue.id, projectId, "subtasks");
            });
        });

        host.querySelectorAll("[data-checklist-remove]").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                await VyuhApi.issues.checklist.delete(wsId, projectId, issue.id, btn.dataset.checklistRemove);
                openTaskDetails(issue.id, projectId, "subtasks");
            });
        });

        const addCommentBtn = host.querySelector("#puAddComment");
        if (addCommentBtn) {
            addCommentBtn.addEventListener("click", async function () {
                const text = host.querySelector("#puNewComment").value.trim();
                if (!text) return;
                const mentionId = host.querySelector("#puCommentMention").value;
                await VyuhApi.issues.comments.create(wsId, projectId, issue.id, text, mentionId ? [Number(mentionId)] : []);
                openTaskDetails(issue.id, projectId, "comments");
            });
        }

        host.querySelectorAll("[data-edit-comment]").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                const existing = comments.find(function (c) { return String(c.id) === String(btn.dataset.editComment); });
                const next = prompt("Edit comment:", existing ? existing.content : "");
                if (!next || !next.trim()) return;
                await VyuhApi.issues.comments.update(wsId, projectId, issue.id, btn.dataset.editComment, next.trim(), []);
                openTaskDetails(issue.id, projectId, "comments");
            });
        });

        host.querySelectorAll("[data-delete-comment]").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                if (!confirm("Delete comment?")) return;
                await VyuhApi.issues.comments.delete(wsId, projectId, issue.id, btn.dataset.deleteComment);
                openTaskDetails(issue.id, projectId, "comments");
            });
        });

        host.querySelectorAll("[data-comment-files]").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                const cid = btn.dataset.commentFiles;
                const box = host.querySelector("#vyCommentFiles-" + cid);
                if (!box) return;
                const list = await VyuhApi.issues.comments.attachments.list(wsId, projectId, issue.id, cid).catch(function () { return []; });
                box.innerHTML = `
                    ${list.map(function (f) {
                        return `<div class="pu-attachment-row"><span>${escapeHTML(f.fileName)}</span><button type="button" class="vy-btn-sm" data-dl-ca="${cid}:${f.id}" data-ca-name="${escapeHTML(f.fileName)}">Download</button></div>`;
                    }).join("")}
                    <input type="file" data-up-ca="${cid}" style="margin-top:4px;font-size:11px;">
                `;
                box.querySelectorAll("[data-dl-ca]").forEach(function (dl) {
                    dl.addEventListener("click", async function () {
                        const parts = dl.dataset.dlCa.split(":");
                        const blob = await VyuhApi.issues.comments.attachments.downloadBlob(wsId, projectId, issue.id, parts[0], parts[1]);
                        triggerBlobDownload(blob, dl.dataset.caName);
                    });
                });
                const up = box.querySelector("[data-up-ca]");
                if (up) {
                    up.addEventListener("change", async function () {
                        const file = up.files && up.files[0];
                        if (!file) return;
                        await VyuhApi.issues.comments.attachments.upload(wsId, projectId, issue.id, cid, file);
                        btn.click();
                    });
                }
            });
        });

        const attInput = host.querySelector("#puAttachmentInput");
        if (attInput) {
            attInput.addEventListener("change", async function () {
                const file = attInput.files && attInput.files[0];
                if (!file) return;
                try {
                    await VyuhApi.issues.attachments.upload(wsId, projectId, issue.id, file);
                    openTaskDetails(issue.id, projectId, "work");
                } catch (err) {
                    alert(err.message || "Upload failed.");
                }
            });
        }

        host.querySelectorAll("[data-download-att]").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                const blob = await VyuhApi.issues.attachments.downloadBlob(wsId, projectId, issue.id, btn.dataset.downloadAtt);
                triggerBlobDownload(blob, btn.dataset.attName);
            });
        });

        host.querySelectorAll("[data-remove-att]").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                await VyuhApi.issues.attachments.delete(wsId, projectId, issue.id, btn.dataset.removeAtt);
                openTaskDetails(issue.id, projectId, "work");
            });
        });

        const addWorkBtn = host.querySelector("#puAddWorklog");
        if (addWorkBtn) {
            addWorkBtn.addEventListener("click", async function () {
                const mins = Number(host.querySelector("#puWorkMinutes").value);
                const note = host.querySelector("#puWorkNote").value.trim();
                if (!mins || mins < 1 || mins > 1440) { alert("Enter minutes between 1 and 1440."); return; }
                await VyuhApi.issues.worklogs.create(wsId, projectId, issue.id, mins, note);
                openTaskDetails(issue.id, projectId, "work");
            });
        }

        host.querySelectorAll("[data-delete-worklog]").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                await VyuhApi.issues.worklogs.delete(wsId, projectId, issue.id, btn.dataset.deleteWorklog);
                openTaskDetails(issue.id, projectId, "work");
            });
        });

        const addDepBtn = host.querySelector("#puAddDep");
        if (addDepBtn) {
            addDepBtn.addEventListener("click", async function () {
                const linkedId = host.querySelector("#puDepTarget").value;
                const linkType = host.querySelector("#puDepType").value;
                if (!linkedId) return;
                try {
                    await VyuhApi.planning.dependencies.create(wsId, projectId, issue.id, Number(linkedId), linkType);
                    openTaskDetails(issue.id, projectId, "work");
                } catch (err) {
                    alert(err.message || "Could not add dependency.");
                }
            });
        }

        host.querySelectorAll("[data-delete-dep]").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                await VyuhApi.planning.dependencies.delete(wsId, projectId, btn.dataset.deleteDep);
                openTaskDetails(issue.id, projectId, "work");
            });
        });

        host.querySelectorAll("[data-transition-id]").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                try {
                    if (btn.dataset.needsApproval === "1") {
                        await VyuhApi.workflow.approvals.request(wsId, projectId, issue.id, btn.dataset.transitionId);
                    } else {
                        await VyuhApi.issues.changeStatus(wsId, projectId, issue.id, btn.dataset.transitionKey);
                        await VyuhStore.refreshIssues();
                    }
                    openTaskDetails(issue.id, projectId, "workflow");
                } catch (err) {
                    alert(err.message || "Transition blocked.");
                }
            });
        });

        host.querySelectorAll("[data-approve-run]").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                const comment = prompt("Approval comment (optional):", "") || "";
                try {
                    await VyuhApi.workflow.approvals.approve(wsId, projectId, issue.id, btn.dataset.approveRun, comment);
                    await VyuhStore.refreshIssues();
                    openTaskDetails(issue.id, projectId, "workflow");
                } catch (err) {
                    alert(err.message || "Could not approve.");
                }
            });
        });

        host.querySelectorAll("[data-reject-run]").forEach(function (btn) {
            btn.addEventListener("click", async function () {
                const comment = prompt("Rejection reason (required):", "");
                if (!comment || !comment.trim()) return;
                try {
                    await VyuhApi.workflow.approvals.reject(wsId, projectId, issue.id, btn.dataset.rejectRun, comment.trim());
                    openTaskDetails(issue.id, projectId, "workflow");
                } catch (err) {
                    alert(err.message || "Could not reject.");
                }
            });
        });
    }

    function triggerBlobDownload(blob, filename) {
        const url = URL.createObjectURL(blob);
        const a = document.createElement("a");
        a.href = url;
        a.download = filename || "download";
        document.body.appendChild(a);
        a.click();
        a.remove();
        setTimeout(function () { URL.revokeObjectURL(url); }, 1000);
    }

    /* ---------------- SEARCH ---------------- */

    function bindSearch() {
        document.addEventListener("click", function (event) {
            const searchButton = event.target.closest("[data-pu-search]");
            if (!searchButton) return;
            event.preventDefault();
            openSearch();
        });
        document.addEventListener("keydown", function (event) {
            if ((event.ctrlKey || event.metaKey) && event.key.toLowerCase() === "k") {
                event.preventDefault();
                openSearch();
            }
        });
    }

    function openSearch() {
        openModal("Search workspace", `
            <input class="pu-input" id="puSearchInput" placeholder="Search projects, issue keys (e.g. PROJ-1), status, priority...">
            <div class="pu-search-results" id="puSearchResults">
                <p class="pu-muted">Start typing to search your workspace.</p>
            </div>
        `);
        const input = document.getElementById("puSearchInput");
        input.addEventListener("input", function () { renderSearchResults(input.value); });
        renderSearchResults("");
        input.focus();
    }

    function renderSearchResults(query) {
        const results = document.getElementById("puSearchResults");
        if (!results) return;
        const term = query.trim().toLowerCase();

        const projectResults = getProjects().filter(function (p) {
            return !term || [p.name, p.projectKey, p.description, p.priority].some(function (v) {
                return String(v || "").toLowerCase().includes(term);
            });
        });
        const taskResults = getTasks().filter(function (t) {
            return !term || [t.issueKey, t.summary, t.description, t.status, t.priority, t.issueType, t.assignee].some(function (v) {
                return String(v || "").toLowerCase().includes(term);
            });
        });

        results.innerHTML = `
            <h3 class="pu-section-title">Projects (${projectResults.length})</h3>
            ${projectResults.map(function (p) {
                return `<a class="pu-search-result" style="text-decoration:none;" href="detail.html?id=${p.id}">
                    <strong>[${escapeHTML(p.projectKey)}] ${escapeHTML(p.name)}</strong>
                    <small>${escapeHTML(p.priority)} priority</small>
                </a>`;
            }).join("") || '<p class="pu-muted">No matching projects.</p>'}
            <h3 class="pu-section-title">Issues (${taskResults.length})</h3>
            ${taskResults.map(function (t) {
                return `<button type="button" class="pu-search-result pu-search-task" data-pu-task-open="${t.id}" data-pu-project-id="${t.projectId}">
                    <strong><span class="vy-key">${escapeHTML(t.issueKey || "")}</span> ${escapeHTML(t.summary)}</strong>
                    <small>${escapeHTML(t.issueType)} · ${escapeHTML(t.status)} · ${escapeHTML(t.priority)}</small>
                </button>`;
            }).join("") || '<p class="pu-muted">No matching issues.</p>'}
        `;
    }

    /* ---------------- NOTIFICATIONS, INVITES & PREFERENCES ---------------- */

    function bindNotifications() {
        const notificationButton = document.getElementById("homeNotificationBtn");
        if (notificationButton) {
            notificationButton.style.cursor = "pointer";
            notificationButton.addEventListener("click", function (event) {
                event.preventDefault();
                openNotifications("alerts");
            });
        }
    }

    async function openNotifications(tabName) {
        const wsId = getWsId();
        const tab = tabName || "alerts";
        openModal("Notifications & Invites", '<p class="pu-muted">Loading...</p>');

        try {
            const [notifs, invites, prefs] = await Promise.all([
                wsId ? VyuhApi.notifications.list(wsId).catch(function () { return []; }) : Promise.resolve([]),
                VyuhApi.invitations.listMine().catch(function () { return []; }),
                wsId ? VyuhApi.notifications.getPreferences(wsId).catch(function () { return null; }) : Promise.resolve(null)
            ]);
            Storage.saveNotifications(notifs);
            if (window.VyuhStore) VyuhStore.state.invitations = invites;
            updateNotificationDot();

            openModal("Notifications & Invites", `
                <div class="vy-section-subtabs">
                    <button type="button" class="${tab === "alerts" ? "active" : ""}" data-notif-tab="alerts">Alerts (${notifs.length})</button>
                    <button type="button" class="${tab === "invites" ? "active" : ""}" data-notif-tab="invites">Invitations (${invites.length})</button>
                    <button type="button" class="${tab === "prefs" ? "active" : ""}" data-notif-tab="prefs">Preferences</button>
                </div>
                ${tab === "alerts" ? `
                    <div class="pu-notification-list">
                        ${notifs.map(function (n) {
                            return `<div class="pu-notification ${n.read ? "pu-read" : ""}">
                                <strong>${escapeHTML(n.title || n.type || "Notification")}</strong>
                                <p>${escapeHTML(n.message || "")}</p>
                                <div style="display:flex;justify-content:space-between;align-items:center;">
                                    <small>${escapeHTML(formatDateTime(n.createdAt))}</small>
                                    <button type="button" class="vy-btn-sm" data-toggle-read="${n.id}" data-is-read="${n.read ? "1" : "0"}">${n.read ? "Mark unread" : "Mark read"}</button>
                                </div>
                            </div>`;
                        }).join("") || '<p class="pu-muted">You have no notifications.</p>'}
                    </div>
                    ${notifs.length ? '<button type="button" class="pu-secondary-button" style="width:100%;" id="vyMarkAllRead">Mark all as read</button>' : ""}
                ` : ""}
                ${tab === "invites" ? `
                    <div class="pu-notification-list">
                        ${invites.map(function (inv) {
                            return `<div class="vy-card">
                                <div class="vy-card-head">
                                    <span class="vy-card-title">${escapeHTML(inv.workspaceName)}</span>
                                    <span class="vy-key">${escapeHTML(inv.role)} · ${escapeHTML(inv.status)}</span>
                                </div>
                                <div class="vy-card-sub">Invited by ${escapeHTML(inv.inviterName)} (${escapeHTML(inv.status)})</div>
                                ${inv.status === "PENDING" ? `
                                    <div class="vy-btn-row">
                                        <button type="button" class="vy-btn-sm primary" data-accept-inv="${inv.id}">Accept</button>
                                        <button type="button" class="vy-btn-sm danger" data-decline-inv="${inv.id}">Decline</button>
                                    </div>
                                ` : ""}
                            </div>`;
                        }).join("") || '<p class="pu-muted">No workspace invitations.</p>'}
                    </div>
                ` : ""}
                ${tab === "prefs" && prefs ? `
                    <form id="vyNotifPrefsForm">
                        <div class="vy-check-grid">
                            <label class="vy-check-item"><input type="checkbox" name="inAppEnabled" ${prefs.inAppEnabled ? "checked" : ""}> In-app notifications</label>
                            <label class="vy-check-item"><input type="checkbox" name="emailEnabled" ${prefs.emailEnabled ? "checked" : ""}> Email notifications</label>
                            <label class="vy-check-item"><input type="checkbox" name="notifyOnAssignment" ${prefs.notifyOnAssignment ? "checked" : ""}> Notify on assignment</label>
                            <label class="vy-check-item"><input type="checkbox" name="notifyOnCommentMention" ${prefs.notifyOnCommentMention ? "checked" : ""}> Notify on comment &amp; @mention</label>
                            <label class="vy-check-item"><input type="checkbox" name="notifyOnIssueUpdate" ${prefs.notifyOnIssueUpdate ? "checked" : ""}> Notify on issue updates</label>
                            <label class="vy-check-item"><input type="checkbox" name="notifyOnWorkflowChange" ${prefs.notifyOnWorkflowChange ? "checked" : ""}> Notify on workflow &amp; approvals</label>
                        </div>
                        <button type="submit" class="pu-primary-button">Save notification preferences</button>
                    </form>
                ` : ""}
            `);

            const host = document.getElementById("puModalContent");
            host.querySelectorAll("[data-notif-tab]").forEach(function (btn) {
                btn.addEventListener("click", function () { openNotifications(btn.dataset.notifTab); });
            });
            host.querySelectorAll("[data-toggle-read]").forEach(function (btn) {
                btn.addEventListener("click", async function () {
                    if (btn.dataset.isRead === "1") await VyuhApi.notifications.markUnread(wsId, btn.dataset.toggleRead);
                    else await VyuhApi.notifications.markRead(wsId, btn.dataset.toggleRead);
                    openNotifications("alerts");
                });
            });
            const markAllBtn = host.querySelector("#vyMarkAllRead");
            if (markAllBtn) {
                markAllBtn.addEventListener("click", async function () {
                    await VyuhApi.notifications.markAllRead(wsId);
                    openNotifications("alerts");
                });
            }
            host.querySelectorAll("[data-accept-inv]").forEach(function (btn) {
                btn.addEventListener("click", async function () {
                    const accepted = await VyuhApi.invitations.accept(btn.dataset.acceptInv);
                    if (accepted && accepted.workspaceId) {
                        await VyuhStore.switchWorkspace(accepted.workspaceId);
                    }
                    await VyuhStore.refreshAll();
                    openNotifications("invites");
                });
            });
            host.querySelectorAll("[data-decline-inv]").forEach(function (btn) {
                btn.addEventListener("click", async function () {
                    await VyuhApi.invitations.decline(btn.dataset.declineInv);
                    openNotifications("invites");
                });
            });
            const prefsForm = host.querySelector("#vyNotifPrefsForm");
            if (prefsForm) {
                prefsForm.addEventListener("submit", async function (e) {
                    e.preventDefault();
                    await VyuhApi.notifications.updatePreferences(wsId, {
                        inAppEnabled: prefsForm.elements.inAppEnabled.checked,
                        emailEnabled: prefsForm.elements.emailEnabled.checked,
                        notifyOnAssignment: prefsForm.elements.notifyOnAssignment.checked,
                        notifyOnCommentMention: prefsForm.elements.notifyOnCommentMention.checked,
                        notifyOnIssueUpdate: prefsForm.elements.notifyOnIssueUpdate.checked,
                        notifyOnWorkflowChange: prefsForm.elements.notifyOnWorkflowChange.checked
                    });
                    alert("Preferences saved.");
                });
            }
        } catch (err) {
            openModal("Notifications", `<p class="pu-muted">${escapeHTML(err.message)}</p>`);
        }
    }

    /* ---------------- WORKSPACE, TEAM, PERMISSIONS & WORKLOAD HUB ---------------- */

    async function openWorkspaceHub(tabName) {
        const tab = tabName || "workspaces";
        const wsId = getWsId();
        const activeWs = VyuhStore.getActiveWorkspace();
        openModal("Workspace & Team", '<p class="pu-muted">Loading workspace...</p>');

        try {
            const workspaces = await VyuhApi.workspaces.list();
            VyuhStore.state.workspaces = workspaces;
            const members = wsId ? await VyuhApi.workspaces.members(wsId).catch(function () { return []; }) : [];
            const sentInvites = wsId && activeWs && (activeWs.role === "OWNER" || activeWs.role === "ADMIN")
                ? await VyuhApi.invitations.listWorkspace(wsId).catch(function () { return []; })
                : [];
            const perms = wsId && activeWs && (activeWs.role === "OWNER" || activeWs.role === "ADMIN")
                ? await VyuhApi.adminPermissions.get(wsId).catch(function () { return null; })
                : null;

            openModal("Workspace & Team", `
                <div class="vy-section-subtabs">
                    <button type="button" class="${tab === "workspaces" ? "active" : ""}" data-hub-tab="workspaces">Workspaces</button>
                    <button type="button" class="${tab === "members" ? "active" : ""}" data-hub-tab="members">Team (${members.length})</button>
                    <button type="button" class="${tab === "permissions" ? "active" : ""}" data-hub-tab="permissions">Permissions</button>
                    <button type="button" class="${tab === "workload" ? "active" : ""}" data-hub-tab="workload">Workload</button>
                </div>
                <div id="vyHubBody"></div>
            `);

            const host = document.getElementById("puModalContent");
            const body = document.getElementById("vyHubBody");
            host.querySelectorAll("[data-hub-tab]").forEach(function (btn) {
                btn.addEventListener("click", function () { openWorkspaceHub(btn.dataset.hubTab); });
            });

            if (tab === "workspaces") {
                body.innerHTML = `
                    ${workspaces.map(function (w) {
                        const isCur = Number(w.id) === Number(wsId);
                        return `<div class="vy-card">
                            <div class="vy-card-head">
                                <span class="vy-card-title">${escapeHTML(w.name)}</span>
                                <span class="vy-key">${escapeHTML(w.role)}</span>
                            </div>
                            <div class="vy-btn-row">
                                <button type="button" class="vy-btn-sm ${isCur ? "primary" : "soft"}" data-switch-ws="${w.id}">${isCur ? "Active" : "Switch"}</button>
                                <button type="button" class="vy-btn-sm" data-rename-ws="${w.id}" data-ws-name="${escapeHTML(w.name)}">Rename</button>
                                ${w.role === "OWNER" && workspaces.length > 1 ? `<button type="button" class="vy-btn-sm danger" data-delete-ws="${w.id}">Delete</button>` : ""}
                            </div>
                        </div>`;
                    }).join("")}
                    <div class="pu-inline-form">
                        <input class="pu-input" id="vyNewWsName" placeholder="New workspace name">
                        <button type="button" class="pu-secondary-button" id="vyCreateWsBtn">Create</button>
                    </div>
                `;
                body.querySelectorAll("[data-switch-ws]").forEach(function (btn) {
                    btn.addEventListener("click", async function () {
                        await VyuhStore.switchWorkspace(btn.dataset.switchWs);
                        closeModal();
                    });
                });
                body.querySelectorAll("[data-rename-ws]").forEach(function (btn) {
                    btn.addEventListener("click", async function () {
                        const next = prompt("Workspace name:", btn.dataset.wsName);
                        if (!next || !next.trim()) return;
                        try {
                            await VyuhApi.workspaces.rename(btn.dataset.renameWs, next.trim());
                            await VyuhStore.refreshAll();
                            openWorkspaceHub("workspaces");
                        } catch (e) { alert(e.message); }
                    });
                });
                body.querySelectorAll("[data-delete-ws]").forEach(function (btn) {
                    btn.addEventListener("click", async function () {
                        if (!confirm("Delete this workspace and all its projects/issues?")) return;
                        try {
                            await VyuhApi.workspaces.delete(btn.dataset.deleteWs);
                            await VyuhStore.refreshAll();
                            openWorkspaceHub("workspaces");
                        } catch (e) { alert(e.message); }
                    });
                });
                body.querySelector("#vyCreateWsBtn").addEventListener("click", async function () {
                    const name = body.querySelector("#vyNewWsName").value.trim();
                    if (!name) return;
                    const created = await VyuhApi.workspaces.create(name);
                    await VyuhStore.switchWorkspace(created.id);
                    openWorkspaceHub("workspaces");
                });
            } else if (tab === "members") {
                body.innerHTML = `
                    <h3 class="pu-section-title">Members</h3>
                    ${members.map(function (m) {
                        return `<div class="vy-card">
                            <div class="vy-card-head">
                                <div>
                                    <div class="vy-card-title">${escapeHTML(m.fullName)}</div>
                                    <div class="vy-card-sub">${escapeHTML(m.email)}</div>
                                </div>
                                <span class="vy-key">${escapeHTML(m.role)}</span>
                            </div>
                            ${m.role !== "OWNER" ? `<div class="vy-btn-row">
                                <button type="button" class="vy-btn-sm" data-role-user="${m.userId}" data-next-role="${m.role === "ADMIN" ? "MEMBER" : "ADMIN"}">Make ${m.role === "ADMIN" ? "MEMBER" : "ADMIN"}</button>
                                <button type="button" class="vy-btn-sm danger" data-remove-user="${m.userId}">Remove</button>
                            </div>` : ""}
                        </div>`;
                    }).join("")}
                    <div class="pu-section-divider"></div>
                    <h3 class="pu-section-title">Invite or Add User</h3>
                    <input class="pu-input" id="vyInviteEmail" type="email" placeholder="user@example.com">
                    <div class="pu-two-columns" style="margin-top:8px;">
                        <select class="pu-input" id="vyInviteRole">
                            <option value="MEMBER">MEMBER</option>
                            <option value="ADMIN">ADMIN</option>
                        </select>
                        <button type="button" class="pu-secondary-button" style="margin:0;" id="vySendInviteBtn">Send Invite</button>
                    </div>
                    <button type="button" class="pu-primary-button" id="vyDirectAddBtn">Add Directly to Workspace</button>
                    ${sentInvites.length ? `
                        <div class="pu-section-divider"></div>
                        <h3 class="pu-section-title">Sent Invitations</h3>
                        ${sentInvites.map(function (inv) {
                            return `<div class="pu-attachment-row">
                                <span>${escapeHTML(inv.inviteeEmail)} (${escapeHTML(inv.role)} · ${escapeHTML(inv.status)})</span>
                                <button type="button" class="vy-btn-sm danger" data-revoke-inv="${inv.id}">Revoke</button>
                            </div>`;
                        }).join("")}
                    ` : ""}
                `;
                body.querySelectorAll("[data-role-user]").forEach(function (btn) {
                    btn.addEventListener("click", async function () {
                        try {
                            await VyuhApi.workspaces.updateMemberRole(wsId, btn.dataset.roleUser, btn.dataset.nextRole);
                            await VyuhStore.refreshMembers();
                            openWorkspaceHub("members");
                        } catch (e) { alert(e.message); }
                    });
                });
                body.querySelectorAll("[data-remove-user]").forEach(function (btn) {
                    btn.addEventListener("click", async function () {
                        if (!confirm("Remove this member from workspace?")) return;
                        try {
                            await VyuhApi.workspaces.removeMember(wsId, btn.dataset.removeUser);
                            await VyuhStore.refreshMembers();
                            openWorkspaceHub("members");
                        } catch (e) { alert(e.message); }
                    });
                });
                body.querySelector("#vySendInviteBtn").addEventListener("click", async function () {
                    const email = body.querySelector("#vyInviteEmail").value.trim();
                    const role = body.querySelector("#vyInviteRole").value;
                    if (!email) return;
                    try {
                        await VyuhApi.invitations.invite(wsId, email, role);
                        openWorkspaceHub("members");
                    } catch (e) { alert(e.message); }
                });
                body.querySelector("#vyDirectAddBtn").addEventListener("click", async function () {
                    const email = body.querySelector("#vyInviteEmail").value.trim();
                    if (!email) return;
                    try {
                        await VyuhApi.workspaces.addMember(wsId, email);
                        await VyuhStore.refreshMembers();
                        openWorkspaceHub("members");
                    } catch (e) { alert(e.message); }
                });
                body.querySelectorAll("[data-revoke-inv]").forEach(function (btn) {
                    btn.addEventListener("click", async function () {
                        await VyuhApi.invitations.revoke(wsId, btn.dataset.revokeInv);
                        openWorkspaceHub("members");
                    });
                });
            } else if (tab === "permissions") {
                if (!perms) {
                    body.innerHTML = '<p class="pu-muted">Only workspace owners or authorized admins can view admin permissions.</p>';
                } else {
                    const isOwner = activeWs && activeWs.role === "OWNER";
                    const fields = [
                        ["canRenameWorkspace", "Rename workspace"],
                        ["canAddMembers", "Add members directly"],
                        ["canSendInvitations", "Send invitations"],
                        ["canRemoveMembers", "Remove members"],
                        ["canChangeMemberRoles", "Change member roles"],
                        ["canManagePermissions", "Manage permissions"],
                        ["canCreateProjects", "Create projects"],
                        ["canDeleteProjects", "Delete projects"],
                        ["canManageProjectSettings", "Manage project & workflow settings"],
                        ["canDeleteIssues", "Delete issues"]
                    ];
                    body.innerHTML = `
                        <form id="vyPermsForm">
                            <div class="vy-check-grid">
                                ${fields.map(function (f) {
                                    return `<label class="vy-check-item">
                                        <input type="checkbox" name="${f[0]}" ${perms[f[0]] ? "checked" : ""} ${isOwner ? "" : "disabled"}>
                                        ${escapeHTML(f[1])}
                                    </label>`;
                                }).join("")}
                            </div>
                            ${isOwner ? '<button type="submit" class="pu-primary-button">Save admin permissions</button>' : '<p class="pu-muted">Only the workspace owner can edit permissions.</p>'}
                        </form>
                    `;
                    const form = body.querySelector("#vyPermsForm");
                    if (form && isOwner) {
                        form.addEventListener("submit", async function (e) {
                            e.preventDefault();
                            const payload = {};
                            fields.forEach(function (f) { payload[f[0]] = form.elements[f[0]].checked; });
                            await VyuhApi.adminPermissions.update(wsId, payload);
                            alert("Admin permissions saved.");
                        });
                    }
                }
            } else if (tab === "workload") {
                const workload = await VyuhApi.workload.get(wsId).catch(function (e) { return { error: e.message }; });
                if (workload.error) {
                    body.innerHTML = `<p class="pu-muted">${escapeHTML(workload.error)}</p>`;
                } else {
                    const s = workload.summary || workload;
                    const items = workload.members || workload.memberWorkloads || [];
                    body.innerHTML = `
                        <div class="vy-stat-grid">
                            <div class="vy-stat-box"><small>Total Issues</small><strong>${s.totalIssues ?? 0}</strong></div>
                            <div class="vy-stat-box"><small>Unassigned</small><strong>${s.unassignedIssues ?? 0}</strong></div>
                            <div class="vy-stat-box"><small>Overdue</small><strong>${s.overdueIssues ?? 0}</strong></div>
                            <div class="vy-stat-box"><small>Overloaded Members</small><strong>${s.overloadedMembers ?? 0}</strong></div>
                        </div>
                        ${items.map(function (m) {
                            return `<div class="vy-card">
                                <div class="vy-card-head">
                                    <span class="vy-card-title">${escapeHTML(m.fullName || m.email)}</span>
                                    <span class="vy-key">${m.utilizationPercentage != null ? Math.round(m.utilizationPercentage) + "% load" : (m.totalIssues || 0) + " issues"}</span>
                                </div>
                                <div class="vy-card-sub">Open: ${m.openIssues ?? 0} · In Progress: ${m.inProgressIssues ?? 0} · Done: ${m.doneIssues ?? 0} · Points: ${m.totalStoryPoints ?? 0}</div>
                            </div>`;
                        }).join("") || '<p class="pu-muted">No member workload data yet.</p>'}
                    `;
                }
            }
        } catch (err) {
            openModal("Workspace & Team", `<p class="pu-muted">${escapeHTML(err.message)}</p>`);
        }
    }

    function bindProfile() {
        const nav = document.querySelector(".nav");
        if (!nav) return;
        const links = nav.querySelectorAll("a");
        const profileLink = links.length ? links[links.length - 1] : null;
        if (!profileLink) return;
        profileLink.addEventListener("click", function (event) {
            event.preventDefault();
            window.location.href = "profile.html";
        });
    }

    window.ProductivityUpgrade = {
        openTaskDetails: openTaskDetails,
        openSearch: openSearch,
        openNotifications: openNotifications,
        openWorkspaceHub: openWorkspaceHub,
        openModal: openModal,
        closeModal: closeModal,
        refresh: refreshUpgrade
    };
})();
