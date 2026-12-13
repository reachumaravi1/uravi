// Dashboard for the agentic commerce trust layer POC. Plain JS, no build step.
const $ = (s, el = document) => el.querySelector(s);
const $$ = (s, el = document) => [...el.querySelectorAll(s)];
const esc = (v) => String(v ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
const money = (n) => "$" + Number(n || 0).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const LABEL = { APPROVE: "Approve", APPROVE_WITH_CHANGES: "Approve with changes", STEP_UP: "Step-up", DECLINE: "Decline" };

async function api(path, body) {
  const res = await fetch("/api" + path, body === undefined ? {} : {
    method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body),
  });
  const data = await res.json();
  if (!res.ok) throw new Error(data.error || res.statusText);
  return data;
}

function toast(msg) {
  const t = $("#toast");
  t.textContent = msg;
  t.classList.add("show");
  clearTimeout(toast.timer);
  toast.timer = setTimeout(() => t.classList.remove("show"), 2200);
}

const state = { selected: null, policy: null, catalog: [], agents: [], customers: [], live: null };

// ---------------- tabs ----------------
$$(".tab").forEach((b) => b.addEventListener("click", () => {
  $$(".tab").forEach((x) => x.classList.toggle("active", x === b));
  $$(".panel").forEach((p) => p.classList.toggle("active", p.id === "tab-" + b.dataset.tab));
}));

// ---------------- stats + feed ----------------
async function refresh() {
  const [stats, audit] = await Promise.all([api("/stats"), api("/audit?limit=60")]);
  const c = stats.counts;
  $("#stats").innerHTML = [
    ["", stats.total, "Agent orders"],
    ["approve", c.APPROVE + c.APPROVE_WITH_CHANGES, "Approved"],
    ["stepup", c.STEP_UP, "Step-up"],
    ["decline", c.DECLINE, "Declined"],
    ["decline", money(stats.valueBlocked), "Value blocked"],
  ].map(([cls, v, l]) => `<div class="stat ${cls}"><b>${esc(v)}</b><span>${esc(l)}</span></div>`).join("");

  $("#feedCount").textContent = stats.total ? `${stats.total} order${stats.total === 1 ? "" : "s"}` : "";
  const feed = $("#feed");
  if (!audit.length) { feed.innerHTML = `<p class="empty">Run a scenario or turn on live traffic.</p>`; return; }
  const known = new Set($$(".feed-row", feed).map((r) => r.dataset.id));
  feed.innerHTML = audit.map((o) => `
    <div class="feed-row ${o.id === state.selected ? "selected" : ""}" data-id="${esc(o.id)}" tabindex="0" role="button"
         style="${known.has(o.id) ? "animation:none" : ""}">
      <span class="chip ${esc(o.outcome)}">${esc(LABEL[o.outcome])}</span>
      <span class="who">${esc(o.agentName)} → ${esc(o.customerName)}</span>
      <span class="amt">${money(o.total)}</span>
      <span class="sub">${esc(o.id)} · score ${o.score} · ${new Date(o.at).toLocaleTimeString()}${o.reason ? " · " + esc(o.reason) : ""}${o.resolution ? " · " + esc(o.resolution) : ""}</span>
    </div>`).join("");
}

$("#feed").addEventListener("click", (e) => {
  const row = e.target.closest(".feed-row");
  if (row) select(row.dataset.id);
});
$("#feed").addEventListener("keydown", (e) => {
  const row = e.target.closest(".feed-row");
  if (row && (e.key === "Enter" || e.key === " ")) { e.preventDefault(); select(row.dataset.id); }
});

async function select(id) {
  state.selected = id;
  $$(".feed-row").forEach((r) => r.classList.toggle("selected", r.dataset.id === id));
  const d = await api("/orders/" + id);
  renderInspector($("#inspector"), d);
}

