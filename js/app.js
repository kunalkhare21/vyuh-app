(function () {
    "use strict";

    if (window.VyuhStore && window.VyuhApi && VyuhApi.getToken()) {
        VyuhStore.init();
    }
})();
