(() => {
    if (window.self !== window.top) {
        window.location.replace("/admin/home");
        return;
    }

    const tabsEl = document.getElementById("workspace-tabs");
    const framesEl = document.getElementById("workspace-frames");
    const tabTemplate = document.getElementById("workspace-tab-template");
    const frameTemplate = document.getElementById("workspace-frame-template");
    const currentTitleEl = document.getElementById("workspace-current-title");
    const refreshButton = document.getElementById("workspace-refresh");
    const sidebarToggle = document.getElementById("sidebar-toggle");
    const tabs = new Map();
    let activeId = "";

    const normalizeUrl = (url) => {
        const parsed = new URL(url, window.location.origin);
        return parsed.pathname + parsed.search + parsed.hash;
    };

    const idFromUrl = (url) => normalizeUrl(url).replace(/[^a-zA-Z0-9]+/g, "-").replace(/^-|-$/g, "");

    const setActive = (id) => {
        if (!tabs.has(id)) {
            return;
        }
        activeId = id;
        tabs.forEach((item, itemId) => {
            const active = itemId === id;
            item.tab.classList.toggle("active", active);
            item.tab.setAttribute("aria-selected", active ? "true" : "false");
            item.frame.classList.toggle("active", active);
            if (active && currentTitleEl) {
                currentTitleEl.textContent = item.title;
                document.title = `${item.title} - 后台管理端`;
                item.tab.scrollIntoView({ inline: "nearest", block: "nearest" });
            }
        });
        document.querySelectorAll("[data-tab-id]").forEach((button) => {
            button.classList.toggle("active", button.dataset.tabId === id);
        });
    };

    const open = (title, url, options = {}) => {
        let normalizedUrl = normalizeUrl(url);
        if (normalizedUrl.startsWith("/admin/workspace")) {
            normalizedUrl = "/admin/home";
        }
        const id = options.id || idFromUrl(normalizedUrl);
        if (tabs.has(id)) {
            const item = tabs.get(id);
            item.frame.src = normalizedUrl;
            item.title = title;
            item.tab.querySelector(".workspace-tab-title").textContent = title;
            setActive(id);
            return;
        }

        const tab = tabTemplate.content.firstElementChild.cloneNode(true);
        const frame = frameTemplate.content.firstElementChild.cloneNode(true);
        const closable = options.closable !== false;

        tab.dataset.tabId = id;
        tab.querySelector(".workspace-tab-title").textContent = title;
        tab.querySelector(".workspace-tab-close").hidden = !closable;
        tab.classList.toggle("pinned", !closable);
        frame.dataset.tabId = id;
        frame.title = title;
        frame.src = normalizedUrl;

        tab.addEventListener("click", (event) => {
            if (event.target.classList.contains("workspace-tab-close")) {
                event.stopPropagation();
                close(id);
                return;
            }
            setActive(id);
        });

        tabs.set(id, { tab, frame, closable, title });
        tabsEl.appendChild(tab);
        framesEl.appendChild(frame);
        setActive(id);
    };

    const close = (id) => {
        const item = tabs.get(id);
        if (!item || !item.closable) {
            return;
        }
        const allIds = Array.from(tabs.keys());
        const index = allIds.indexOf(id);
        item.tab.remove();
        item.frame.remove();
        tabs.delete(id);

        if (activeId === id) {
            const nextId = allIds[index + 1] || allIds[index - 1] || "home";
            setActive(nextId);
        }
    };

    window.AdminTabs = { open, close, setActive };

    document.querySelectorAll("[data-tab-url]").forEach((button) => {
        button.addEventListener("click", () => {
            open(button.dataset.tabTitle, button.dataset.tabUrl, {
                id: button.dataset.tabId,
                closable: button.dataset.tabId !== "home"
            });
        });
    });

    open("首页", "/admin/home", { id: "home", closable: false });

    if (refreshButton) {
        refreshButton.addEventListener("click", () => {
            const item = tabs.get(activeId);
            if (item) {
                item.frame.contentWindow.location.reload();
            }
        });
    }

    if (sidebarToggle) {
        sidebarToggle.addEventListener("click", () => {
            document.body.classList.toggle("sidebar-collapsed");
        });
    }

    document.querySelectorAll("[data-tab-scroll]").forEach((button) => {
        button.addEventListener("click", () => {
            const direction = Number(button.dataset.tabScroll || "0");
            tabsEl.scrollBy({ left: direction * 220, behavior: "smooth" });
        });
    });
})();
