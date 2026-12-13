// Builds Agentic_Commerce_Trust_Layer.pptx
const path = require("path");
const pptxgen = require("pptxgenjs");
const React = require("react");
const ReactDOMServer = require("react-dom/server");
const sharp = require("sharp");
const fa = require("react-icons/fa");
const { applyTheme } = require(
  "/Users/rameshpatil/Library/Application Support/Claude/local-agent-mode-sessions/skills-plugin/97ca1a01-367b-4dc0-b298-0f37133f51cf/b8d66cb8-1a14-4bef-b278-ccf767b995e1/skills/pptx/scripts/apply_theme.js"
);

const OUT = path.join(__dirname, "..", "Agentic_Commerce_Trust_Layer.pptx");

const THEME = {
  name: "Agentic Trust",
  headFontFace: "Arial",
  bodyFontFace: "Calibri",
  colors: {
    dk1: "1B2B33", lt1: "FFFFFF", dk2: "0E2A35", lt2: "EEF4F4",
    accent1: "0F9C9C", accent2: "F2A93B", accent3: "3BA55C", accent4: "D9534F",
    accent5: "5B7A86", accent6: "BFD8D8", hlink: "0F9C9C", folHlink: "5B7A86",
  },
};
const HEX = THEME.colors;

async function icon(Comp, color) {
  const svg = ReactDOMServer.renderToStaticMarkup(
    React.createElement(Comp, { color: "#" + color, size: 256 })
  );
  const buf = await sharp(Buffer.from(svg)).resize(256, 256).png().toBuffer();
  return "image/png;base64," + buf.toString("base64");
}

