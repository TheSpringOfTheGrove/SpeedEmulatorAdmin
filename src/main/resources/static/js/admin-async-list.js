(() => {
    const regionSelector = "[data-async-list-region]";
    let region = document.querySelector(regionSelector);
    if (!region) {
        return;
    }

    const pageType = region.dataset.asyncListRegion;
    const toastStack = document.getElementById("toast-stack");

    const pushToast = (message, type = "success") => {
        if (!toastStack || !message) {
            return;
        }
        const toast = document.createElement("div");
        toast.className = `toast ${type}`;
        toast.textContent = message;
        toastStack.appendChild(toast);
        window.setTimeout(() => toast.classList.add("show"), 20);
        window.setTimeout(() => {
            toast.classList.remove("show");
            window.setTimeout(() => toast.remove(), 240);
        }, type === "error" ? 5200 : 3600);
    };

    const isManagedUrl = (value) => {
        try {
            const path = new URL(value, window.location.href).pathname;
            if (pageType === "accounts") {
                return path === "/admin/accounts" || /^\/admin\/accounts\/\d+\//.test(path);
            }
            if (pageType === "banks") {
                return path === "/admin/banks" || /^\/admin\/banks\/\d+\/(edit|toggle|delete)$/.test(path);
            }
            if (pageType === "bank-users") {
                return /^\/admin\/banks\/\d+\/users$/.test(path);
            }
            return pageType === "logs" && path === "/admin/logs";
        } catch {
            return false;
        }
    };

    const setSubmitting = (form, submitter, submitting) => {
        form.dataset.asyncSubmitting = submitting ? "true" : "false";
        form.classList.toggle("form-submitting", submitting);
        if (!submitter) {
            return;
        }
        if (submitting) {
            submitter.dataset.asyncOriginalText = submitter.textContent.trim();
            submitter.textContent = submitter.dataset.loadingText || "处理中...";
            submitter.disabled = true;
            submitter.classList.add("is-loading");
            return;
        }
        submitter.textContent = submitter.dataset.asyncOriginalText || submitter.textContent;
        submitter.disabled = false;
        submitter.classList.remove("is-loading");
    };

    const fetchPage = async (url, options = {}) => {
        region.classList.add("async-list-refreshing");
        const controller = new AbortController();
        const timeoutId = window.setTimeout(() => controller.abort(), 15000);
        try {
            const response = await fetch(url, {
                credentials: "same-origin",
                redirect: "follow",
                headers: {"X-Requested-With": "XMLHttpRequest"},
                signal: controller.signal,
                ...options
            });
            const html = await response.text();
            const documentResult = new DOMParser().parseFromString(html, "text/html");
            if (new URL(response.url || url, window.location.href).pathname === "/login") {
                window.top.location.href = response.url || "/login";
                return null;
            }
            return {response, documentResult};
        } finally {
            window.clearTimeout(timeoutId);
            region.classList.remove("async-list-refreshing");
        }
    };

    const syncModalRequestState = (url) => {
        const params = new URL(url, window.location.href).searchParams;
        if (pageType === "accounts") {
            document.querySelectorAll(".modal-backdrop form").forEach((form) => {
                ["keyword", "enabled", "binding", "page"].forEach((name) => {
                    const input = form.querySelector(`input[name='${name}']`);
                    if (input) {
                        input.value = params.get(name) || ({enabled: "ALL", binding: "ALL", page: "1"}[name] || "");
                    }
                });
            });
            return;
        }

        if (pageType !== "banks") {
            return;
        }

        document.querySelectorAll(".modal-backdrop input[name='page']").forEach((input) => {
            input.value = params.get("page") || "1";
        });
        const createCategory = document.querySelector("#create-bank-modal select[name='category']");
        if (createCategory) {
            const currentCategory = params.get("category") || "个人";
            [...createCategory.options].forEach((option) => {
                option.defaultSelected = option.value === currentCategory;
            });
            createCategory.value = currentCategory;
        }
    };

    const replaceRegion = (documentResult, finalUrl, historyMode) => {
        const nextRegion = documentResult.querySelector(`[data-async-list-region='${pageType}']`);
        if (!nextRegion) {
            throw new Error("列表响应缺少可刷新区域");
        }
        region.replaceWith(nextRegion);
        region = document.querySelector(`[data-async-list-region='${pageType}']`);
        syncModalRequestState(finalUrl);
        if (historyMode === "push") {
            window.history.pushState({}, document.title, finalUrl);
        } else {
            window.history.replaceState({}, document.title, finalUrl);
        }
    };

    const refreshByGet = async (url, historyMode = "push") => {
        try {
            const result = await fetchPage(url);
            if (!result) {
                return;
            }
            if (!result.response.ok) {
                throw new Error("列表请求失败");
            }
            replaceRegion(result.documentResult, result.response.url || url, historyMode);
        } catch {
            pushToast("列表刷新失败，请检查网络后重试。", "error");
        }
    };

    document.addEventListener("submit", async (event) => {
        const form = event.target;
        if (!(form instanceof HTMLFormElement) || !isManagedUrl(form.action)) {
            return;
        }

        event.preventDefault();
        event.stopImmediatePropagation();
        const confirmMessage = form.dataset.confirm;
        if (confirmMessage && !window.confirm(confirmMessage)) {
            return;
        }
        if (!form.reportValidity() || form.dataset.asyncSubmitting === "true") {
            return;
        }

        const submitter = event.submitter || form.querySelector("button[type='submit']");
        const method = (form.method || "get").toLowerCase();
        if (method === "get") {
            const url = new URL(form.action, window.location.href);
            new FormData(form).forEach((value, key) => url.searchParams.set(key, String(value)));
            setSubmitting(form, submitter, true);
            await refreshByGet(url.toString());
            setSubmitting(form, submitter, false);
            return;
        }

        setSubmitting(form, submitter, true);
        pushToast(form.dataset.submitFeedback || "正在处理，列表稍后刷新。", "progress");
        try {
            const result = await fetchPage(form.action, {method: "POST", body: new FormData(form)});
            if (!result) {
                return;
            }
            const errorMessage = result.documentResult.querySelector(".alert.error")?.textContent.trim();
            const successMessage = result.documentResult.querySelector(".alert.success")?.textContent.trim();
            if (!result.response.ok || errorMessage) {
                pushToast(errorMessage || "操作失败，请重试。", "error");
                return;
            }

            const finalUrl = result.response.url || window.location.href;
            replaceRegion(result.documentResult, finalUrl, "replace");
            document.querySelectorAll(".modal-backdrop:not([hidden])").forEach((modal) => {
                modal.hidden = true;
            });
            document.body.classList.remove("modal-open");
            pushToast(successMessage || "操作成功，列表已局部刷新。", "success");
        } catch {
            pushToast("提交没有完成，请检查网络后重试。", "error");
        } finally {
            setSubmitting(form, submitter, false);
        }
    }, true);

    document.addEventListener("click", (event) => {
        const link = event.target.closest(".pagination-button, .tab-button, [data-async-list-reset]");
        if (!link || !region.contains(link) || !isManagedUrl(link.href)) {
            return;
        }
        event.preventDefault();
        event.stopImmediatePropagation();
        if (link.classList.contains("disabled") || link.classList.contains("active")) {
            return;
        }
        void refreshByGet(link.href);
    }, true);

    window.addEventListener("popstate", () => {
        void refreshByGet(window.location.href, "replace");
    });
})();
