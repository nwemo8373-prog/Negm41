(function () {
  // Default placeholder replaced automatically when hosted on GitHub Pages (<owner>.github.io/<repo>)
  const DEFAULT_OWNER = "OWNER";
  const DEFAULT_REPO = "REPOSITORY";

  function detectGitHubRepo() {
    const host = window.location.hostname || "";
    const pathParts = window.location.pathname.split("/").filter(Boolean);
    if (host.endsWith(".github.io")) {
      const owner = host.replace(".github.io", "");
      const repo = pathParts.length > 0 ? pathParts[0] : DEFAULT_REPO;
      if (owner && repo && repo !== "download.html" && repo !== "index.html") {
        return { owner, repo };
      }
    }
    return { owner: DEFAULT_OWNER, repo: DEFAULT_REPO };
  }

  function formatBytes(bytes) {
    if (!bytes || bytes <= 0) return "—";
    const mb = bytes / (1024 * 1024);
    return mb.toFixed(2) + " MB";
  }

  async function loadReleaseState() {
    const statusBox = document.getElementById("release-status-box");
    if (!statusBox) return;

    const { owner, repo } = detectGitHubRepo();
    const latestPageUrl = `https://github.com/${owner}/${repo}/releases/latest`;
    const latestAnchor = document.getElementById("latest-release-page-link");
    if (latestAnchor) latestAnchor.href = latestPageUrl;

    const repoLabel = document.getElementById("repo-slug-label");
    if (repoLabel) repoLabel.textContent = `${owner}/${repo}`;

    const pill = document.getElementById("release-status-pill");
    const versionEl = document.getElementById("release-version");
    const dateEl = document.getElementById("release-date");
    const sizeEl = document.getElementById("release-size");
    const changelogEl = document.getElementById("release-changelog");
    const directBtn = document.getElementById("direct-apk-download-btn");

    if (owner === "OWNER" || repo === "REPOSITORY") {
      pill.className = "status-pill status-none";
      pill.textContent = "No published release (Configure OWNER/REPOSITORY after GitHub upload)";
      versionEl.textContent = "—";
      dateEl.textContent = "—";
      sizeEl.textContent = "—";
      changelogEl.textContent =
        "ارفع المشروع إلى GitHub ثم أنشئ Release أو فعّل GitHub Pages ليتم جلب أحدث إصدار تلقائياً.";
      directBtn.style.display = "none";
      return;
    }

    try {
      // Check GitHub Actions latest run status first for Build in progress / Build failed
      const runsResp = await fetch(
        `https://api.github.com/repos/${owner}/${repo}/actions/runs?per_page=1`
      );
      let latestRun = null;
      if (runsResp.ok) {
        const runsData = await runsResp.json();
        latestRun = runsData.workflow_runs && runsData.workflow_runs[0];
      }

      const relResp = await fetch(
        `https://api.github.com/repos/${owner}/${repo}/releases/latest`
      );

      if (relResp.status === 404) {
        if (latestRun && (latestRun.status === "in_progress" || latestRun.status === "queued")) {
          pill.className = "status-pill status-progress";
          pill.textContent = "Build in progress";
          changelogEl.textContent = "جاري بناء حزمة التطبيق حالياً عبر GitHub Actions...";
        } else if (latestRun && latestRun.conclusion === "failure") {
          pill.className = "status-pill status-failed";
          pill.textContent = "Build failed";
          changelogEl.textContent = "فشل آخر بناء في GitHub Actions. راجع تبويب Actions.";
        } else {
          pill.className = "status-pill status-none";
          pill.textContent = "No published release";
          changelogEl.textContent = "لم يتم نشر أي GitHub Release رسمي بعد.";
        }
        directBtn.style.display = "none";
        return;
      }

      if (!relResp.ok) {
        throw new Error(`HTTP ${relResp.status}`);
      }

      const rel = await relResp.json();
      const apkAsset = (rel.assets || []).find((a) =>
        (a.name || "").toLowerCase().endsWith(".apk")
      );

      pill.className = "status-pill status-available";
      pill.textContent = "Download available";
      versionEl.textContent = rel.tag_name || rel.name || "—";
      dateEl.textContent = rel.published_at
        ? new Date(rel.published_at).toLocaleDateString("ar-EG")
        : "—";
      sizeEl.textContent = apkAsset ? formatBytes(apkAsset.size) : "راجع صفحة الإصدار";
      changelogEl.textContent = rel.body || "إصدار رسمي من نجم بيئة معزولة.";

      if (apkAsset && apkAsset.browser_download_url) {
        directBtn.href = apkAsset.browser_download_url;
        directBtn.textContent = `تنزيل مباشر (${apkAsset.name})`;
        directBtn.style.display = "inline-flex";
      } else {
        directBtn.style.display = "none";
      }
    } catch (err) {
      pill.className = "status-pill status-none";
      pill.textContent = "No published release";
      changelogEl.textContent =
        "تعذر الاستعلام عن الإصدارات حالياً. يمكنك زيارة صفحة Releases مباشرة.";
      directBtn.style.display = "none";
    }
  }

  document.addEventListener("DOMContentLoaded", loadReleaseState);
})();
