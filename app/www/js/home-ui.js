document.addEventListener("DOMContentLoaded", function () {
    if (!window.Storage || !window.VyuhStore) return;

    function renderGreeting() {
        const profile = Storage.getProfile();
        const hour = new Date().getHours();
        const greeting = hour < 12 ? "Good morning" : hour < 17 ? "Good afternoon" : "Good evening";
        const name = profile.name || "Your name";
        const greetingElement = document.getElementById("homeGreeting");
        const nameElement = document.getElementById("homeName");
        const picture = document.querySelector(".greet .pic");
        if (greetingElement) greetingElement.textContent = greeting;
        if (nameElement) nameElement.textContent = name;
        if (picture) {
            picture.textContent = name.charAt(0).toUpperCase();
            picture.style.display = "grid";
            picture.style.placeItems = "center";
            picture.style.color = "#fff";
            picture.style.fontWeight = "700";
            picture.style.backgroundImage = "";
            if (profile.avatar) {
                const image = document.createElement("img");
                image.src = profile.avatar;
                image.alt = "Profile picture";
                image.style.width = "100%";
                image.style.height = "100%";
                image.style.objectFit = "cover";
                image.style.borderRadius = "50%";
                picture.textContent = "";
                picture.appendChild(image);
            }
        }
    }

    function renderWorkspacePill() {
        const label = document.getElementById("homeWorkspaceName");
        if (!label) return;
        const ws = VyuhStore.getActiveWorkspace();
        label.textContent = ws ? ws.name : "Select workspace";
    }

    const wsBtn = document.getElementById("homeWorkspaceBtn");
    if (wsBtn) {
        wsBtn.addEventListener("click", function () {
            if (window.ProductivityUpgrade) ProductivityUpgrade.openWorkspaceHub("workspaces");
        });
    }

    const teamBtn = document.getElementById("homeTeamBtn");
    if (teamBtn) {
        teamBtn.addEventListener("click", function () {
            if (window.ProductivityUpgrade) ProductivityUpgrade.openWorkspaceHub("members");
        });
    }

    const workloadBtn = document.getElementById("homeWorkloadBtn");
    if (workloadBtn) {
        workloadBtn.addEventListener("click", function () {
            if (window.ProductivityUpgrade) ProductivityUpgrade.openWorkspaceHub("workload");
        });
    }

    const searchBtn = document.getElementById("homeSearchBtn");
    if (searchBtn) {
        searchBtn.addEventListener("click", function () {
            if (window.ProductivityUpgrade) ProductivityUpgrade.openSearch();
        });
    }

    document.querySelectorAll("[data-home-project-tab]").forEach(function (btn) {
        btn.addEventListener("click", function () {
            const projects = Storage.getProjects();
            if (!projects.length) {
                const createBtn = document.getElementById("createProjectButton");
                if (createBtn) createBtn.click();
                return;
            }
            window.location.href = "detail.html?id=" + encodeURIComponent(projects[0].id) + "&tab=" + encodeURIComponent(btn.dataset.homeProjectTab);
        });
    });

    renderGreeting();
    renderWorkspacePill();
    window.setInterval(renderGreeting, 60000);
    window.addEventListener("vyuhReady", function () {
        renderGreeting();
        renderWorkspacePill();
    });
    window.addEventListener("workspaceChanged", renderWorkspacePill);

    const createButton = document.getElementById("createProjectButton");
    if (createButton && window.location.hash === "#new-project") {
        createButton.click();
        history.replaceState(null, "", window.location.pathname);
    }
});
