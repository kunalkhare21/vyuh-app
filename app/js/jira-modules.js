(function () {
    "use strict";

    document.addEventListener("DOMContentLoaded", function () {
        const tabsBar = document.getElementById("vyProjectTabs");
        const issuesWorkspace = document.getElementById("projectTaskWorkspace");
        const jiraPanel = document.getElementById("vyJiraTabPanel");
        if (!tabsBar || !issuesWorkspace || !jiraPanel || !window.VyuhApi) return;

        const params = new URLSearchParams(window.location.search);
        let activeTab = params.get("tab") || "issues";

        function getWsId() {
            return (window.VyuhStore && VyuhStore.state.activeWorkspaceId) || VyuhApi.getActiveWorkspaceId();
        }

        function getProjectId() {
            const projects = Storage.getProjects() || [];
            return params.get("id") || (projects[0] && projects[0].id);
        }

        function escapeHTML(value) {
            return String(value ?? "").replace(/[&<>"']/g, function (char) {
                return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;" }[char];
            });
        }

        function switchTab(tab) {
            activeTab = tab;
            tabsBar.querySelectorAll("[data-vy-tab]").forEach(function (btn) {
                btn.classList.toggle("active", btn.dataset.vyTab === tab);
            });
            if (tab === "issues") {
                issuesWorkspace.style.display = "block";
                jiraPanel.style.display = "none";
                return;
            }
            issuesWorkspace.style.display = "none";
            jiraPanel.style.display = "block";
            renderActiveTab();
        }

        tabsBar.addEventListener("click", function (event) {
            const btn = event.target.closest("[data-vy-tab]");
            if (!btn) return;
            switchTab(btn.dataset.vyTab);
        });

        async function renderActiveTab() {
            const wsId = getWsId();
            const projectId = getProjectId();
            if (!wsId || !projectId) {
                jiraPanel.innerHTML = '<p class="desc">Select a project first.</p>';
                return;
            }
            jiraPanel.innerHTML = '<p class="desc">Loading...</p>';

            try {
                if (activeTab === "kanban") await renderKanban(wsId, projectId);
                else if (activeTab === "sprints") await renderSprints(wsId, projectId);
                else if (activeTab === "planning") await renderPlanning(wsId, projectId);
                else if (activeTab === "workflow") await renderWorkflow(wsId, projectId);
            } catch (err) {
                jiraPanel.innerHTML = `<div class="vy-card"><div class="vy-card-sub">${escapeHTML(err.message || "Could not load section.")}</div></div>`;
            }
        }

        /* ---------------- KANBAN ---------------- */
        async function renderKanban(wsId, projectId) {
            const [boardRes, workflow, issues, settings] = await Promise.all([
                VyuhApi.kanban.boards.list(wsId, projectId),
                VyuhApi.workflow.get(wsId, projectId),
                VyuhApi.issues.list(wsId, projectId),
                VyuhApi.kanban.settings.get(wsId, projectId).catch(function () { return { swimlaneMode: "NONE" }; })
            ]);

            const boards = boardRes.boards || [];
            const selectedBoard = boards.find(function (b) { return Number(b.id) === Number(boardRes.selectedBoardId); }) || boards[0];
            const statuses = (workflow.statuses || []).filter(function (s) { return s.active !== false; });

            jiraPanel.innerHTML = `
                <div class="vy-card">
                    <div class="vy-card-head">
                        <div>
                            <div class="vy-card-title">${escapeHTML(selectedBoard ? selectedBoard.name : "Kanban Board")}</div>
                            <div class="vy-card-sub">Swimlane: ${escapeHTML(settings.swimlaneMode || "NONE")} · WIP Policy: ${escapeHTML(selectedBoard ? selectedBoard.wipPolicy : "WARNING")}</div>
                        </div>
                        <button type="button" class="vy-btn-sm primary" id="vyNewBoardBtn">+ Board</button>
                    </div>
                    <div style="display:flex;gap:8px;flex-wrap:wrap;">
                        <select class="pu-input" id="vyBoardSelect" style="min-height:36px;padding:6px 10px;font-size:12px;flex:1;">
                            ${boards.map(function (b) {
                                return `<option value="${b.id}" ${selectedBoard && Number(b.id) === Number(selectedBoard.id) ? "selected" : ""}>${escapeHTML(b.name)} (${escapeHTML(b.visibility)})</option>`;
                            }).join("")}
                        </select>
                        <select class="pu-input" id="vySwimlaneSelect" style="min-height:36px;padding:6px 10px;font-size:12px;width:130px;">
                            ${["NONE", "ASSIGNEE", "PRIORITY", "EPIC"].map(function (m) {
                                return `<option value="${m}" ${settings.swimlaneMode === m ? "selected" : ""}>${m}</option>`;
                            }).join("")}
                        </select>
                    </div>
                    ${selectedBoard ? `
                        <div class="vy-btn-row">
                            <button type="button" class="vy-btn-sm soft" id="vyDupBoardBtn">Duplicate</button>
                            ${boards.length > 1 ? `<button type="button" class="vy-btn-sm danger" id="vyDelBoardBtn">Delete Board</button>` : ""}
                        </div>
                    ` : ""}
                </div>

                <div class="vy-kanban-row">
                    ${statuses.map(function (st) {
                        const colIssues = issues.filter(function (i) { return i.status === st.statusKey; });
                        const wipLimit = selectedBoard && selectedBoard.wipLimits ? selectedBoard.wipLimits[st.statusKey] : null;
                        const isOver = wipLimit && colIssues.length > wipLimit;
                        return `
                            <div class="vy-kanban-col">
                                <div class="vy-kanban-col-head">
                                    <span>${escapeHTML(st.name)}</span>
                                    <span class="vy-wip-badge ${isOver ? "over" : ""}">${colIssues.length}${wipLimit ? "/" + wipLimit : ""}</span>
                                </div>
                                ${colIssues.map(function (iss) {
                                    return `
                                        <div class="vy-kanban-card" data-pu-task-open="${iss.id}" data-pu-project-id="${projectId}">
                                            <div style="display:flex;justify-content:space-between;align-items:center;">
                                                <span class="vy-key">${escapeHTML(iss.issueKey)}</span>
                                                <span class="vy-type-badge t-${escapeHTML(String(iss.issueType || "TASK").toLowerCase())}">${escapeHTML(iss.issueType)}</span>
                                            </div>
                                            <h5>${escapeHTML(iss.summary)}</h5>
                                            <div style="display:flex;justify-content:space-between;align-items:center;margin-top:6px;">
                                                <small style="color:#7b7894;font-size:10px;">${escapeHTML(iss.priority)}</small>
                                                <select class="vy-btn-sm" data-kanban-move="${iss.id}" style="padding:3px 6px;font-size:10px;" onclick="event.stopPropagation()">
                                                    ${statuses.map(function (opt) {
                                                        return `<option value="${opt.id}" ${opt.statusKey === iss.status ? "selected" : ""}>${escapeHTML(opt.name)}</option>`;
                                                    }).join("")}
                                                </select>
                                            </div>
                                        </div>
                                    `;
                                }).join("") || '<p class="pu-muted">No issues</p>'}
                            </div>
                        `;
                    }).join("")}
                </div>
            `;

            jiraPanel.querySelector("#vyBoardSelect").addEventListener("change", async function (e) {
                await VyuhApi.kanban.boards.select(wsId, projectId, e.target.value);
                renderKanban(wsId, projectId);
            });
            jiraPanel.querySelector("#vySwimlaneSelect").addEventListener("change", async function (e) {
                await VyuhApi.kanban.settings.updatePreference(wsId, projectId, e.target.value);
                renderKanban(wsId, projectId);
            });
            jiraPanel.querySelector("#vyNewBoardBtn").addEventListener("click", async function () {
                const name = prompt("New Kanban board name:");
                if (!name || !name.trim()) return;
                await VyuhApi.kanban.boards.create(wsId, projectId, {
                    name: name.trim(),
                    visibility: "PRIVATE",
                    wipPolicy: "WARNING"
                });
                renderKanban(wsId, projectId);
            });
            const dupBtn = jiraPanel.querySelector("#vyDupBoardBtn");
            if (dupBtn && selectedBoard) {
                dupBtn.addEventListener("click", async function () {
                    const name = prompt("Duplicate board name:", selectedBoard.name + " Copy");
                    if (!name || !name.trim()) return;
                    await VyuhApi.kanban.boards.duplicate(wsId, projectId, selectedBoard.id, name.trim());
                    renderKanban(wsId, projectId);
                });
            }
            const delBtn = jiraPanel.querySelector("#vyDelBoardBtn");
            if (delBtn && selectedBoard) {
                delBtn.addEventListener("click", async function () {
                    if (!confirm("Delete this board?")) return;
                    try {
                        await VyuhApi.kanban.boards.delete(wsId, projectId, selectedBoard.id);
                        renderKanban(wsId, projectId);
                    } catch (err) { alert(err.message); }
                });
            }
            jiraPanel.querySelectorAll("[data-kanban-move]").forEach(function (sel) {
                sel.addEventListener("change", async function () {
                    if (!selectedBoard) return;
                    try {
                        await VyuhApi.kanban.boards.moveIssue(wsId, projectId, selectedBoard.id, sel.dataset.kanbanMove, Number(sel.value));
                        await VyuhStore.refreshIssues();
                        renderKanban(wsId, projectId);
                    } catch (err) {
                        alert(err.message || "Could not move issue.");
                        renderKanban(wsId, projectId);
                    }
                });
            });
        }

        /* ---------------- SPRINTS & BACKLOG ---------------- */
        async function renderSprints(wsId, projectId) {
            const [sprints, backlog] = await Promise.all([
                VyuhApi.sprints.list(wsId, projectId),
                VyuhApi.sprints.backlog(wsId, projectId)
            ]);

            jiraPanel.innerHTML = `
                <div class="vy-card">
                    <div class="vy-card-head">
                        <div class="vy-card-title">Sprints (${sprints.length})</div>
                        <button type="button" class="vy-btn-sm primary" id="vyCreateSprintBtn">+ Sprint</button>
                    </div>
                    ${sprints.map(function (sp) {
                        return `
                            <div class="vy-card" style="background:#faf9ff;margin-top:8px;">
                                <div class="vy-card-head">
                                    <div>
                                        <div class="vy-card-title">${escapeHTML(sp.name)}</div>
                                        <div class="vy-card-sub">${escapeHTML(sp.goal || "No goal")} · ${escapeHTML(sp.startDate || "?")} → ${escapeHTML(sp.endDate || "?")}</div>
                                    </div>
                                    <span class="vy-key">${escapeHTML(sp.status)}</span>
                                </div>
                                <div class="vy-btn-row">
                                    ${sp.status === "FUTURE" ? `<button type="button" class="vy-btn-sm primary" data-start-sprint="${sp.id}">Start</button>` : ""}
                                    ${sp.status === "ACTIVE" ? `<button type="button" class="vy-btn-sm primary" data-complete-sprint="${sp.id}">Complete</button>` : ""}
                                    <button type="button" class="vy-btn-sm soft" data-sprint-report="${sp.id}">Report</button>
                                    <button type="button" class="vy-btn-sm soft" data-sprint-issues="${sp.id}">Issues</button>
                                    ${sp.status === "FUTURE" ? `<button type="button" class="vy-btn-sm danger" data-del-sprint="${sp.id}">Delete</button>` : ""}
                                </div>
                                <div id="vySprintExtra-${sp.id}" style="margin-top:8px;"></div>
                            </div>
                        `;
                    }).join("") || '<p class="pu-muted">No sprints created yet.</p>'}
                </div>

                <div class="vy-card">
                    <div class="vy-card-head">
                        <div class="vy-card-title">Backlog (${backlog.length})</div>
                    </div>
                    ${backlog.map(function (iss) {
                        return `
                            <div class="vy-card" style="margin-bottom:8px;">
                                <div style="display:flex;justify-content:space-between;align-items:center;">
                                    <span class="vy-key">${escapeHTML(iss.issueKey)}</span>
                                    <span class="vy-type-badge">${escapeHTML(iss.issueType)}</span>
                                </div>
                                <div class="vy-card-title" style="margin-top:4px;cursor:pointer;" data-pu-task-open="${iss.id}" data-pu-project-id="${projectId}">${escapeHTML(iss.summary)}</div>
                                ${sprints.filter(function (s) { return s.status !== "COMPLETED"; }).length ? `
                                    <div class="vy-btn-row">
                                        <select class="vy-btn-sm" data-assign-sprint="${iss.id}">
                                            <option value="">Move to sprint...</option>
                                            ${sprints.filter(function (s) { return s.status !== "COMPLETED"; }).map(function (s) {
                                                return `<option value="${s.id}">${escapeHTML(s.name)}</option>`;
                                            }).join("")}
                                        </select>
                                    </div>
                                ` : ""}
                            </div>
                        `;
                    }).join("") || '<p class="pu-muted">Backlog is empty.</p>'}
                </div>
            `;

            jiraPanel.querySelector("#vyCreateSprintBtn").addEventListener("click", async function () {
                const name = prompt("Sprint name:");
                if (!name || !name.trim()) return;
                const today = new Date().toISOString().slice(0, 10);
                const twoWeeks = new Date(Date.now() + 14 * 86400000).toISOString().slice(0, 10);
                await VyuhApi.sprints.create(wsId, projectId, {
                    name: name.trim(),
                    goal: "",
                    startDate: today,
                    endDate: twoWeeks
                });
                renderSprints(wsId, projectId);
            });

            jiraPanel.querySelectorAll("[data-start-sprint]").forEach(function (btn) {
                btn.addEventListener("click", async function () {
                    try {
                        await VyuhApi.sprints.start(wsId, projectId, btn.dataset.startSprint);
                        renderSprints(wsId, projectId);
                    } catch (err) { alert(err.message); }
                });
            });
            jiraPanel.querySelectorAll("[data-complete-sprint]").forEach(function (btn) {
                btn.addEventListener("click", async function () {
                    try {
                        await VyuhApi.sprints.complete(wsId, projectId, btn.dataset.completeSprint);
                        await VyuhStore.refreshIssues();
                        renderSprints(wsId, projectId);
                    } catch (err) { alert(err.message); }
                });
            });
            jiraPanel.querySelectorAll("[data-del-sprint]").forEach(function (btn) {
                btn.addEventListener("click", async function () {
                    if (!confirm("Delete sprint?")) return;
                    try {
                        await VyuhApi.sprints.delete(wsId, projectId, btn.dataset.delSprint);
                        renderSprints(wsId, projectId);
                    } catch (err) { alert(err.message); }
                });
            });
            jiraPanel.querySelectorAll("[data-sprint-report]").forEach(function (btn) {
                btn.addEventListener("click", async function () {
                    const box = jiraPanel.querySelector("#vySprintExtra-" + btn.dataset.sprintReport);
                    const rep = await VyuhApi.sprints.report(wsId, projectId, btn.dataset.sprintReport);
                    box.innerHTML = `
                        <div class="vy-stat-grid">
                            <div class="vy-stat-box"><small>Committed</small><strong>${rep.committedIssues ?? 0} (${rep.committedPoints ?? 0} pts)</strong></div>
                            <div class="vy-stat-box"><small>Completed</small><strong>${rep.completedIssues ?? 0} (${rep.completedPoints ?? 0} pts)</strong></div>
                        </div>
                    `;
                });
            });
            jiraPanel.querySelectorAll("[data-sprint-issues]").forEach(function (btn) {
                btn.addEventListener("click", async function () {
                    const box = jiraPanel.querySelector("#vySprintExtra-" + btn.dataset.sprintIssues);
                    const list = await VyuhApi.sprints.issues(wsId, projectId, btn.dataset.sprintIssues);
                    box.innerHTML = list.map(function (i) {
                        return `<div class="pu-attachment-row"><span><b>${escapeHTML(i.issueKey)}</b> ${escapeHTML(i.summary)}</span><span class="vy-key">${escapeHTML(i.status)}</span></div>`;
                    }).join("") || '<p class="pu-muted">No issues in this sprint.</p>';
                });
            });
            jiraPanel.querySelectorAll("[data-assign-sprint]").forEach(function (sel) {
                sel.addEventListener("change", async function () {
                    if (!sel.value) return;
                    try {
                        await VyuhApi.sprints.addIssue(wsId, projectId, sel.value, sel.dataset.assignSprint);
                        await VyuhStore.refreshIssues();
                        renderSprints(wsId, projectId);
                    } catch (err) { alert(err.message); }
                });
            });
        }

        /* ---------------- PLANNING & ROADMAP ---------------- */
        async function renderPlanning(wsId, projectId) {
            const [roadmap, versions] = await Promise.all([
                VyuhApi.planning.roadmap(wsId, projectId),
                VyuhApi.planning.versions.list(wsId, projectId)
            ]);

            jiraPanel.innerHTML = `
                <div class="vy-card">
                    <div class="vy-card-head">
                        <div class="vy-card-title">Epic Roadmap (${roadmap.length})</div>
                    </div>
                    ${roadmap.map(function (ep) {
                        const pct = ep.totalChildren ? Math.round((ep.completedChildren || 0) / ep.totalChildren * 100) : 0;
                        return `
                            <div class="vy-card" style="background:#faf9ff;">
                                <div class="vy-card-head">
                                    <span class="vy-card-title">${escapeHTML(ep.epicKey || "")} ${escapeHTML(ep.summary)}</span>
                                    <span class="vy-key">${pct}%</span>
                                </div>
                                <div class="vy-card-sub">${ep.completedChildren || 0} of ${ep.totalChildren || 0} child issues · ${escapeHTML(ep.startDate || "?")} → ${escapeHTML(ep.dueDate || "?")}</div>
                            </div>
                        `;
                    }).join("") || '<p class="pu-muted">Create an EPIC issue to see it on the roadmap.</p>'}
                </div>

                <div class="vy-card">
                    <div class="vy-card-head">
                        <div class="vy-card-title">Release Versions (${versions.length})</div>
                        <button type="button" class="vy-btn-sm primary" id="vyCreateVersionBtn">+ Version</button>
                    </div>
                    ${versions.map(function (v) {
                        return `
                            <div class="pu-attachment-row">
                                <span><b>${escapeHTML(v.name)}</b> (${escapeHTML(v.version)}) · ${escapeHTML(v.status)}</span>
                                <button type="button" class="vy-btn-sm danger" data-del-version="${v.id}">Delete</button>
                            </div>
                        `;
                    }).join("") || '<p class="pu-muted">No release versions yet.</p>'}
                </div>
            `;

            jiraPanel.querySelector("#vyCreateVersionBtn").addEventListener("click", async function () {
                const name = prompt("Release name (e.g. v1.0 Launch):");
                if (!name || !name.trim()) return;
                const version = prompt("Version tag (e.g. 1.0.0):", "1.0.0");
                if (!version || !version.trim()) return;
                await VyuhApi.planning.versions.create(wsId, projectId, {
                    name: name.trim(),
                    version: version.trim(),
                    status: "UNRELEASED"
                });
                renderPlanning(wsId, projectId);
            });

            jiraPanel.querySelectorAll("[data-del-version]").forEach(function (btn) {
                btn.addEventListener("click", async function () {
                    if (!confirm("Delete this release version?")) return;
                    try {
                        await VyuhApi.planning.versions.delete(wsId, projectId, btn.dataset.delVersion);
                        renderPlanning(wsId, projectId);
                    } catch (err) { alert(err.message); }
                });
            });
        }

        /* ---------------- WORKFLOW SETTINGS ---------------- */
        async function renderWorkflow(wsId, projectId) {
            const wf = await VyuhApi.workflow.get(wsId, projectId);
            const statuses = wf.statuses || [];
            const transitions = wf.transitions || [];

            jiraPanel.innerHTML = `
                <div class="vy-card">
                    <div class="vy-card-head">
                        <div class="vy-card-title">Workflow Statuses (${statuses.length})</div>
                        <button type="button" class="vy-btn-sm primary" id="vyAddStatusBtn">+ Status</button>
                    </div>
                    ${statuses.map(function (st) {
                        return `
                            <div class="pu-attachment-row">
                                <span><b>${escapeHTML(st.name)}</b> (${escapeHTML(st.statusKey)}) · ${escapeHTML(st.category)} ${st.initial ? "· Initial" : ""}</span>
                                ${!st.initial ? `<button type="button" class="vy-btn-sm soft" data-set-initial="${st.id}">Set Initial</button>` : ""}
                            </div>
                        `;
                    }).join("")}
                </div>

                <div class="vy-card">
                    <div class="vy-card-head">
                        <div class="vy-card-title">Transitions (${transitions.length})</div>
                    </div>
                    ${transitions.map(function (tr) {
                        const from = statuses.find(function (s) { return Number(s.id) === Number(tr.fromStatusId); });
                        const to = statuses.find(function (s) { return Number(s.id) === Number(tr.toStatusId); });
                        return `<div class="pu-attachment-row">
                            <span>${escapeHTML(from ? from.name : "?")} → <b>${escapeHTML(to ? to.name : "?")}</b></span>
                            <span class="vy-key">${tr.enabled ? "Enabled" : "Disabled"}</span>
                        </div>`;
                    }).join("") || '<p class="pu-muted">No transitions configured.</p>'}
                </div>
            `;

            jiraPanel.querySelector("#vyAddStatusBtn").addEventListener("click", async function () {
                const name = prompt("Status name (e.g. QA Testing):");
                if (!name || !name.trim()) return;
                const key = name.trim().toUpperCase().replace(/[^A-Z0-9]+/g, "_");
                try {
                    await VyuhApi.workflow.createStatus(wsId, projectId, {
                        statusKey: key,
                        name: name.trim(),
                        category: "IN_PROGRESS",
                        position: statuses.length + 1,
                        initial: false
                    });
                    renderWorkflow(wsId, projectId);
                } catch (err) { alert(err.message); }
            });

            jiraPanel.querySelectorAll("[data-set-initial]").forEach(function (btn) {
                btn.addEventListener("click", async function () {
                    try {
                        await VyuhApi.workflow.setInitialStatus(wsId, projectId, btn.dataset.setInitial);
                        renderWorkflow(wsId, projectId);
                    } catch (err) { alert(err.message); }
                });
            });
        }

        if (activeTab !== "issues") {
            switchTab(activeTab);
        }
        window.addEventListener("vyuhReady", function () {
            if (activeTab !== "issues") renderActiveTab();
        });
    });
})();
