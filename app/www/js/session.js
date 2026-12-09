(function () {
    "use strict";
    const page = window.location.pathname.split("/").pop();
    if (page === "auth.html") return;

    const token = localStorage.getItem("vyuh_token");
    if (!token) {
        window.location.replace("auth.html");
    }
})();
