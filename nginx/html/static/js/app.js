(function () {
  const btn = document.getElementById("btn-load");
  const out = document.getElementById("out");
  const status = document.getElementById("status");

  btn.addEventListener("click", async () => {
    status.textContent = "请求中…";
    out.textContent = "";
    const t0 = performance.now();
    try {
      const res = await fetch("/api/v1/products/1", { headers: { Accept: "application/json" } });
      const ms = (performance.now() - t0).toFixed(1);
      const instance = res.headers.get("X-App-Instance") || "(无响应头)";
      const body = await res.text();
      status.textContent = `HTTP ${res.status} · ${ms} ms · ${instance}`;
      out.textContent = body;
    } catch (e) {
      status.textContent = "失败";
      out.textContent = String(e);
    }
  });
})();
