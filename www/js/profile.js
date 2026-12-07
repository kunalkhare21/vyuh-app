document.addEventListener("DOMContentLoaded", function () {
    const form = document.getElementById("profileForm");
    const imageInput = document.getElementById("profileImage");
    const msg = document.getElementById("profileMessage");
    const imageLimit = 700 * 1024;
    let avatar = "";
    let profile = Storage.getProfile();

    function paintProfile() {
        const photo = document.getElementById("profilePhoto");
        const name = profile.name || "Your profile";
        document.getElementById("profileName").textContent = name;
        document.getElementById("profileEmail").textContent = profile.email || "";
        photo.textContent = name.charAt(0).toUpperCase();
        photo.style.backgroundImage = "";
        if (profile.avatar) {
            const image = document.createElement("img");
            image.src = profile.avatar;
            image.alt = "Profile picture";
            photo.textContent = "";
            photo.appendChild(image);
        }
    }

    function fillForm() {
        profile = Storage.getProfile();
        form.elements.name.value = profile.name || "";
        form.elements.email.value = profile.email || "";
        form.elements.role.value = profile.role || "";
        form.elements.about.value = profile.about || "";
        form.elements.reminder.value = String(profile.reminder || "0");
        form.elements.dailySummary.checked = Boolean(profile.dailySummary);
        if (form.elements.apiBase && window.VyuhApi) {
            form.elements.apiBase.value = VyuhApi.getApiBase();
        }
        avatar = profile.avatar || "";
        paintProfile();
    }

    fillForm();
    window.addEventListener("vyuhReady", fillForm);

    imageInput.addEventListener("change", function () {
        const file = imageInput.files && imageInput.files[0];
        if (!file) return;
        if (!file.type.startsWith("image/")) {
            imageInput.value = "";
            alert("Please select an image file.");
            return;
        }
        if (file.size > imageLimit) {
            imageInput.value = "";
            alert("Choose an image smaller than 700 KB.");
            return;
        }
        const reader = new FileReader();
        reader.onload = function () {
            avatar = String(reader.result || "");
            profile = Object.assign({}, profile, { avatar: avatar });
            paintProfile();
        };
        reader.readAsDataURL(file);
    });

    form.addEventListener("submit", async function (event) {
        event.preventDefault();
        msg.textContent = "Saving...";
        try {
            if (form.elements.apiBase && form.elements.apiBase.value.trim()) {
                VyuhApi.setApiBase(form.elements.apiBase.value.trim());
            }
            const updated = await VyuhApi.auth.updateMe({
                fullName: form.elements.name.value.trim(),
                email: form.elements.email.value.trim().toLowerCase(),
                avatar: avatar,
                role: form.elements.role.value.trim(),
                about: form.elements.about.value.trim(),
                reminder: Number(form.elements.reminder.value || 0),
                dailySummary: form.elements.dailySummary.checked
            });
            VyuhApi.setCachedUser(updated);
            if (window.VyuhStore) VyuhStore.state.user = updated;
            fillForm();
            msg.textContent = "Profile saved to server.";
        } catch (err) {
            msg.textContent = err.message || "Could not save profile.";
        }
    });

    const hubBtn = document.getElementById("openWorkspaceHubBtn");
    if (hubBtn) {
        hubBtn.addEventListener("click", function () {
            if (window.ProductivityUpgrade) ProductivityUpgrade.openWorkspaceHub("workspaces");
        });
    }

    document.getElementById("logoutButton").addEventListener("click", function () {
        if (window.VyuhApi) VyuhApi.clearSession();
        window.location.replace("auth.html");
    });
});
