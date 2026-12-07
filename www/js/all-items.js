document.addEventListener("DOMContentLoaded", function () {
    if (!window.Storage) return;

    const params = new URLSearchParams(window.location.search);
    const view = params.get("view") === "tasks" ? "tasks" : "projects";
    const projectList = document.getElementById("allProjectsList");
    const taskList = document.getElementById("allTasksList");
    const filters = document.getElementById("taskListFilters");
    let activeTaskFilter = "All";

    function escapeHTML(value) {
        return String(value == null ? "" : value).replace(/[&<>"']/g, function (char) {
            return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;" }[char];
        });
    }

    function formatDate(value) {
        if (!value) return "";
        const date = new Date(value + "T00:00:00");
        return Number.isNaN(date.getTime())
            ? ""
            : date.toLocaleDateString(undefined, { month: "short", day: "numeric", year: "numeric" });
    }

    function isCompleted(task) {
        const s = String(task.rawStatus || task.status || "").toLowerCase();
        return s === "done" || s === "complete" || s === "completed";
    }

    function renderProjects() {
        const projects = Storage.getProjects();
        if (!projects.length) {
            projectList.innerHTML = '<div class="all-items-empty">No projects yet. Use the + button to create your first project.</div>';
            return;
        }

        projectList.innerHTML = projects.map(function (project) {
            const members = Array.isArray(project.members) ? project.members : [];
            const linkedTasks = Storage.getTasks().filter(function (task) {
                return String(task.projectId) === String(project.id);
            });
            const completed = linkedTasks.filter(isCompleted).length;
            const progress = linkedTasks.length ? Math.round(completed / linkedTasks.length * 100) : 0;
            const allCompleted = linkedTasks.length > 0 && completed === linkedTasks.length;
            const hasInProgress = linkedTasks.some(function (t) {
                const s = String(t.rawStatus || t.status || "").toLowerCase();
                return s === "in_progress" || s === "in progress";
            });
            const status = allCompleted ? "Completed" : hasInProgress ? "In Progress" : linkedTasks.length ? "Not Started" : "Active";
            const priority = escapeHTML(project.priority || "Medium");
            const dueDate = formatDate(project.dueDate);
            return `
                <a class="proj all-project-card" data-project-id="${escapeHTML(project.id)}" href="detail.html?id=${encodeURIComponent(project.id)}">
                    <div class="tags">
                        <span class="tag high">${priority} priority</span>
                        ${project.projectKey ? `<span class="vy-key">${escapeHTML(project.projectKey)}</span>` : ""}
                        ${dueDate ? `<span class="tag date">${escapeHTML(dueDate)}</span>` : ""}
                    </div>
                    <div class="ttl">
                        <div class="pi"><svg viewBox="0 0 24 24"><rect x="5" y="3" width="14" height="18" rx="2"/><path d="M9 8h2M13 8h2M9 12h2M13 12h2M10 21v-4h4v4"/></svg></div>
                        ${escapeHTML(project.name || "Untitled project")}
                    </div>
                    <div class="meta"><span>${escapeHTML(status)}</span><b>${completed} of ${linkedTasks.length} tasks</b></div>
                    <div class="bar"><i style="width:${progress}%"></i></div>
                    <div class="foot">
                        <div class="avatars">${members.slice(0, 5).map(function (member, index) {
                            const label = String(member);
                            const initial = label.trim().charAt(0).toUpperCase() || "?";
                            return `<span class="a${index % 5 + 1}" title="${escapeHTML(label)}">${escapeHTML(initial)}</span>`;
                        }).join("")}</div>
                    </div>
                </a>`;
        }).join("");
    }

    function renderTasks(filter) {
        if (filter) activeTaskFilter = filter;
        const tasks = Storage.getTasks().filter(function (task) {
            if (activeTaskFilter === "All") return true;
            if (activeTaskFilter === "Complete") return isCompleted(task);
            return String(task.status || "").toLowerCase() === activeTaskFilter.toLowerCase();
        });

        if (!tasks.length) {
            taskList.innerHTML = '<div class="all-items-empty">No issues found for this status.</div>';
            return;
        }

        taskList.innerHTML = tasks.map(function (task) {
            return `
                <button type="button" class="task all-task-card" data-pu-task-open="${escapeHTML(task.id)}" data-pu-project-id="${escapeHTML(task.projectId)}">
                    <span class="pi"><svg viewBox="0 0 24 24"><rect x="5" y="3" width="14" height="18" rx="2"/><path d="M9 8h2M13 8h2M9 12h2M13 12h2M10 21v-4h4v4"/></svg></span>
                    <span class="all-task-copy">
                        <strong>${task.issueKey ? `<span class="vy-key">${escapeHTML(task.issueKey)}</span> ` : ""}${escapeHTML(task.title || task.summary || "Untitled issue")}</strong>
                        <small>${escapeHTML(task.issueType || "TASK")} · ${escapeHTML(task.status || "To Do")} · ${escapeHTML(task.priority || "Medium")}${task.dueDate ? " · Due " + escapeHTML(formatDate(task.dueDate)) : ""}</small>
                    </span>
                </button>`;
        }).join("");
    }

    if (view === "tasks") {
        document.title = "All issues - Vyuh";
        document.getElementById("listTitle").textContent = "All issues";
        document.getElementById("listHeading").textContent = "Your issues";
        document.getElementById("listDescription").textContent = "All workspace issues in one place.";
        projectList.hidden = true;
        taskList.hidden = false;
        filters.hidden = false;
        renderTasks("All");
        window.addEventListener("tasksUpdated", function () { renderTasks(activeTaskFilter); });
        filters.addEventListener("click", function (event) {
            const button = event.target.closest("[data-task-filter]");
            if (!button) return;
            filters.querySelectorAll(".chip").forEach(function (chip) { chip.classList.toggle("on", chip === button); });
            renderTasks(button.dataset.taskFilter);
        });
    } else {
        document.title = "All projects - Vyuh";
        renderProjects();
        window.addEventListener("projectsUpdated", renderProjects);
        window.addEventListener("tasksUpdated", renderProjects);
    }
});
