document.addEventListener("DOMContentLoaded", function () {
    if (!window.Storage || !window.VyuhApi) return;

    const params = new URLSearchParams(window.location.search);
    const projectIdParam = params.get("id");
    const content = document.querySelector(".content");
    if (!content) return;

    const avatarClasses = ["a1", "a2", "a3", "a4", "a5"];
    let currentProject = null;
    let projectAttachments = [];
    let projectChecklist = [];

    function escapeHTML(value) {
        return String(value ?? "").replace(/[&<>"']/g, function (char) {
            return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#039;" }[char];
        });
    }

    function formatDate(value) {
        if (!value) return "Not set";
        const date = new Date(value + "T00:00:00");
        if (Number.isNaN(date.getTime())) return "Not set";
        return date.toLocaleDateString("en-US", { month: "short", day: "numeric", year: "numeric" });
    }

    function getWsId() {
        return (window.VyuhStore && VyuhStore.state.activeWorkspaceId) || VyuhApi.getActiveWorkspaceId();
    }

    function resolveProject() {
        const projects = Storage.getProjects() || [];
        return projectIdParam
            ? projects.find(function (item) { return String(item.id) === String(projectIdParam); })
            : projects[0];
    }

    function renderProjectMembers(nextMembers) {
        const memberList = Array.isArray(nextMembers) ? nextMembers : [];
        const memberContainer = content.querySelector(".avatars.lg");
        if (!memberContainer) return;
        memberContainer.innerHTML = memberList.slice(0, 6).map(function (member, index) {
            const label = String(member);
            const initial = label.trim().charAt(0).toUpperCase() || "?";
            return `<span class="${avatarClasses[index % avatarClasses.length]}" title="${escapeHTML(label)}" aria-label="${escapeHTML(label)}">${escapeHTML(initial)}</span>`;
        }).join("");
    }
    window.renderProjectMembers = renderProjectMembers;

    function renderProjectProgress() {
        const ring = content.querySelector(".ring");
        if (!ring || !currentProject) return;
        const linkedTasks = Storage.getTasks().filter(function (task) {
            return String(task.projectId) === String(currentProject.id);
        });
        const completed = linkedTasks.filter(function (task) {
            const s = String(task.rawStatus || task.status || "").trim().toLowerCase();
            return s === "done" || s === "complete" || s === "completed";
        }).length;
        const progress = linkedTasks.length ? Math.round(completed / linkedTasks.length * 100) : 0;
        ring.innerHTML = `<span>${progress}%</span>`;
        ring.style.background = `conic-gradient(var(--primary) ${progress}%, #e6e5f5 ${progress}%)`;
    }

    function renderProjectAttachments(list) {
        projectAttachments = Array.isArray(list) ? list : [];
        const attachmentContainer = content.querySelector(".attach");
        if (!attachmentContainer) return;
        if (!projectAttachments.length) {
            attachmentContainer.innerHTML = '<p class="desc">No attachments available.</p>';
            return;
        }
        attachmentContainer.innerHTML = projectAttachments.map(function (att, index) {
            const isImage = String(att.contentType || "").startsWith("image/");
            const sizeKb = Math.max(1, Math.ceil((att.fileSize || 0) / 1024)) + " KB";
            return `
                <button type="button" class="att attachment-preview-button" data-attachment-index="${index}" aria-label="Preview ${escapeHTML(att.fileName)}">
                    <div class="th ${isImage ? "img" : ""}">
                        ${isImage
                            ? `<svg viewBox="0 0 24 24"><rect x="4" y="4" width="16" height="16" rx="3"/><circle cx="9" cy="9" r="1.5"/><path d="M4 17l5-5 4 4 3-3 4 4"/></svg>`
                            : `<svg viewBox="0 0 24 24"><path d="M6 3h8l4 4v14H6z"/><path d="M9 12h6M9 16h4"/></svg>`}
                    </div>
                    <div>
                        <b>${escapeHTML(att.fileName)}</b>
                        <small>${escapeHTML(sizeKb)} · <em>Preview</em></small>
                    </div>
                </button>
            `;
        }).join("");
    }
    window.renderProjectAttachments = renderProjectAttachments;

    function renderChecklist() {
        const accordion = content.querySelector(".acc");
        if (!accordion) return;
        const subtaskList = accordion.querySelector("ul");
        const subtaskHeading = accordion.querySelector(".h");
        const headingSpan = subtaskHeading && subtaskHeading.querySelector("span");
        if (headingSpan) headingSpan.textContent = "Project checklist (" + projectChecklist.length + ")";

        subtaskList.innerHTML = `
            ${projectChecklist.map(function (item) {
                return `<li>
                    <label style="justify-content:space-between;width:100%;">
                        <span style="display:flex;align-items:center;gap:10px;">
                            <input type="checkbox" data-project-checklist-id="${item.id}" ${item.completed ? "checked" : ""}>
                            <span>${escapeHTML(item.title)}</span>
                        </span>
                        <button type="button" data-delete-checklist-id="${item.id}" style="border:0;background:none;color:#a09bb2;cursor:pointer;font-size:14px;">&#215;</button>
                    </label>
                </li>`;
            }).join("") || '<li class="empty-subtask">No checklist items yet.</li>'}
            <li style="margin-top:6px;">
                <div class="pu-inline-form" style="margin-top:0;">
                    <input class="pu-input" id="vyNewProjectChecklistInput" placeholder="Add project checklist item..." style="min-height:36px;padding:7px 10px;font-size:12px;">
                    <button type="button" class="vy-btn-sm primary" id="vyAddProjectChecklistBtn">Add</button>
                </div>
            </li>
        `;
    }

    async function loadProjectExtras() {
        const wsId = getWsId();
        if (!wsId || !currentProject) return;
        const [atts, checklist] = await Promise.all([
            VyuhApi.projects.attachments.list(wsId, currentProject.id).catch(function () { return []; }),
            VyuhApi.projects.checklist.list(wsId, currentProject.id).catch(function () { return []; })
        ]);
        renderProjectAttachments(atts);
        projectChecklist = Array.isArray(checklist) ? checklist : [];
        renderChecklist();
    }
    window.loadProjectExtras = loadProjectExtras;

    function renderProjectHeader() {
        currentProject = resolveProject();
        if (!currentProject) return;

        const title = document.querySelector(".d-title");
        if (title) {
            title.textContent = (currentProject.projectKey ? "[" + currentProject.projectKey + "] " : "") + (currentProject.name || "Untitled Project");
        }
        const priorityTag = content.querySelector(".tag.high");
        if (priorityTag) priorityTag.textContent = (currentProject.priority || "Medium") + " priority";

        const dateValues = content.querySelectorAll(".dates .d b");
        if (dateValues[0]) dateValues[0].textContent = formatDate(currentProject.startDate);
        if (dateValues[1]) dateValues[1].textContent = formatDate(currentProject.dueDate);

        const description = content.querySelector(".desc");
        if (description) description.textContent = currentProject.description || "No description available.";

        renderProjectMembers(currentProject.members);
        renderProjectProgress();
    }

    renderProjectHeader();
    loadProjectExtras();

    window.addEventListener("projectsUpdated", renderProjectHeader);
    window.addEventListener("tasksUpdated", renderProjectProgress);
    window.addEventListener("vyuhReady", function () {
        renderProjectHeader();
        loadProjectExtras();
    });

    // Attachment preview modal
    const previewModal = document.getElementById("attachmentPreviewModal");
    const previewContent = document.getElementById("attachmentPreviewContent");
    const previewTitle = document.getElementById("attachmentPreviewTitle");
    function closeAttachmentPreview() {
        if (previewModal) previewModal.style.display = "none";
        if (previewContent) previewContent.innerHTML = "";
    }
    if (previewModal && previewContent && previewTitle) {
        const closeButton = document.getElementById("closeAttachmentPreview");
        if (closeButton) closeButton.addEventListener("click", closeAttachmentPreview);
        previewModal.addEventListener("click", function (event) {
            if (event.target === previewModal) closeAttachmentPreview();
        });

        const attachmentContainer = content.querySelector(".attach");
        if (attachmentContainer) {
            attachmentContainer.addEventListener("click", async function (event) {
                const button = event.target.closest("[data-attachment-index]");
                if (!button || !currentProject) return;
                const att = projectAttachments[Number(button.dataset.attachmentIndex)];
                if (!att) return;

                const wsId = getWsId();
                previewTitle.textContent = att.fileName || "Attachment preview";
                previewContent.innerHTML = '<p class="desc">Loading attachment...</p>';
                previewModal.style.display = "flex";

                try {
                    const blob = await VyuhApi.projects.attachments.downloadBlob(wsId, currentProject.id, att.id);
                    const url = URL.createObjectURL(blob);
                    const mimeType = String(att.contentType || "application/octet-stream");
                    if (mimeType.startsWith("image/")) {
                        previewContent.innerHTML = `<img class="attachment-preview-image" src="${url}" alt="${escapeHTML(att.fileName)}">`;
                    } else if (mimeType === "application/pdf") {
                        previewContent.innerHTML = `<iframe class="attachment-preview-pdf" src="${url}" title="${escapeHTML(att.fileName)}"></iframe><a class="attachment-download" href="${url}" download="${escapeHTML(att.fileName)}">Download PDF</a>`;
                    } else {
                        previewContent.innerHTML = `<p class="desc">Preview is not available for this file type.</p><a class="attachment-download" href="${url}" download="${escapeHTML(att.fileName)}">Download ${escapeHTML(att.fileName)}</a>`;
                    }
                } catch (err) {
                    previewContent.innerHTML = `<p class="desc">${escapeHTML(err.message || "Could not load attachment.")}</p>`;
                }
            });
        }
    }

    // Accordion & checklist events
    const accordion = content.querySelector(".acc");
    if (accordion) {
        const subtaskList = accordion.querySelector("ul");
        const subtaskHeading = accordion.querySelector(".h");
        const toggleSubtasks = function () {
            const isExpanded = subtaskHeading.getAttribute("aria-expanded") === "true";
            subtaskHeading.setAttribute("aria-expanded", String(!isExpanded));
            accordion.classList.toggle("collapsed", isExpanded);
        };
        subtaskHeading.addEventListener("click", toggleSubtasks);

        subtaskList.addEventListener("change", async function (event) {
            const cb = event.target.closest("[data-project-checklist-id]");
            if (!cb || !currentProject) return;
            await VyuhApi.projects.checklist.update(getWsId(), currentProject.id, cb.dataset.projectChecklistId, { completed: cb.checked });
            loadProjectExtras();
        });

        subtaskList.addEventListener("click", async function (event) {
            const addBtn = event.target.closest("#vyAddProjectChecklistBtn");
            if (addBtn && currentProject) {
                const input = document.getElementById("vyNewProjectChecklistInput");
                const title = input && input.value.trim();
                if (!title) return;
                await VyuhApi.projects.checklist.create(getWsId(), currentProject.id, title, false);
                loadProjectExtras();
                return;
            }
            const delBtn = event.target.closest("[data-delete-checklist-id]");
            if (delBtn && currentProject) {
                await VyuhApi.projects.checklist.delete(getWsId(), currentProject.id, delBtn.dataset.deleteChecklistId);
                loadProjectExtras();
            }
        });
    }
});