// ---------------- inspector ----------------
function renderInspector(el, d) {
  const p = state.policy || { approveBelow: 200, declineAbove: 600 };
  const pct = (v) => Math.min(100, Math.max(0, v / 10));
  const maxPts = Math.max(100, ...d.contributions.map((c) => c.points));
  el.innerHTML = `
    <div class="ins-head">
      <div>
        <h2>${esc(d.agentName)} → ${esc(d.customerName)}</h2>
        <div class="meta">${esc(d.id)} · ${new Date(d.at).toLocaleString()} · scenario: ${esc(d.scenario)}</div>
      </div>
      <span class="chip outcome ${esc(d.outcome)}">${esc(LABEL[d.outcome])}</span>
    </div>

    <div class="gauge">
      <div class="gauge-bar" style="--a:${pct(p.approveBelow)}%;--d:${pct(p.declineAbove)}%">
        <div class="gauge-mark" style="left:${pct(d.score)}%"></div>
      </div>
      <div class="gauge-labels"><span>0 · approve</span><span class="gauge-score">Risk score ${d.score} · order ${money(d.total)}</span><span>decline · 1000</span></div>
    </div>

    ${d.reasons.length ? `<div class="reasons"><strong>Why</strong><ul>${d.reasons.map((r) => `<li>${esc(r)}</li>`).join("")}</ul></div>` : ""}
    ${d.changes.length ? `<div class="box changes"><h3>Changes applied by policy</h3><ul>${d.changes.map((c) => `<li>${esc(c)}</li>`).join("")}</ul></div>` : ""}
    ${d.suggestions.length ? `<div class="box suggest"><h3>Knowledge graph suggests</h3><ul>${d.suggestions.map((s) => `<li><b>${esc(s.name)}</b> (${esc(s.sku)}, ${money(s.price)}): ${esc(s.why)}</li>`).join("")}</ul></div>` : ""}
    ${d.stepUp && !d.resolution ? `<div class="box stepup"><h3>Waiting for the customer</h3><div>${esc(d.stepUp.method)} · ${esc(d.stepUp.challengeId)}</div>
        <div class="actions"><button class="btn approve small" data-confirm="true">Customer confirms</button><button class="btn decline small" data-confirm="false">Customer rejects</button></div></div>` : ""}
    ${d.resolution ? `<div class="box stepup"><h3>Step-up resolved</h3>${esc(d.resolution)}</div>` : ""}

    <ol class="steps">
      ${d.steps.map((s, i) => `
        <li class="step">
          <div class="dot ${esc(s.status)}" aria-label="${esc(s.status)}">${s.status === "PASS" ? "✓" : s.status === "WARN" ? "!" : "✕"}</div>
          <div>
            <h3>${i + 1}. ${esc(s.name)}</h3>
            ${s.key === "risk" && d.contributions.length ? `<div class="contrib">${d.contributions.map((c) => `
              <div class="contrib-row"><span>${esc(c.label)}</span><span class="contrib-bar"><i style="width:${(c.points / maxPts) * 100}%"></i></span><b>+${c.points}</b></div>`).join("")}</div>
              <ul>${s.findings.filter((f) => !f.startsWith("+")).map((f) => `<li>${esc(f)}</li>`).join("")}</ul>`
              : `<ul>${s.findings.map((f) => `<li>${esc(f)}</li>`).join("")}</ul>`}
          </div>
        </li>`).join("")}
    </ol>

    <details><summary>Signed request from the agent</summary><pre>${esc(JSON.stringify(d.request, null, 2))}</pre></details>`;

  $$("[data-confirm]", el).forEach((b) => b.addEventListener("click", async () => {
    const updated = await api(`/orders/${d.id}/confirm`, { confirmed: b.dataset.confirm === "true" });
    renderInspector(el, updated);
    toast(updated.resolution);
    refresh();
  }));
}

