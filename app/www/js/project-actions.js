document.addEventListener("DOMContentLoaded", function () {
    if (!window.Storage || !window.VyuhApi) return;

    const params = new URLSearchParams(window.location.search);
    const projectIdParam = params.get("id");

    const optionsButton = document.getElementById("projectOptionsButton");
    const optionsMenu = document.getElementById("projectOptionsMenu");
    const editButton = document.getElementById("editProjectButton");
    const deleteButton = document.getElementById("deleteProjectButton");

    const editModal = document.getElementById("editProjectModal");
    const editForm = document.getElementById("editProjectForm");
    const cancelEditButton = document.getElementById("cancelEditProjectButton");
    const addMemberButton = document.getElementById("addProjectMemberButton");
    const addMemberModal = document.getElementById("addMemberModal");
    const addMemberForm = document.getElementById("addMemberForm");
    const cancelAddMemberButton = document.getElementById("cancelAddMemberButton");
    const attachmentInput = document.getElementById("projectAttachmentInput");

    if (!optionsButton || !optionsMenu) return;

    function getWsId() {
        return (window.VyuhStore && VyuhStore.state.activeWorkspaceId) || VyuhApi.getActiveWorkspaceId();
    }

    function getProject() {
        const projects = Storage.getProjects() || [];
        return projectIdParam
            ? projects.find(function (item) { return String(item.id) === String(projectIdParam); })
            : projects[0];
    }

    function closeMemberModal() {
        if (addMemberModal) addMemberModal.style.display = "none";
        if (addMemberForm) addMemberForm.reset();
        const message = document.getElementById("memberFormMessage");
        if (message) message.textContent = "";
    }

    if (addMemberButton && addMemberModal && addMemberForm) {
        addMemberButton.addEventListener("click", function () {
            addMemberModal.style.display = "flex";
            addMemberForm.elements.email.focus();
        });
        if (cancelAddMemberButton) cancelAddMemberButton.addEventListener("click", closeMemberModal);
        addMemberModal.addEventListener("click", function (event) {
            if (event.target === addMemberModal) closeMemberModal();
        });
        addMemberForm.addEventListener("submit", async function (event) {
            event.preventDefault();
            const message = document.getElementById("memberFormMessage");
            const email = addMemberForm.elements.email.value.trim().toLowerCase();
            if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
                message.textContent = "Enter a valid email address.";
                return;
            }
            const wsId = getWsId();
            try {
                await VyuhApi.workspaces.addMember(wsId, email);
                await VyuhStore.refreshMembers();
                closeMemberModal();
            } catch (err) {
                try {
                    await VyuhApi.invitations.invite(wsId, email, "MEMBER");
                    closeMemberModal();
                    alert("Invitation sent to " + email);
                } catch (invErr) {
                    message.textContent = invErr.message || err.message || "Could not add member.";
                }
            }
        });
    }

    if (attachmentInput) {
        attachmentInput.addEventListener("change", async function () {
            const files = Array.from(attachmentInput.files || []);
            if (!files.length) return;
            const project = getProject();
            if (!project) return;

            try {
                for (const file of files) {
                    await VyuhApi.projects.attachments.upload(getWsId(), project.id, file);
                }
                if (typeof window.loadProjectExtras === "function") {
                    window.loadProjectExtras();
                }
            } catch (err) {
                alert(err.message || "Could not upload attachment.");
            } finally {
                attachmentInput.value = "";
            }
        });
    }

    function closeMenu() {
        optionsMenu.style.display = "none";
        optionsButton.setAttribute("aria-expanded", "false");
    }

    function closeEditModal() {
        if (editModal) editModal.style.display = "none";
        if (editForm) editForm.reset();
    }

    optionsButton.setAttribute("aria-expanded", "false");
    optionsButton.addEventListener("click", function (event) {
        event.stopPropagation();
        const isOpen = optionsMenu.style.display === "block";
        optionsMenu.style.display = isOpen ? "none" : "block";
        optionsButton.setAttribute("aria-expanded", String(!isOpen));
    });
    optionsMenu.addEventListener("click", function (event) { event.stopPropagation(); });
    document.addEventListener("click", closeMenu);

    if (editButton && editModal && editForm) {
        editButton.addEventListener("click", function () {
            closeMenu();
            const project = getProject();
            if (!project) { alert("Project not found."); return; }

            editForm.elements.name.value = project.name || "";
            editForm.elements.description.value = project.description || "";
            editForm.elements.priority.value = project.priority || "Medium";
            editForm.elements.startDate.value = project.startDate || "";
            editForm.elements.dueDate.value = project.dueDate || "";
            editModal.style.display = "flex";
        });

        cancelEditButton.addEventListener("click", closeEditModal);
        editModal.addEventListener("click", function (event) {
            if (event.target === editModal) closeEditModal();
        });

        editForm.addEventListener("submit", async function (event) {
            event.preventDefault();
            const project = getProject();
            if (!project) return;

            const name = editForm.elements.name.value.trim();
            const description = editForm.elements.description.value.trim();
            const priority = editForm.elements.priority.value;
            const startDate = editForm.elements.startDate.value || null;
            const dueDate = editForm.elements.dueDate.value || null;

            if (!name) { alert("Please enter a project name."); return; }
            if (startDate && dueDate && dueDate < startDate) {
                alert("Due date cannot be earlier than start date.");
                return;
            }

            try {
                await VyuhApi.projects.update(getWsId(), project.id, {
                    name: name,
                    projectKey: project.projectKey,
                    description: description,
                    priority: VyuhStore.uiPriorityToApi(priority),
                    startDate: startDate,
                    dueDate: dueDate
                });
                await VyuhStore.refreshProjects();
                closeEditModal();
            } catch (err) {
                alert(err.message || "Could not update project.");
            }
        });
    }

    if (deleteButton) {
        deleteButton.addEventListener("click", async function () {
            closeMenu();
            const project = getProject();
            if (!project) return;
            if (!confirm("Delete this project and all its issues permanently?")) return;
            try {
                await VyuhApi.projects.delete(getWsId(), project.id);
                await VyuhStore.refreshAll();
                window.location.href = "home.html";
            } catch (err) {
                alert(err.message || "Could not delete project.");
            }
        });
    }
});
