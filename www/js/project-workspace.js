(function () {
    "use strict";

    document.addEventListener("DOMContentLoaded", function () {
        const addButton = document.getElementById("addProjectTaskButton");
        const exportCsvBtn = document.getElementById("exportProjectIssuesCsv");
        const taskList = document.getElementById("projectTaskList");
        const summary = document.getElementById("projectTaskSummary");
        const emptyMessage = document.getElementById("projectTaskEmpty");

        if (!addButton || !taskList || !window.Storage || !window.VyuhApi) return;

        const navAddButton = document.getElementById("navAddAction");
        if (navAddButton) {
            navAddButton.addEventListener("click", function (event) {
                event.preventDefault();
                addButton.click();
            });
        }

        const params = new URLSearchParams(window.location.search);
        let activeFilter = "All";
        let editingTaskId = null;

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

        function getProjectTasks() {
            const projectId = getProjectId();
            if (!projectId) return [];
            return Storage.getTasks().filter(function (task) {
                return String(task.projectId) === String(projectId);
            });
        }

        function isCompleted(task) {
            const s = String(task.rawStatus || task.status || "").trim().toLowerCase();
            return s === "done" || s === "completed" || s === "complete";
        }

        function getStatusClass(task) {
            if (isCompleted(task)) return "completed";
            const s = String(task.rawStatus || task.status || "").trim().toLowerCase();
            if (s === "in_progress" || s === "in progress") return "in-progress";
            return "";
        }

        function renderTasks() {
            const projectId = getProjectId();
            if (!projectId) {
                summary.textContent = "No project selected.";
                return;
            }
            const allTasks = getProjectTasks();
            const filteredTasks = activeFilter === "All"
                ? allTasks
                : allTasks.filter(function (task) {
                    if (activeFilter === "Completed") return isCompleted(task);
                    return String(task.status || "").toLowerCase() === activeFilter.toLowerCase();
                });

            const completed = allTasks.filter(isCompleted).length;
            summary.textContent = allTasks.length + " issues · " + completed + " completed";

            taskList.innerHTML = filteredTasks.map(function (task) {
                const title = task.summary || task.title || "Untitled issue";
                const assignee = task.assignee || "Unassigned";
                const status = task.status || "To Do";
                const priority = task.priority || "Medium";
                const dueDate = task.dueDate
                    ? new Date(task.dueDate + "T00:00:00").toLocaleDateString(undefined, { month: "short", day: "numeric", year: "numeric" })
                    : "Not set";

                return `
                    <article class="project-task-card" data-task-id="${escapeHTML(task.id)}" data-project-id="${escapeHTML(projectId)}">
                        <div class="project-task-card-top">
                            <h4 class="project-task-card-title">
                                ${task.issueKey ? `<span class="vy-key">${escapeHTML(task.issueKey)}</span> ` : ""}
                                ${escapeHTML(title)}
                            </h4>
                        </div>
                        <div class="project-task-card-meta">
                            <span class="vy-type-badge t-${escapeHTML(String(task.issueType || "TASK").toLowerCase())}">${escapeHTML(task.issueType || "TASK")}</span>
                            <span class="project-task-badge ${getStatusClass(task)}">${escapeHTML(status)}</span>
                            <span class="project-task-badge ${priority.toLowerCase() === "high" || priority.toLowerCase() === "critical" ? "high" : ""}">${escapeHTML(priority)}</span>
                            ${task.storyPoints != null ? `<span class="project-task-badge">${escapeHTML(task.storyPoints)} pts</span>` : ""}
                        </div>
                        <div class="project-task-card-meta">
                            <span class="project-task-badge">Assigned: ${escapeHTML(assignee)}</span>
                            <span class="project-task-badge">Due: ${escapeHTML(dueDate)}</span>
                        </div>
                        <div class="project-task-card-actions">
                            <button type="button" data-pu-task-open="${escapeHTML(task.id)}" data-pu-project-id="${escapeHTML(projectId)}">Details</button>
                            <button type="button" data-task-action="edit" data-task-id="${escapeHTML(task.id)}">Edit</button>
                            <button type="button" data-task-action="delete" data-task-id="${escapeHTML(task.id)}">Delete</button>
                        </div>
                    </article>
                `;
            }).join("");

            emptyMessage.style.display = filteredTasks.length ? "none" : "block";
        }

        function createModal() {
            if (document.getElementById("projectTaskModal")) return;
            document.body.insertAdjacentHTML("beforeend", `
                <div class="project-task-modal" id="projectTaskModal">
                    <div class="project-task-modal-content">
                        <h3 id="projectTaskModalTitle">Add Issue</h3>
                        <form id="projectTaskForm">
                            <label for="projectTaskTitle">Summary</label>
                            <input id="projectTaskTitle" name="title" type="text" maxlength="255" required>

                            <label for="projectTaskDescription">Description</label>
                            <textarea id="projectTaskDescription" name="description" rows="3"></textarea>

                            <label for="projectTaskType">Issue Type</label>
                            <select id="projectTaskType" name="issueType">
                                <option value="TASK">TASK</option>
                                <option value="BUG">BUG</option>
                                <option value="STORY">STORY</option>
                                <option value="EPIC">EPIC</option>
                                <option value="SUB_TASK">SUB_TASK</option>
                            </select>

                            <label for="projectTaskAssignee">Assignee</label>
                            <select id="projectTaskAssignee" name="assigneeId"></select>

                            <label for="projectTaskPriority">Priority</label>
                            <select id="projectTaskPriority" name="priority">
                                <option value="LOW">Low</option>
                                <option value="MEDIUM">Medium</option>
                                <option value="HIGH">High</option>
                                <option value="CRITICAL">Critical</option>
                            </select>

                            <label for="projectTaskPoints">Story Points</label>
                            <input id="projectTaskPoints" name="storyPoints" type="number" step="0.5" min="0" placeholder="Optional">

                            <label for="projectTaskDueDate">Due Date</label>
                            <input id="projectTaskDueDate" name="dueDate" type="date">

                            <div class="project-task-modal-actions">
                                <button type="button" id="cancelProjectTask">Cancel</button>
                                <button type="submit">Save Issue</button>
                            </div>
                        </form>
                    </div>
                </div>
            `);
        }

        function openModal(task) {
            createModal();
            const modal = document.getElementById("projectTaskModal");
            const form = document.getElementById("projectTaskForm");
            const members = (window.VyuhStore && VyuhStore.state.members) || [];

            editingTaskId = task ? task.id : null;
            form.reset();
            document.getElementById("projectTaskModalTitle").textContent = task ? "Edit Issue" : "Add Issue";

            form.elements.assigneeId.innerHTML = `<option value="">Unassigned</option>` + members.map(function (m) {
                return `<option value="${m.userId}">${escapeHTML(m.fullName)} (${escapeHTML(m.email)})</option>`;
            }).join("");

            if (task) {
                form.elements.title.value = task.summary || task.title || "";
                form.elements.description.value = task.description || "";
                form.elements.issueType.value = task.issueType || "TASK";
                form.elements.assigneeId.value = task.assigneeId ? String(task.assigneeId) : "";
                form.elements.priority.value = task.rawPriority || "MEDIUM";
                form.elements.storyPoints.value = task.storyPoints != null ? String(task.storyPoints) : "";
                form.elements.dueDate.value = task.dueDate || "";
            } else {
                form.elements.issueType.value = "TASK";
                form.elements.priority.value = "MEDIUM";
            }
            modal.style.display = "flex";
        }

        function closeModal() {
            const modal = document.getElementById("projectTaskModal");
            if (modal) modal.style.display = "none";
        }

        addButton.addEventListener("click", function () { openModal(null); });

        if (exportCsvBtn) {
            exportCsvBtn.addEventListener("click", async function () {
                const wsId = getWsId();
                const projectId = getProjectId();
                if (!wsId || !projectId) return;
                try {
                    const blob = await VyuhApi.issues.exportCsvBlob(wsId, projectId, {});
                    const url = URL.createObjectURL(blob);
                    const a = document.createElement("a");
                    a.href = url;
                    a.download = "issues.csv";
                    document.body.appendChild(a);
                    a.click();
                    a.remove();
                    setTimeout(function () { URL.revokeObjectURL(url); }, 1000);
                } catch (err) {
                    alert(err.message || "Could not export CSV.");
                }
            });
        }

        document.addEventListener("click", function (event) {
            if (event.target.id === "cancelProjectTask" || event.target.id === "projectTaskModal") {
                closeModal();
            }
        });

        document.querySelectorAll(".project-task-filter").forEach(function (button) {
            button.addEventListener("click", function () {
                activeFilter = button.dataset.taskFilter;
                document.querySelectorAll(".project-task-filter").forEach(function (item) {
                    item.classList.toggle("active", item === button);
                });
                renderTasks();
            });
        });

        taskList.addEventListener("click", async function (event) {
            const button = event.target.closest("button[data-task-action]");
            if (!button) return;
            const taskId = button.dataset.taskId;
            const task = getProjectTasks().find(function (item) { return String(item.id) === String(taskId); });
            if (!task) return;

            if (button.dataset.taskAction === "edit") {
                openModal(task);
            } else if (button.dataset.taskAction === "delete") {
                if (!confirm("Delete this issue?")) return;
                try {
                    await VyuhApi.issues.delete(getWsId(), getProjectId(), taskId);
                    await VyuhStore.refreshIssues();
                } catch (err) {
                    alert(err.message || "Could not delete issue.");
                }
            }
        });

        document.addEventListener("submit", async function (event) {
            if (event.target.id !== "projectTaskForm") return;
            event.preventDefault();
            const form = event.target;
            const wsId = getWsId();
            const projectId = getProjectId();
            if (!wsId || !projectId) return;

            const payload = {
                summary: form.elements.title.value.trim(),
                description: form.elements.description.value.trim(),
                issueType: form.elements.issueType.value,
                priority: form.elements.priority.value,
                assigneeId: form.elements.assigneeId.value ? Number(form.elements.assigneeId.value) : null,
                storyPoints: form.elements.storyPoints.value !== "" ? Number(form.elements.storyPoints.value) : null,
                dueDate: form.elements.dueDate.value || null
            };
            if (!payload.summary) return;

            try {
                if (editingTaskId) {
                    await VyuhApi.issues.update(wsId, projectId, editingTaskId, payload);
                } else {
                    await VyuhApi.issues.create(wsId, projectId, payload);
                }
                await VyuhStore.refreshIssues();
                closeModal();
            } catch (err) {
                alert(err.message || "Unable to save issue.");
            }
        });

        window.addEventListener("tasksUpdated", renderTasks);
        window.addEventListener("vyuhReady", renderTasks);
        renderTasks();
    });
})();