// ---------------- scenarios + live traffic ----------------
async function loadScenarios() {
  const list = await api("/scenarios");
  $("#scenarioList").innerHTML = list.map((s) => `
    <button class="scenario" data-id="${esc(s.id)}">
      <div class="row"><strong>${esc(s.title)}</strong><span class="chip ${LABEL[s.expected] ? esc(s.expected) : "other"}">${esc(LABEL[s.expected] || s.expected)}</span></div>
      <p>${esc(s.description)}</p>
    </button>`).join("");
  $$(".scenario").forEach((b) => b.addEventListener("click", () => runScenario(b.dataset.id)));
}

async function runScenario(id) {
  try {
    const results = await api("/simulate", { scenario: id });
    await refresh();
    const last = results[results.length - 1];
    if (last) select(last.id);
    if (results.length > 1) toast(`${results.length} orders sent`);
  } catch (e) { toast(e.message); }
}

$("#liveToggle").addEventListener("change", (e) => {
  clearInterval(state.live);
  if (e.target.checked) {
    const tick = async () => { await api("/simulate", { scenario: "random" }).catch(() => {}); refresh(); };
    tick();
    state.live = setInterval(tick, 1600);
  }
});

$("#reset").addEventListener("click", async () => {
  await api("/reset", {});
  state.selected = null;
  $("#inspector").innerHTML = `<p class="empty">Select an order to see every check the trust layer ran.</p>`;
  refresh();
  toast("Audit log cleared");
});

// ---------------- order builder ----------------
function fillBuilder() {
  $("#fAgent").innerHTML = state.agents.map((a) => `<option value="${esc(a.id)}">${esc(a.name)} (${esc(a.status)})</option>`).join("")
    + `<option value="agt_unknown_bot">Unregistered bot</option>`;
  $("#fCustomer").innerHTML = state.customers.map((c) => `<option value="${esc(c.id)}">${esc(c.name)}</option>`).join("");
  $("#fSku").innerHTML = state.catalog.map((p) => `<option value="${esc(p.sku)}">${esc(p.name)}</option>`).join("");
  const syncProduct = () => {
    const p = state.catalog.find((x) => x.sku === $("#fSku").value);
    $("#fSize").innerHTML = Object.entries(p.stock).map(([s, q]) => `<option value="${esc(s)}">${esc(s)} (${q} in stock)</option>`).join("");
    $("#fPrice").value = p.price;
    $("#fCats").placeholder = `defaults to ${p.category}`;
  };
  $("#fSku").addEventListener("change", syncProduct);
  syncProduct();
}

$("#builderForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const f = Object.fromEntries(new FormData(e.target));
  f.forgeSignature = e.target.forgeSignature.checked;
  ["qty", "quotedPrice", "maxAmount"].forEach((k) => (f[k] = Number(f[k])));
  try {
    const d = await api("/orders/custom", f);
    renderInspector($("#builderResult"), d);
    refresh();
  } catch (err) { toast(err.message); }
});

// ---------------- knowledge graph ----------------
function renderGraph() {
  const name = (sku) => (state.catalog.find((p) => p.sku === sku) || {}).name || sku;
  $("#graph").innerHTML = state.catalog.map((p) => `
    <article class="card product">
      <div class="row" style="display:flex;justify-content:space-between;gap:8px">
        <div><h3>${esc(p.name)}</h3><div class="sku">${esc(p.sku)} · ${esc(p.brand)} · ${esc(p.category)}</div></div>
        <div class="price">${money(p.price)}</div>
      </div>
      <div class="tags">
        ${Object.entries(p.attributes).map(([k, v]) => `<span class="tag ${v === true ? "yes" : v === false ? "no" : ""}">${esc(k)}${typeof v === "boolean" ? "" : ": " + esc(v)}</span>`).join("")}
        ${p.scarce ? `<span class="tag no">scarce</span>` : ""}<span class="tag">resale risk: ${esc(p.resaleRisk)}</span>
      </div>
      <h4>Stock by size</h4>
      <div class="stock">${Object.entries(p.stock).map(([s, q]) => `<span class="${q ? "" : "out"}">${esc(s)}: ${q}</span>`).join("")}</div>
      <h4>Verified claims</h4>
      <ul>${p.claims.map((c) => `<li>${esc(c.claim)} <span class="muted">· ${esc(c.source)}</span></li>`).join("")}</ul>
      ${p.relations.length ? `<h4>Relations</h4><div class="rel">${p.relations.map((r) => `${esc(r.type)} → ${esc(name(r.sku))}`).join("<br>")}</div>` : ""}
      <details><summary>Agent-readable JSON-LD</summary><pre data-jsonld="${esc(p.sku)}">Loading…</pre></details>
    </article>`).join("");
  $$("#graph details").forEach((det) => det.addEventListener("toggle", async () => {
    const pre = $("pre", det);
    if (det.open && pre.textContent === "Loading…") pre.textContent = JSON.stringify(await api(`/catalog/${pre.dataset.jsonld}/jsonld`), null, 2);
  }));
}