(async () => {
  const pres = new pptxgen();
  pres.layout = "LAYOUT_WIDE"; // 13.33 x 7.5
  pres.title = "Agentic Commerce Trust Layer";
  pres.company = "Wissen Technology";
  pres.theme = { headFontFace: THEME.headFontFace, bodyFontFace: THEME.bodyFontFace };
  const C = pres.SchemeColor;
  const W = 13.333;

  // ---------- Layouts ----------
  pres.defineSlideMaster({
    title: "DARK_TITLE",
    background: { color: C.text2 },
    objects: [
      { placeholder: { options: { name: "title", type: "title", x: 0.8, y: 2.3, w: 11.7, h: 1.6,
          fontSize: 44, bold: true, color: C.background1, valign: "bottom", align: "left", margin: 0 }, text: "" } },
      { placeholder: { options: { name: "body", type: "body", x: 0.8, y: 4.1, w: 11.7, h: 1.2,
          fontSize: 20, color: C.accent6, valign: "top", margin: 0 }, text: "" } },
    ],
  });
  pres.defineSlideMaster({
    title: "CONTENT",
    background: { color: C.background1 },
    objects: [
      { placeholder: { options: { name: "title", type: "title", x: 0.6, y: 0.4, w: 12.1, h: 0.9,
          fontSize: 32, bold: true, color: C.text2, valign: "middle", align: "left", margin: 0 }, text: "" } },
      { text: { text: "Wissen Technology · Agentic commerce trust layer · Work in progress",
          options: { x: 0.6, y: 7.0, w: 9, h: 0.3, fontSize: 10, color: C.accent5, margin: 0 } } },
    ],
    slideNumber: { x: 12.2, y: 7.0, w: 0.5, h: 0.3, fontSize: 10, color: C.accent5, align: "right" },
  });

  const I = {
    robot: await icon(fa.FaRobot, HEX.accent1),
    shield: await icon(fa.FaShieldAlt, HEX.accent1),
    graph: await icon(fa.FaProjectDiagram, HEX.accent1),
    user: await icon(fa.FaUserCheck, HEX.accent1),
    tag: await icon(fa.FaTags, HEX.accent1),
    box: await icon(fa.FaBoxOpen, HEX.accent1),
    gavel: await icon(fa.FaBalanceScale, HEX.accent1),
    bolt: await icon(fa.FaBolt, HEX.accent1),
    ban: await icon(fa.FaBan, HEX.accent4),
    door: await icon(fa.FaDoorOpen, HEX.accent2),
    cloud: await icon(fa.FaCloud, HEX.accent1),
    plug: await icon(fa.FaPlug, HEX.accent1),
    store: await icon(fa.FaStore, HEX.accent1),
    layer: await icon(fa.FaLayerGroup, HEX.accent1),
    wShield: await icon(fa.FaShieldAlt, HEX.lt1),
    wGraph: await icon(fa.FaProjectDiagram, HEX.lt1),
  };

  // helpers
  const card = (s, x, y, w, h, fill, name) =>
    s.addShape(pres.shapes.ROUNDED_RECTANGLE, { x, y, w, h, rectRadius: 0.12,
      fill: { color: fill }, line: { type: "none" }, objectName: name });
  const circleIcon = (s, data, x, y, d, fill, name) => {
    s.addShape(pres.shapes.OVAL, { x, y, w: d, h: d, fill: { color: fill }, line: { type: "none" }, objectName: name + " circle" });
    s.addImage({ data, x: x + d * 0.22, y: y + d * 0.22, w: d * 0.56, h: d * 0.56, objectName: name + " icon" });
  };
  const txt = (s, text, o) => s.addText(text, Object.assign({ isTextBox: true, margin: 0, color: C.text1, fontSize: 14, valign: "top" }, o));

  // ---------- 1. Title ----------
  pres.addSection({ title: "Introduction" });
  let s = pres.addSlide({ masterName: "DARK_TITLE", sectionTitle: "Introduction" });
  s.addText("Agentic commerce trust layer", { placeholder: "title" });
  s.addText("Helping retailers open the AI-agent shopping channel safely\nWissen Technology · Retail lead offer 2 · Work in progress, December 2026", { placeholder: "body" });
  circleIcon(s, I.robot, 0.8, 1.0, 0.9, C.background1, "Title");
  s.addNotes("Retail lead offer 2 from the Retail & CPG Data and AI entry strategy. Bundles agent trust and fraud scoring (recommendation #3) with the product knowledge graph (#5).");

  // ---------- 2. The shift ----------
  pres.addSection({ title: "The opportunity" });
  s = pres.addSlide({ masterName: "CONTENT", sectionTitle: "The opportunity" });
  s.addText("AI agents are becoming shoppers", { placeholder: "title" });
  const stats = [
    ["9 in 10", "retail executives expect AI to be used more than search engines"],
    ["½", "expect today's multistep shopping journey to collapse by 2027"],
    ["US first", "OpenAI, Google, Shopify, Visa and Mastercard are launching agent shopping and payments there"],
  ];
  stats.forEach(([n, l], i) => {
    const x = 0.6 + i * 4.1;
    card(s, x, 1.7, 3.8, 3.6, C.background2, "Stat card " + (i + 1));
    txt(s, n, { x: x + 0.35, y: 2.0, w: 3.1, h: 1.3, fontSize: 54, bold: true, color: C.accent1, fontFace: THEME.headFontFace, valign: "middle" });
    txt(s, l, { x: x + 0.35, y: 3.45, w: 3.1, h: 1.6, fontSize: 16 });
  });
  txt(s, "A customer says “reorder my usual groceries” and the agent finds, picks and pays. The retailer never sees a human session.",
    { x: 0.6, y: 5.65, w: 12.1, h: 0.8, fontSize: 18, italic: true, color: C.text2 });
  txt(s, "Sources: Deloitte 2026 Retail Industry Global Outlook", { x: 0.6, y: 6.55, w: 8, h: 0.3, fontSize: 10, color: C.accent5 });

  // ---------- 3. The dilemma ----------
  s = pres.addSlide({ masterName: "CONTENT", sectionTitle: "The opportunity" });
  s.addText("Retailers face a dilemma with agent traffic", { placeholder: "title" });
  card(s, 0.6, 1.6, 5.9, 1.4, C.background2, "Block option");
  circleIcon(s, I.ban, 0.85, 1.85, 0.9, C.background1, "Block");
  txt(s, [{ text: "Block all agents", options: { bold: true, fontSize: 18, breakLine: true } },
    { text: "Lose a fast-growing sales channel to competitors", options: { fontSize: 15 } }], { x: 2.0, y: 1.8, w: 4.3, h: 1.0, valign: "middle" });
  card(s, 6.8, 1.6, 5.9, 1.4, C.background2, "Allow option");
  circleIcon(s, I.door, 7.05, 1.85, 0.9, C.background1, "Allow");
  txt(s, [{ text: "Let every agent in", options: { bold: true, fontSize: 18, breakLine: true } },
    { text: "Take on fraud, promotion abuse and margin loss", options: { fontSize: 15 } }], { x: 8.2, y: 1.8, w: 4.3, h: 1.0, valign: "middle" });
  txt(s, "Why today's fraud tools break down", { x: 0.6, y: 3.35, w: 12, h: 0.4, fontSize: 20, bold: true, color: C.text2 });
  const probs = [
    [I.robot, "Every order looks like a bot", "Real shopping agents are hard to tell from scrapers, scalpers and fraud bots"],
    [I.tag, "Promotions exploited at scale", "Coupon stacking and price errors hit in seconds"],
    [I.box, "Agents misread products", "Wrong items mean returns, disputes and chargebacks"],
    [I.gavel, "Liability is unclear", "Customer, agent platform or retailer: who pays?"],
  ];
  probs.forEach(([ic, h, d], i) => {
    const x = 0.6 + i * 3.075;
    circleIcon(s, ic, x, 3.95, 0.75, C.background2, "Problem " + (i + 1));
    txt(s, h, { x, y: 4.85, w: 2.8, h: 0.7, fontSize: 16, bold: true });
    txt(s, d, { x, y: 5.3, w: 2.8, h: 1.1, fontSize: 14, color: C.accent5 });
  });

  // ---------- 4. The offer ----------
  pres.addSection({ title: "The offer" });
  s = pres.addSlide({ masterName: "CONTENT", sectionTitle: "The offer" });
  s.addText("One offer, two parts: win agent traffic and protect it", { placeholder: "title" });
  const parts = [
    [I.wShield, "Agent trust and fraud scoring", "Protects the channel",
      ["Verifies the agent and the customer's mandate", "Scores every agent order in milliseconds", "Enforces agent-channel pricing and policy", "Logs every decision for audit and disputes"]],
    [I.wGraph, "Product knowledge graph", "Wins the channel",
      ["Clean, machine-readable products, prices and stock", "Every attribute and claim linked to a source", "Published in formats agents can read", "Feeds the trust layer's order checks"]],
  ];
  parts.forEach(([ic, h, tag, bullets], i) => {
    const x = 0.6 + i * 6.2;
    card(s, x, 1.6, 5.9, 3.9, i === 0 ? C.text2 : C.accent1, "Offer part " + (i + 1));
    s.addImage({ data: ic, x: x + 0.4, y: 1.95, w: 0.65, h: 0.65, objectName: "Offer icon " + (i + 1) });
    txt(s, h, { x: x + 1.3, y: 1.9, w: 4.3, h: 0.5, fontSize: 22, bold: true, color: C.background1 });
    txt(s, tag, { x: x + 1.3, y: 2.4, w: 4.3, h: 0.4, fontSize: 15, italic: true, color: i === 0 ? C.accent6 : C.background1 });
    txt(s, bullets.map((b, j) => ({ text: b, options: { bullet: true, breakLine: j < bullets.length - 1 } })),
      { x: x + 0.4, y: 3.15, w: 5.1, h: 2.8, fontSize: 16, color: C.background1, paraSpaceAfter: 10 });
  });
  txt(s, "Builds on Wissen's banking skills: card-fraud scoring, KYC checks, rules engines, audit trails and model-risk management.",
    { x: 0.6, y: 5.8, w: 12.1, h: 0.4, fontSize: 15, italic: true, color: C.text2 });

  // ---------- 5. Architecture ----------
  pres.addSection({ title: "How it works" });
  s = pres.addSlide({ masterName: "CONTENT", sectionTitle: "How it works" });
  s.addText("A gateway in front of the retailer's existing stack", { placeholder: "title" });
  // agents column
  txt(s, "AI agents", { x: 0.6, y: 1.55, w: 2.6, h: 0.4, fontSize: 16, bold: true, color: C.accent5 });
  ["ChatGPT", "Gemini", "Perplexity", "Custom bots"].forEach((a, i) => {
    card(s, 0.6, 2.05 + i * 0.85, 2.6, 0.65, C.background2, "Agent " + a);
    txt(s, a, { x: 0.6, y: 2.05 + i * 0.85, w: 2.6, h: 0.65, align: "center", valign: "middle", fontSize: 15 });
  });
  // trust layer
  card(s, 3.9, 1.55, 5.4, 3.75, C.text2, "Trust layer box");
  txt(s, "Trust layer (Wissen)", { x: 4.2, y: 1.7, w: 4.8, h: 0.45, fontSize: 18, bold: true, color: C.background1 });
  const steps = ["Agent identity check", "Customer mandate check", "Product and price check", "Risk scoring model", "Policy engine and decision", "Audit log and monitoring"];
  txt(s, steps.map((t, j) => ({ text: `${j + 1}  ${t}`, options: { breakLine: j < steps.length - 1 } })),
    { x: 4.2, y: 2.3, w: 4.8, h: 2.9, fontSize: 18, color: C.background1, paraSpaceAfter: 8 });
  // retailer column
  txt(s, "Retailer's existing stack", { x: 10.0, y: 1.55, w: 2.7, h: 0.4, fontSize: 16, bold: true, color: C.accent5 });
  ["Commerce platform", "Payments", "Order management", "Existing fraud tool"].forEach((a, i) => {
    card(s, 10.0, 2.05 + i * 0.85, 2.7, 0.65, C.background2, "Stack " + a);
    txt(s, a, { x: 10.0, y: 2.05 + i * 0.85, w: 2.7, h: 0.65, align: "center", valign: "middle", fontSize: 15 });
  });
  // arrows
  s.addShape(pres.shapes.RIGHT_ARROW, { x: 3.3, y: 3.1, w: 0.5, h: 0.5, fill: { color: C.accent1 }, line: { type: "none" }, objectName: "Arrow in" });
  s.addShape(pres.shapes.RIGHT_ARROW, { x: 9.4, y: 3.1, w: 0.5, h: 0.5, fill: { color: C.accent1 }, line: { type: "none" }, objectName: "Arrow out" });
  s.addShape(pres.shapes.UP_ARROW, { x: 6.35, y: 5.4, w: 0.5, h: 0.45, fill: { color: C.accent1 }, line: { type: "none" }, objectName: "Arrow graph" });
  card(s, 3.9, 5.95, 5.4, 0.75, C.accent1, "Graph box");
  txt(s, "Product knowledge graph", { x: 3.9, y: 5.95, w: 5.4, h: 0.75, align: "center", valign: "middle", fontSize: 17, bold: true, color: C.background1 });
  txt(s, "The retailer keeps its systems. The layer adds checks in front of them.", { x: 10.0, y: 5.6, w: 2.7, h: 1.1, fontSize: 14, italic: true, color: C.accent5 });

  // ---------- 6. Order walkthrough ----------
  s = pres.addSlide({ masterName: "CONTENT", sectionTitle: "How it works" });
  s.addText("One agent order, checked in milliseconds", { placeholder: "title" });
  card(s, 0.6, 1.5, 12.1, 0.8, C.background2, "Scenario");
  txt(s, [{ text: "Scenario: ", options: { bold: true } }, { text: "“Order the Brand-X waterproof jacket, size M, under $150, from RetailerCo.”", options: { italic: true } }],
    { x: 0.9, y: 1.5, w: 11.6, h: 0.8, fontSize: 17, valign: "middle" });
  const flow = [
    [I.robot, "Verify the agent", "Signed identity checked against a registry of known agents"],
    [I.user, "Verify the mandate", "Customer authorised this agent, up to $150, for a jacket"],
    [I.graph, "Check the product", "SKU, size, stock, price and “waterproof” match the graph"],
    [I.bolt, "Score the risk", "Fraud model scores agent, customer, basket and delivery"],
    [I.gavel, "Apply policy", "Approve, ask the customer to confirm, or decline"],
    [I.layer, "Log and learn", "Reasons logged; outcomes retrain the model"],
  ];
  flow.forEach(([ic, h, d], i) => {
    const x = 0.6 + i * 2.05;
    circleIcon(s, ic, x + 0.45, 2.75, 0.9, C.background2, "Step " + (i + 1));
    txt(s, String(i + 1), { x: x + 0.45, y: 3.75, w: 0.9, h: 0.4, align: "center", fontSize: 14, bold: true, color: C.accent1 });
    txt(s, h, { x, y: 4.2, w: 1.85, h: 0.7, fontSize: 16, bold: true, align: "center" });
    txt(s, d, { x, y: 4.7, w: 1.85, h: 1.6, fontSize: 14, color: C.accent5, align: "center" });
    if (i < flow.length - 1)
      s.addShape(pres.shapes.RIGHT_ARROW, { x: x + 1.55, y: 3.05, w: 0.35, h: 0.3, fill: { color: C.accent6 }, line: { type: "none" }, objectName: "Flow arrow " + (i + 1) });
  });

  // ---------- 7. Scoring ----------
  s = pres.addSlide({ masterName: "CONTENT", sectionTitle: "How it works" });
  s.addText("Bank-grade risk scoring, tuned for agents", { placeholder: "title" });
  const hdr = { bold: true, color: C.background1, fill: { color: C.text2 }, fontSize: 15 };
  const rows = [
    ["Agent", "Reputation, order history, registration age"],
    ["Customer", "Account age, past returns, links to fraud rings"],
    ["Order", "Basket value, resale-prone items, promotion stacking"],
    ["Speed", "Orders per minute, shared addresses across accounts"],
    ["Delivery", "Address risk, freight forwarders, history mismatch"],
    ["Graph match", "Order doesn't fit the request or the catalogue"],
  ];
  s.addTable([[{ text: "Signal", options: hdr }, { text: "Examples", options: hdr }],
    ...rows.map(([a, b], i) => [{ text: a, options: { bold: true, fontSize: 14, fill: { color: i % 2 ? C.background1 : C.background2 } } },
      { text: b, options: { fontSize: 14, fill: { color: i % 2 ? C.background1 : C.background2 } } }])],
  { x: 0.6, y: 1.6, w: 7.2, colW: [1.7, 5.5], rowH: 0.62, border: { type: "none" }, color: C.text1, valign: "middle", margin: 0.1, objectName: "Signals table" });
  txt(s, "Score 0–1000 → decision", { x: 8.3, y: 1.6, w: 4.4, h: 0.45, fontSize: 18, bold: true, color: C.text2 });
  const bands = [
    ["Under 200 + verified agent", "Approve", C.accent3],
    ["200 to 600", "Ask the customer to confirm", C.accent2],
    ["Over 600, or unverified agent on scarce items", "Decline", C.accent4],
  ];
  bands.forEach(([r, d, col], i) => {
    const y = 2.2 + i * 1.05;
    card(s, 8.3, y, 4.4, 0.9, col, "Band " + (i + 1));
    txt(s, [{ text: d, options: { bold: true, fontSize: 16, breakLine: true } }, { text: r, options: { fontSize: 14 } }],
      { x: 8.5, y, w: 4.0, h: 0.9, valign: "middle", color: C.background1 });
  });
  txt(s, "Plus agent-channel rules, for example one promo code per order, no price-match, 14-day returns.",
    { x: 8.3, y: 5.45, w: 4.4, h: 1.0, fontSize: 14, italic: true, color: C.accent5 });

  // ---------- 8. Knowledge graph ----------
  s = pres.addSlide({ masterName: "CONTENT", sectionTitle: "How it works" });
  s.addText("Building the product knowledge graph", { placeholder: "title" });
  const kg = [
    ["Ingest", "Product, ERP, pricing, inventory and supplier feeds"],
    ["Clean and enrich", "Standardise attributes; LLMs pull facts from messy descriptions"],
    ["Verify", "Link claims to certificates and tests (ties to the CPG product-truth offer)"],
    ["Publish", "schema.org, agent platform feeds, APIs and MCP endpoints"],
    ["Keep live", "Price and stock in near real time, because agents act instantly"],
  ];
  kg.forEach(([h, d], i) => {
    const x = 0.6 + i * 2.46;
    card(s, x, 1.7, 2.26, 2.95, i % 2 ? C.background2 : C.background2, "Graph step " + (i + 1));
    txt(s, String(i + 1).padStart(2, "0"), { x: x + 0.25, y: 1.95, w: 1.8, h: 0.8, fontSize: 36, bold: true, color: C.accent1, fontFace: THEME.headFontFace });
    txt(s, h, { x: x + 0.25, y: 2.8, w: 1.8, h: 0.5, fontSize: 17, bold: true });
    txt(s, d, { x: x + 0.25, y: 3.35, w: 1.85, h: 1.75, fontSize: 14, color: C.accent5 });
  });
  circleIcon(s, I.graph, 0.6, 5.05, 0.85, C.background2, "Graph why");
  txt(s, [{ text: "Why agents need it: ", options: { bold: true } }, { text: "agents don't browse web pages. They reason over structured data, and retailers with messy catalogues get skipped or misrepresented." }],
    { x: 1.7, y: 5.05, w: 11.0, h: 0.85, fontSize: 16, valign: "middle" });

  // ---------- 9. Integration ----------
  s = pres.addSlide({ masterName: "CONTENT", sectionTitle: "How it works" });
  s.addText("Four ways to plug in, across mixed stacks", { placeholder: "title" });
  const integ = [
    [I.cloud, "Edge / CDN", "Runs with Cloudflare or Akamai to sort agent traffic", "Fastest start; handles identity"],
    [I.plug, "API gateway", "Agent orders route through the layer before checkout", "Most control; full solution"],
    [I.store, "Platform app", "Plug-in for Shopify, Salesforce Commerce Cloud and others", "Retailers on one platform"],
    [I.shield, "Beside current fraud tools", "Feeds an agent score into Forter, Riskified and others", "Keeps the existing vendor"],
  ];
  integ.forEach(([ic, h, d, w], i) => {
    const x = 0.6 + (i % 2) * 6.2, y = 1.6 + Math.floor(i / 2) * 2.45;
    card(s, x, y, 5.9, 2.2, C.background2, "Option " + (i + 1));
    circleIcon(s, ic, x + 0.3, y + 0.35, 0.85, C.background1, "Option " + (i + 1));
    txt(s, h, { x: x + 1.45, y: y + 0.3, w: 4.2, h: 0.45, fontSize: 18, bold: true });
    txt(s, d, { x: x + 1.45, y: y + 0.8, w: 4.2, h: 0.75, fontSize: 15 });
    txt(s, w, { x: x + 1.45, y: y + 1.6, w: 4.2, h: 0.4, fontSize: 14, italic: true, color: C.accent1 });
  });
  txt(s, "Platforms cover their own stack. Wissen's edge is staying neutral across all of them.",
    { x: 0.6, y: 6.5, w: 12.1, h: 0.35, fontSize: 15, italic: true, color: C.text2 });

  // ---------- 10. Value ----------
  pres.addSection({ title: "Value and plan" });
  s = pres.addSlide({ masterName: "CONTENT", sectionTitle: "Value and plan" });
  s.addText("Value at stake for a $5B retailer", { placeholder: "title" });
  const vals = [
    ["$1–3M", "loss avoided a year", "Agent trust and fraud scoring", "Agent-channel sales × 1–4 points less fraud and abuse"],
    ["$15–45M", "revenue influenced", "Product knowledge graph", "Online revenue × 1–3% conversion uplift"],
  ];
  vals.forEach(([n, u, h, f], i) => {
    const x = 0.6 + i * 4.0;
    card(s, x, 1.6, 3.7, 3.3, C.background2, "Value " + (i + 1));
    txt(s, n, { x: x + 0.3, y: 1.85, w: 3.2, h: 1.0, fontSize: 48, bold: true, color: C.accent1, fontFace: THEME.headFontFace, valign: "middle" });
    txt(s, u, { x: x + 0.3, y: 2.85, w: 3.2, h: 0.4, fontSize: 16, bold: true });
    txt(s, h, { x: x + 0.3, y: 3.4, w: 3.2, h: 0.4, fontSize: 15, color: C.text2 });
    txt(s, f, { x: x + 0.3, y: 3.95, w: 3.2, h: 1.3, fontSize: 14, color: C.accent5 });
  });
  card(s, 8.6, 1.6, 4.1, 3.3, C.text2, "Positioning");
  txt(s, "Where it sits", { x: 8.9, y: 1.85, w: 3.6, h: 0.45, fontSize: 18, bold: true, color: C.background1 });
  const pos = ["Both parts in the “Lead” quadrant: open market, strong Wissen fit", "Salesforce, Shopify, Visa and Mastercard each cover their own platform", "Gap: a retailer-side layer across mixed stacks", "Opens the channel, not just cuts fraud"];
  txt(s, pos.map((p, j) => ({ text: p, options: { bullet: true, breakLine: j < pos.length - 1 } })),
    { x: 8.9, y: 2.4, w: 3.6, h: 3.0, fontSize: 14, color: C.background1, paraSpaceAfter: 8 });
  txt(s, "Advisor estimates from stated assumptions, not client data; agent share of sales is still unproven. Validate in discovery before quoting.",
    { x: 0.6, y: 5.2, w: 12.1, h: 0.7, fontSize: 14, italic: true, color: C.accent5 });

  // ---------- 11. Rollout ----------
  s = pres.addSlide({ masterName: "CONTENT", sectionTitle: "Value and plan" });
  s.addText("From discovery to outcome-linked fees in about 20 weeks", { placeholder: "title" });
  const phases = [
    ["Weeks 0–4", "Discovery", "Measure agent and bot traffic, map catalogue gaps, agree policies"],
    ["Weeks 4–12", "Shadow mode", "Score agent orders without blocking; show what would have been caught"],
    ["Weeks 12–20", "Live pilot", "Decisions on for one category or region; graph published to 1–2 agent platforms"],
    ["After week 20", "Scale", "More agent protocols and categories; outcome-linked or managed-service fee"],
  ];
  s.addShape(pres.shapes.LINE, { x: 0.9, y: 2.25, w: 11.5, h: 0, line: { color: C.accent6, width: 3 }, objectName: "Timeline" });
  phases.forEach(([w, h, d], i) => {
    const x = 0.6 + i * 3.075;
    s.addShape(pres.shapes.OVAL, { x: x + 0.1, y: 2.0, w: 0.5, h: 0.5, fill: { color: i === 3 ? C.accent2 : C.accent1 }, line: { color: C.background1, width: 3 }, objectName: "Phase dot " + (i + 1) });
    txt(s, w, { x, y: 1.5, w: 2.8, h: 0.4, fontSize: 14, bold: true, color: C.accent5 });
    card(s, x, 2.85, 2.8, 2.4, C.background2, "Phase " + (i + 1));
    txt(s, h, { x: x + 0.25, y: 3.05, w: 2.3, h: 0.5, fontSize: 18, bold: true });
    txt(s, d, { x: x + 0.25, y: 3.6, w: 2.35, h: 2.1, fontSize: 15 });
  });
  txt(s, "Commercial model: paid discovery → pilot → outcome-linked fee (share of fraud avoided or agent revenue) or managed service.",
    { x: 0.6, y: 5.6, w: 12.1, h: 0.5, fontSize: 15, italic: true, color: C.text2 });

  // ---------- 12. Risks ----------
  s = pres.addSlide({ masterName: "CONTENT", sectionTitle: "Value and plan" });
  s.addText("Risks and how we handle them", { placeholder: "title" });
  const risks = [
    ["Standards are still settling", "Visa, Mastercard, OpenAI/Stripe, Google and Cloudflare each push a protocol", "Support many protocols behind one adapter layer"],
    ["Agent volume is unproven", "If agent shopping grows slowly, the fraud-savings case is thin", "Bundle the knowledge graph, which pays back through conversion now"],
    ["Platforms may build it in", "Shopify, Stripe or Visa could ship “good enough” trust features", "Stay neutral across stacks and lead on bank-grade governance"],
  ];
  const rh = { bold: true, color: C.background1, fill: { color: C.text2 }, fontSize: 15 };
  s.addTable([[{ text: "Risk", options: rh }, { text: "Why it matters", options: rh }, { text: "Mitigation", options: rh }],
    ...risks.map((r, i) => r.map((c, j) => ({ text: c, options: { fontSize: 15, bold: j === 0, color: j === 2 ? C.accent1 : C.text1, fill: { color: i % 2 ? C.background1 : C.background2 } } })))],
  { x: 0.6, y: 1.7, w: 12.1, colW: [3.2, 4.6, 4.3], rowH: [0.6, 1.25, 1.25, 1.25], border: { type: "none" }, valign: "middle", margin: 0.15, objectName: "Risk table" });

  // ---------- 13. Decisions ----------
  s = pres.addSlide({ masterName: "DARK_TITLE", sectionTitle: "Value and plan" });
  s.addText("Decisions needed to start", { placeholder: "title" });
  const dec = [
    "Name an owner for the offer and fill the Wissen proof with real teams, assets and references",
    "Approve the showcase pod: [size] for [weeks], [budget to confirm]",
    "Start in the US, where agent platforms and payment networks launch first",
    "Pick a co-sell partner: Shopify or Salesforce",
    "Find one friendly retailer for a shadow-mode pilot",
  ];
  txt(s, dec.map((d, j) => ({ text: d, options: { bullet: { type: "number" }, breakLine: j < dec.length - 1 } })),
    { x: 0.8, y: 4.1, w: 11.7, h: 2.9, fontSize: 18, color: C.background1, paraSpaceAfter: 8 });
  circleIcon(s, I.shield, 0.8, 1.0, 0.9, C.background1, "Closing");

  await pres.writeFile({ fileName: OUT });
  await applyTheme(OUT, THEME);
  console.log("Wrote", OUT);
})();
