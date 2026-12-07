document.addEventListener("DOMContentLoaded", function () {
    const content = document.querySelector(".content");
    const chips = document.getElementById("homeTaskChips");
    const taskHeading = chips && chips.previousElementSibling;

    if (!content || !chips || !taskHeading || !window.Storage) return;

    let activeFilter = "To Do";

    function escapeHTML(value) {
        return String(value ?? "").replace(/[&<>"']/g, function (char) {
            return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;" }[char];
        });
    }

    function isCompleted(task) {
        const status = String(task.rawStatus || task.status || "").trim().toLowerCase();
        return status === "done" || status === "completed" || status === "complete";
    }

    function renderTasks() {
        const allTasks = Storage.getTasks() || [];
        let oldTask = chips.nextElementSibling;
        while (oldTask && oldTask.classList.contains("task")) {
            const next = oldTask.nextElementSibling;
            oldTask.remove();
            oldTask = next;
        }

        const filteredTasks = allTasks.filter(function (task) {
            if (activeFilter === "Complete") return isCompleted(task);
            return String(task.status || "").toLowerCase() === activeFilter.toLowerCase();
        });

        taskHeading.hidden = false;
        chips.hidden = false;
        if (!filteredTasks.length) return;

        let lastElement = chips;
        filteredTasks.forEach(function (task) {
            const item = document.createElement("div");
            item.className = "task";
            item.dataset.taskId = task.id;
            item.dataset.projectId = task.projectId;
            item.style.cursor = "pointer";

            item.innerHTML = `
                <div class="pi">
                    <svg viewBox="0 0 24 24"><rect x="5" y="3" width="14" height="18" rx="2"/><path d="M9 8h2M13 8h2M9 12h2M13 12h2M10 21v-4h4v4"/></svg>
                </div>
                <div class="vy-task-copy">
                    <strong>${escapeHTML(task.title || task.summary || "Untitled issue")}</strong>
                    <div class="vy-task-meta-line">
                        ${task.issueKey ? `<span class="vy-key">${escapeHTML(task.issueKey)}</span>` : ""}
                        <span class="vy-type-badge t-${escapeHTML(String(task.issueType || "TASK").toLowerCase())}">${escapeHTML(task.issueType || "TASK")}</span>
                        <span>${escapeHTML(task.priority || "Medium")}</span>
                        ${task.dueDate ? `<span>· Due ${escapeHTML(task.dueDate)}</span>` : ""}
                    </div>
                </div>
            `;
            lastElement.insertAdjacentElement("afterend", item);
            lastElement = item;
        });
    }

    chips.addEventListener("click", function (event) {
        const chip = event.target.closest(".chip");
        if (!chip) return;
        activeFilter = chip.textContent.trim();
        chips.querySelectorAll(".chip").forEach(function (item) { item.classList.remove("on"); });
        chip.classList.add("on");
        renderTasks();
    });

    renderTasks();
    window.addEventListener("tasksUpdated", renderTasks);
});
