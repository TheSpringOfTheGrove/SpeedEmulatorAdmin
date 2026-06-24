(() => {
    const framed = window.self !== window.top;
    if (!framed) {
        return;
    }

    document.documentElement.classList.add("embedded-page");
    document.body.classList.add("embedded-page");

    const sameAdminUrl = (href) => {
        try {
            const url = new URL(href, window.location.origin);
            return url.origin === window.location.origin && url.pathname.startsWith("/admin/");
        } catch {
            return false;
        }
    };

    document.querySelectorAll("a[href]").forEach((link) => {
        if (!sameAdminUrl(link.href)) {
            return;
        }

        link.removeAttribute("target");
        link.removeAttribute("rel");

        if (link.dataset.workspaceTab === "true") {
            link.addEventListener("click", (event) => {
                const parentTabs = window.parent && window.parent.AdminTabs;
                if (!parentTabs) {
                    return;
                }
                event.preventDefault();
                parentTabs.open(link.dataset.tabTitle || link.textContent.trim() || "页面", link.href);
            });
        }
    });
})();