// ---------------- registry ----------------
function renderRegistry() {
  $("#agentTable").innerHTML = `<tr><th>Agent</th><th>Platform</th><th>Protocol</th><th>Status</th><th>Registered</th><th>Good / bad orders</th><th>Bad rate</th></tr>`
    + state.agents.map((a) => `<tr><td><b>${esc(a.name)}</b><div class="sku muted">${esc(a.id)}</div></td><td>${esc(a.platform)}</td><td>${esc(a.protocol)}</td>
      <td><span class="chip ${a.status === "verified" ? "APPROVE" : "STEP_UP"}">${esc(a.status)}</span></td><td>${a.registeredDays} days</td>
      <td>${a.goodOrders.toLocaleString()} / ${a.badOrders}</td><td>${a.badRate}%</td></tr>`).join("");
  $("#customerTable").innerHTML = `<tr><th>Customer</th><th>Account age</th><th>Return rate</th><th>Fraud-ring link</th><th>Delivery address</th></tr>`
    + state.customers.map((c) => `<tr><td><b>${esc(c.name)}</b><div class="sku muted">${esc(c.id)}</div></td><td>${c.accountAgeDays} days</td>
      <td>${Math.round(c.returnRate * 100)}%</td><td>${c.fraudRingLink ? `<span class="chip DECLINE">yes</span>` : "no"}</td>
      <td>${esc(c.address)}${c.freightForwarder ? ` <span class="chip STEP_UP">freight forwarder</span>` : ""}</td></tr>`).join("");
}

// ---------------- policy ----------------
function renderPolicy() {
  const f = $("#policyForm");
  Object.entries(state.policy).forEach(([k, v]) => {
    const input = f.elements[k];
    if (!input) return;
    if (input.type === "checkbox") input.checked = v; else input.value = v;
  });
  bandPreview();
}

function bandPreview() {
  const f = $("#policyForm");
  const a = Math.max(0, Math.min(1000, Number(f.approveBelow.value)));
  const d = Math.max(a, Math.min(1000, Number(f.declineAbove.value)));
  $("#bandPreview").innerHTML = `
    <div style="flex:${a};background:var(--green)">Approve &lt; ${a}</div>
    <div style="flex:${d - a};background:var(--amber)">Step-up</div>
    <div style="flex:${1000 - d};background:var(--red)">Decline ≥ ${d}</div>`;
}
$("#policyForm").addEventListener("input", bandPreview);
$("#policyForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const f = e.target;
  const body = {};
  $$("input", f).forEach((i) => (body[i.name] = i.type === "checkbox" ? i.checked : Number(i.value)));
  state.policy = await api("/policy", body);
  renderPolicy();
  toast("Policy saved; it applies to the next order");
});

// ---------------- boot ----------------
(async function boot() {
  [state.catalog, state.agents, state.customers, state.policy] = await Promise.all([
    api("/catalog"), api("/agents"), api("/customers"), api("/policy"),
  ]);
  await loadScenarios();
  fillBuilder();
  renderGraph();
  renderRegistry();
  renderPolicy();
  refresh();
})();
