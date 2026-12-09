document.addEventListener("DOMContentLoaded", function () {
    const createButton = document.getElementById("createProjectButton");
    const modal = document.getElementById("projectModal");
    const cancelButton = document.getElementById("cancelProjectButton");
    const form = document.getElementById("createProjectForm");

    if (!createButton || !modal || !cancelButton || !form || !window.VyuhApi) return;

    const nameInput = form.elements.name;
    const keyInput = form.elements.projectKey;
    let keyEditedManually = false;

    if (keyInput && nameInput) {
        keyInput.addEventListener("input", function () {
            keyEditedManually = keyInput.value.trim().length > 0;
        });
        nameInput.addEventListener("input", function () {
            if (!keyEditedManually && window.VyuhStore) {
                keyInput.value = VyuhStore.suggestProjectKey(nameInput.value);
            }
        });
    }

    function openModal() {
        keyEditedManually = false;
        modal.style.display = "flex";
        if (nameInput) nameInput.focus();
    }

    function closeModal() {
        modal.style.display = "none";
        form.reset();
        keyEditedManually = false;
    }

    createButton.addEventListener("click", function (event) {
        event.preventDefault();
        openModal();
    });

    if (window.location.hash === "#new-project") {
        openModal();
        history.replaceState(null, "", window.location.pathname);
    }

    cancelButton.addEventListener("click", closeModal);
    modal.addEventListener("click", function (event) {
        if (event.target === modal) closeModal();
    });

    form.addEventListener("submit", async function (event) {
        event.preventDefault();
        const wsId = (window.VyuhStore && VyuhStore.state.activeWorkspaceId) || VyuhApi.getActiveWorkspaceId();
        if (!wsId) {
            alert("No active workspace selected.");
            return;
        }

        const formData = new FormData(form);
        const name = String(formData.get("name") || "").trim();
        const projectKey = String(formData.get("projectKey") || "").trim().toUpperCase();
        const description = String(formData.get("description") || "").trim();
        const priority = String(formData.get("priority") || "Medium");
        const startDate = String(formData.get("startDate") || "") || null;
        const dueDate = String(formData.get("dueDate") || "") || null;
        const membersInput = String(formData.get("members") || "");
        const memberEmails = membersInput.split(/[,\n;]/).map(function (m) { return m.trim().toLowerCase(); }).filter(Boolean);

        if (!name) { alert("Please enter a project name."); return; }
        if (!/^[A-Z][A-Z0-9]{1,19}$/.test(projectKey)) {
            alert("Project key must be 2-20 characters, start with a letter, and contain only letters and numbers.");
            return;
        }
        if (startDate && dueDate && dueDate < startDate) {
            alert("Due date cannot be earlier than start date.");
            return;
        }

        const submitBtn = form.querySelector('button[type="submit"]');
        if (submitBtn) submitBtn.disabled = true;

        try {
            const created = await VyuhApi.projects.create(wsId, {
                name: name,
                projectKey: projectKey,
                description: description,
                priority: VyuhStore.uiPriorityToApi(priority),
                startDate: startDate,
                dueDate: dueDate
            });

            for (const email of memberEmails) {
                try {
                    await VyuhApi.workspaces.addMember(wsId, email);
                } catch (addError) {
                    await VyuhApi.invitations.invite(wsId, email, "MEMBER").catch(function () { return null; });
                }
            }

            await VyuhStore.refreshProjects();
            closeModal();

            const projectContainer = document.querySelector(".proj-row");
            const newCard = projectContainer && projectContainer.querySelector('[data-project-id="' + created.id + '"]');
            if (projectContainer && newCard) {
                projectContainer.scrollTo({ left: newCard.offsetLeft - projectContainer.offsetLeft, behavior: "smooth" });
            }
        } catch (err) {
            alert(err.message || "Could not create project.");
        } finally {
            if (submitBtn) submitBtn.disabled = false;
        }
    });
});
