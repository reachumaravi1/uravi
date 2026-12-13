package com.wissen.trust;

import com.wissen.trust.Data.Agent;
import com.wissen.trust.Data.Customer;
import com.wissen.trust.Data.Product;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

/**
 * The trust layer. Every agent order passes six checks:
 * 1 agent identity, 2 customer mandate, 3 product and price (knowledge graph),
 * 4 risk score, 5 policy decision, 6 audit log.
 */
public final class TrustEngine {

    public enum Status { PASS, WARN, FAIL }

    public enum Outcome { APPROVE, APPROVE_WITH_CHANGES, STEP_UP, DECLINE }

    /** One of the six checks, with what it found. */
    public static final class Step implements Json.JsonWritable {
        final String key, name;
        Status status = Status.PASS;
        final List<String> findings = new ArrayList<>();

        Step(String key, String name) { this.key = key; this.name = name; }

        void pass(String f) { findings.add(f); }
        void warn(String f) { findings.add(f); if (status == Status.PASS) status = Status.WARN; }
        void fail(String f) { findings.add(f); status = Status.FAIL; }

        public Object toJson() {
            return Json.map("key", key, "name", name, "status", status.name(), "findings", findings);
        }
    }

    /** A signal that added risk points. */
    public record Contribution(String signal, String label, int points) implements Json.JsonWritable {
        public Object toJson() { return Json.map("signal", signal, "label", label, "points", points); }
    }

    /** The full result for one order, as stored in the audit log. */
    public static final class Decision implements Json.JsonWritable {
        public String id;
        public long at;
        public Outcome outcome;
        public int score;
        public String agentId, agentName, customerId, customerName, scenario;
        public double total;
        public final List<Step> steps = new ArrayList<>();
        public final List<Contribution> contributions = new ArrayList<>();
        public final List<String> reasons = new ArrayList<>();
        public final List<String> changes = new ArrayList<>();
        public final List<Map<String, Object>> suggestions = new ArrayList<>();
        public final List<Map<String, Object>> lines = new ArrayList<>();
        public Map<String, Object> request;
        public Map<String, Object> stepUp;
        public String resolution; // set when a step-up is answered

        public Object toJson() {
            return Json.map("id", id, "at", at, "outcome", outcome.name(), "score", score, "agentId", agentId,
                    "agentName", agentName, "customerId", customerId, "customerName", customerName,
                    "scenario", scenario, "total", total, "steps", steps, "contributions", contributions,
                    "reasons", reasons, "changes", changes, "suggestions", suggestions, "lines", lines,
                    "stepUp", stepUp, "resolution", resolution, "request", request);
        }
    }

    private record Seen(String agentId, String customerId, String address, long at) {}

    private static final int AUDIT_LIMIT = 500;

    /** Intent words the graph can check, mapped to product attributes. */
    private static final Map<String, String> INTENT_ATTRIBUTES = new LinkedHashMap<>();
    static {
        INTENT_ATTRIBUTES.put("waterproof", "waterproof");
        INTENT_ATTRIBUTES.put("noise-cancelling", "noiseCancelling");
        INTENT_ATTRIBUTES.put("noise cancelling", "noiseCancelling");
        INTENT_ATTRIBUTES.put("wireless", "wireless");
        INTENT_ATTRIBUTES.put("organic", "organic");
        INTENT_ATTRIBUTES.put("vegan", "vegan");
        INTENT_ATTRIBUTES.put("gluten-free", "glutenFree");
        INTENT_ATTRIBUTES.put("gluten free", "glutenFree");
        INTENT_ATTRIBUTES.put("limited", "limitedEdition");
    }

    private final Policy policy;
    private final Deque<Seen> recent = new ArrayDeque<>();
    private final LinkedList<Decision> audit = new LinkedList<>();
    private final AtomicLong seq = new AtomicLong(1000);

    public TrustEngine(Policy policy) { this.policy = policy; }

    public Policy policy() { return policy; }

    // =====================================================================
    public synchronized Decision evaluate(Map<String, Object> req, long now) {
        Policy p = policy.copy();
        Decision d = new Decision();
        d.id = "ord_" + seq.incrementAndGet();
        d.at = now;
        d.request = req;
        d.scenario = Json.str(req, "scenario");
        boolean hardDecline = false;
        boolean needsConfirmation = false; // e.g. product doesn't match the request

        Map<String, Object> mandate = Json.obj(req, "mandate");
        String agentId = Json.str(req, "agentId");
        String customerId = Json.str(mandate, "customerId");
        Agent agent = Data.agent(agentId);
        Customer customer = Data.customer(customerId);
        d.agentId = agentId;
        d.agentName = agent != null ? agent.name() : (agentId == null ? "Unknown agent" : agentId + " (unregistered)");
        d.customerId = customerId;
        d.customerName = customer != null ? customer.name() : "Unknown customer";

        // ---- 1. Agent identity ----
        Step s1 = new Step("identity", "Verify the agent");
        d.steps.add(s1);
        boolean agentVerified = false;
        if (agent == null) {
            s1.warn("Agent '" + agentId + "' is not in the registry of known agents");
            d.contributions.add(new Contribution("agent", "Unregistered agent", 300));
        } else {
            String expected = Signer.hmac(agent.secret(), Signer.agentPayload(req));
            if (!Signer.matches(expected, Json.str(req, "agentSignature"))) {
                s1.fail("Signature does not match " + agent.name() + "'s registered key: possible impersonation");
                d.reasons.add("Agent signature invalid (impersonation)");
                hardDecline = true;
            } else {
                s1.pass("Signature verified against " + agent.platform() + " key (" + agent.protocol() + ")");
                agentVerified = agent.status().equals("verified");
                if (agentVerified) s1.pass("Registry status: verified, " + agent.registeredDays() + " days");
                else {
                    s1.warn("Registry status: " + agent.status() + ", only " + agent.registeredDays() + " days old");
                    d.contributions.add(new Contribution("agent", "Provisional agent", 120));
                }
                int rep = (int) Math.min(150, Math.round(agent.badRate() * 1000));
                if (rep > 0) d.contributions.add(new Contribution("agent", String.format(Locale.ROOT,
                        "Agent bad-order rate %.1f%%", agent.badRate() * 100), rep));
            }
            long age = now - (long) Json.num(req, "timestamp", 0);
            if (age > 5 * 60_000 || age < -60_000) {
                s1.fail("Request timestamp outside the 5-minute window (replay?)");
                d.reasons.add("Stale or replayed request");
                hardDecline = true;
            }
        }

        // ---- 2. Customer mandate ----
        Step s2 = new Step("mandate", "Verify the mandate");
        d.steps.add(s2);
        if (customer == null) {
            s2.fail("Customer '" + customerId + "' not found");
            d.reasons.add("Unknown customer");
            hardDecline = true;
        } else {
            String expected = Signer.hmac(customer.secret(), Signer.mandatePayload(mandate));
            if (!Signer.matches(expected, Json.str(mandate, "signature"))) {
                s2.fail("Mandate is not signed by " + customer.name());
                d.reasons.add("Mandate signature invalid");
                hardDecline = true;
            } else s2.pass("Mandate signed by " + customer.name());
            if (agentId != null && !agentId.equals(Json.str(mandate, "agentId"))) {
                s2.fail("Mandate was issued to a different agent");
                d.reasons.add("Mandate not issued to this agent");
                hardDecline = true;
            }
            if (Json.num(mandate, "expiresAt", 0) < now) {
                s2.fail("Mandate expired");
                d.reasons.add("Mandate expired");
                hardDecline = true;
            }
        }

        // ---- 3. Product and price (knowledge graph) ----
        Step s3 = new Step("product", "Check product and price");
        d.steps.add(s3);
        String intent = String.valueOf(Json.str(mandate, "intent")).toLowerCase(Locale.ROOT);
        Set<String> allowedCats = new HashSet<>();
        for (Object c : Json.list(mandate, "categories")) allowedCats.add(String.valueOf(c));
        double subtotal = 0;
        boolean scarceInOrder = false;
        int scarceQty = 0;
        List<Object> items = Json.list(req, "items");
        if (items.isEmpty()) {
            s3.fail("Order has no items");
            hardDecline = true;
        }
        for (Object o : items) {
            @SuppressWarnings("unchecked") Map<String, Object> it = (Map<String, Object>) o;
            String sku = Json.str(it, "sku"), size = Json.str(it, "size");
            int qty = (int) Json.num(it, "qty", 1);
            double quoted = Json.num(it, "quotedPrice", -1);
            Product prod = Data.product(sku);
            if (prod == null) {
                s3.fail(sku + " does not exist in the catalogue");
                d.reasons.add("Unknown product " + sku);
                hardDecline = true;
                continue;
            }
            if (qty < 1) {
                s3.fail(prod.name() + ": quantity must be at least 1");
                hardDecline = true;
                continue;
            }
            if (!allowedCats.isEmpty() && !allowedCats.contains(prod.category())) {
                s2.fail("Category '" + prod.category() + "' is outside the mandate");
                d.reasons.add("Category not covered by mandate");
                hardDecline = true;
            }
            Integer stock = prod.stock().get(size);
            if (stock == null) {
                s3.fail(prod.name() + ": size '" + size + "' does not exist");
                d.reasons.add("Invalid size");
                hardDecline = true;
            } else if (stock < qty) {
                s3.fail(prod.name() + " size " + size + ": only " + stock + " in stock");
                d.reasons.add("Out of stock");
                hardDecline = true;
                suggestSubstitutes(prod, null, d);
            } else s3.pass(prod.name() + " size " + size + ": in stock (" + stock + ")");

            // price check against the graph
            double unit = prod.price();
            if (quoted >= 0 && quoted < unit * (1 - p.priceTolerance)) {
                s3.fail(String.format(Locale.ROOT, "%s quoted at $%.2f; catalogue price is $%.2f", prod.name(), quoted, unit));
                d.reasons.add("Price below catalogue (manipulation or stale price)");
                d.contributions.add(new Contribution("graph", "Quoted price below catalogue", 250));
                hardDecline = true;
            } else if (quoted > unit * (1 + p.priceTolerance)) {
                s3.warn(String.format(Locale.ROOT, "%s quoted at $%.2f; charging catalogue price $%.2f", prod.name(), quoted, unit));
                d.changes.add(String.format(Locale.ROOT, "Charge catalogue price $%.2f for %s", unit, prod.sku()));
            } else s3.pass(String.format(Locale.ROOT, "Price $%.2f matches the catalogue", unit));

            // intent check against attributes
            for (Map.Entry<String, String> e : INTENT_ATTRIBUTES.entrySet()) {
                if (!intent.contains(e.getKey())) continue;
                Object v = prod.attributes().get(e.getValue());
                if (Boolean.TRUE.equals(v)) {
                    String src = prod.claims().isEmpty() ? "" : " (evidence: " + prod.claims().get(0).source() + ")";
                    s3.pass("Request says '" + e.getKey() + "': " + prod.sku() + " matches" + src);
                } else {
                    s3.warn("Request says '" + e.getKey() + "' but " + prod.name() + " is not");
                    d.reasons.add("Product does not match what the customer asked for");
                    d.contributions.add(new Contribution("graph", "Product doesn't match request", 150));
                    needsConfirmation = true;
                    suggestSubstitutes(prod, e.getValue(), d);
                }
                break;
            }
            if (intent.contains("iphone 16") && !"iPhone 16".equals(prod.attributes().get("compatibleWith"))
                    && prod.category().equals("accessories")) {
                s3.warn(prod.name() + " is not compatible with iPhone 16");
                d.contributions.add(new Contribution("graph", "Compatibility mismatch", 150));
                needsConfirmation = true;
            }

            if (prod.scarce()) { scarceInOrder = true; scarceQty += qty; }
            int chargedQty = qty;
            if (prod.scarce() && qty > p.maxScarceQty) {
                chargedQty = p.maxScarceQty;
                d.changes.add("Limit " + prod.sku() + " to " + p.maxScarceQty + " unit(s) on the agent channel");
            }
            subtotal += unit * chargedQty;
            d.lines.add(Json.map("sku", prod.sku(), "name", prod.name(), "size", size, "qty", chargedQty,
                    "requestedQty", qty, "unitPrice", unit));
        }

        // promotions
        List<String> promos = new ArrayList<>();
        for (Object o : Json.list(req, "promoCodes")) promos.add(String.valueOf(o));
        List<String> applied = new ArrayList<>();
        for (String code : promos) {
            if (!Data.PROMOS.containsKey(code)) {
                s3.warn("Promo code " + code + " is not valid");
                d.contributions.add(new Contribution("order", "Invalid promo code tried", 60));
            } else if (applied.size() < p.maxPromoCodes) applied.add(code);
        }
        if (promos.size() > p.maxPromoCodes) {
            d.contributions.add(new Contribution("order", "Promotion stacking (" + promos.size() + " codes)", 120));
            d.changes.add("Keep " + p.maxPromoCodes + " promo code(s), drop " + (promos.size() - applied.size()));
        }
        double discount = 0;
        for (String c : applied) discount = Math.max(discount, Data.PROMOS.get(c));
        d.total = Math.round(subtotal * (1 - discount) * 100) / 100.0;
        if (!applied.isEmpty()) s3.pass("Promotion applied: " + String.join(", ", applied));

        // mandate spend cap (needs the priced total)
        double cap = Json.num(mandate, "maxAmount", 0);
        if (customer != null) {
            if (d.total > cap) {
                s2.fail(String.format(Locale.ROOT, "Order total $%.2f exceeds the mandate cap of $%.2f", d.total, cap));
                d.reasons.add("Over the customer's spend limit");
                hardDecline = true;
            } else s2.pass(String.format(Locale.ROOT, "Total $%.2f within the $%.2f cap", d.total, cap));
        }

        // ---- 4. Risk score ----
        Step s4 = new Step("risk", "Score the risk");
        d.steps.add(s4);
        if (customer != null) {
            if (customer.accountAgeDays() < 7)
                d.contributions.add(new Contribution("customer", "New account (" + customer.accountAgeDays() + " days)", 120));
            if (customer.fraudRingLink())
                d.contributions.add(new Contribution("customer", "Linked to a known fraud ring", 350));
            if (customer.returnRate() > 0.3)
                d.contributions.add(new Contribution("customer", "High return rate (" + Math.round(customer.returnRate() * 100) + "%)", 80));
            if (customer.freightForwarder())
                d.contributions.add(new Contribution("delivery", "Ships to a freight forwarder", 150));
        }
        if (d.total > 1000) d.contributions.add(new Contribution("order", "High basket value", 60));
        if (scarceInOrder) d.contributions.add(new Contribution("order", "Scarce, resale-prone item", 100));
        else if (d.lines.stream().anyMatch(l -> {
            Product pr = Data.product((String) l.get("sku"));
            return pr != null && pr.resaleRisk().equals("medium");
        })) d.contributions.add(new Contribution("order", "Resale-prone item", 30));

        // velocity
        while (!recent.isEmpty() && now - recent.peekFirst().at() > 10 * 60_000) recent.pollFirst();
        long perMinute = recent.stream().filter(r -> r.agentId().equals(String.valueOf(agentId))
                && String.valueOf(r.customerId()).equals(String.valueOf(customerId)) && now - r.at() <= 60_000).count();
        if (perMinute >= p.velocityLimitPerMinute)
            d.contributions.add(new Contribution("speed", perMinute + " orders from this agent for this customer in the last minute", 350));
        String address = customer != null ? customer.address() : "";
        Set<String> sharing = new HashSet<>();
        for (Seen r : recent) if (r.address().equals(address) && r.customerId() != null) sharing.add(r.customerId());
        if (customerId != null) sharing.add(customerId);
        if (sharing.size() >= 3)
            d.contributions.add(new Contribution("speed", sharing.size() + " accounts using one address in 10 minutes", 150));
        recent.addLast(new Seen(String.valueOf(agentId), customerId, address, now));

        d.score = Math.min(1000, d.contributions.stream().mapToInt(Contribution::points).sum());
        if (d.contributions.isEmpty()) s4.pass("No risk signals");
        for (Contribution c : d.contributions) s4.findings.add("+" + c.points() + "  " + c.label());
        if (d.score >= p.declineAbove) s4.fail("Score " + d.score + " (decline above " + p.declineAbove + ")");
        else if (d.score >= p.approveBelow) s4.warn("Score " + d.score + " (review band " + p.approveBelow + "–" + p.declineAbove + ")");
        else s4.pass("Score " + d.score + " (approve below " + p.approveBelow + ")");

        // ---- 5. Policy decision ----
        Step s5 = new Step("policy", "Apply policy");
        d.steps.add(s5);
        if (scarceInOrder && p.requireVerifiedForScarce && !agentVerified) {
            s5.fail("Policy: scarce items need a verified agent");
            d.reasons.add("Unverified agent buying a scarce item");
            hardDecline = true;
        }
        if (scarceQty > p.maxScarceQty) s5.warn("Policy: max " + p.maxScarceQty + " scarce unit(s) per agent order");
        if (promos.size() > p.maxPromoCodes) s5.warn("Policy: max " + p.maxPromoCodes + " promo code(s) per agent order");
        s5.pass("Agent-channel return window: " + p.returnWindowDays + " days");

        if (hardDecline || d.score >= p.declineAbove) {
            d.outcome = Outcome.DECLINE;
            if (!hardDecline) d.reasons.add("Risk score " + d.score + " is above the decline threshold");
            s5.fail("Decision: DECLINE");
        } else if (d.score >= p.approveBelow || needsConfirmation) {
            d.outcome = Outcome.STEP_UP;
            d.reasons.add(d.score >= p.approveBelow ? "Risk score " + d.score + " is in the review band"
                    : "Customer should confirm the product before purchase");
            d.stepUp = Json.map("method", "Ask the customer to confirm with a passkey on their phone",
                    "challengeId", "chl_" + d.id.substring(4));
            s5.warn("Decision: STEP-UP (customer confirmation)");
        } else if (!d.changes.isEmpty()) {
            d.outcome = Outcome.APPROVE_WITH_CHANGES;
            s5.warn("Decision: APPROVE WITH CHANGES");
        } else {
            d.outcome = Outcome.APPROVE;
            s5.pass("Decision: APPROVE");
        }

        // ---- 6. Audit ----
        Step s6 = new Step("audit", "Log and learn");
        d.steps.add(s6);
        s6.pass("Logged as " + d.id + " with " + d.steps.size() + " checks and " + d.contributions.size() + " risk signals");
        s6.pass("Outcome feeds model retraining (chargebacks, returns, confirmed fraud)");
        audit.addFirst(d);
        while (audit.size() > AUDIT_LIMIT) audit.removeLast();
        return d;
    }

    private void suggestSubstitutes(Product prod, String requiredAttr, Decision d) {
        for (Data.Relation r : prod.relations()) {
            if (!r.type().equals("substitute")) continue;
            Product sub = Data.product(r.sku());
            if (sub == null) continue;
            boolean inStock = sub.stock().values().stream().anyMatch(q -> q > 0);
            boolean fits = requiredAttr == null || Boolean.TRUE.equals(sub.attributes().get(requiredAttr));
            if (inStock && fits && d.suggestions.stream().noneMatch(s -> sub.sku().equals(s.get("sku"))))
                d.suggestions.add(Json.map("sku", sub.sku(), "name", sub.name(), "price", sub.price(),
                        "why", requiredAttr == null ? "In-stock substitute from the knowledge graph"
                                : "Substitute that matches '" + requiredAttr + "'"));
        }
    }

    // =====================================================================
    /** Customer answers a step-up challenge. */
    public synchronized Decision resolveStepUp(String id, boolean confirmed) {
        Decision d = find(id);
        if (d == null || d.outcome != Outcome.STEP_UP || d.resolution != null) return d;
        d.resolution = confirmed ? "Customer confirmed: approved" : "Customer rejected: declined";
        d.outcome = confirmed ? Outcome.APPROVE : Outcome.DECLINE;
        d.steps.get(5).findings.add("Step-up answered: " + (confirmed ? "confirmed by customer" : "rejected by customer"));
        return d;
    }

    public synchronized Decision find(String id) {
        return audit.stream().filter(x -> x.id.equals(id)).findFirst().orElse(null);
    }

    public synchronized List<Map<String, Object>> auditSummary(int limit) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Decision d : audit) {
            if (out.size() >= limit) break;
            out.add(Json.map("id", d.id, "at", d.at, "outcome", d.outcome.name(), "score", d.score,
                    "agentName", d.agentName, "customerName", d.customerName, "total", d.total,
                    "scenario", d.scenario, "reason", d.reasons.isEmpty() ? null : d.reasons.get(0),
                    "resolution", d.resolution));
        }
        return out;
    }

    public synchronized Map<String, Object> stats() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Outcome o : Outcome.values()) counts.put(o.name(), 0);
        double blocked = 0, approved = 0;
        for (Decision d : audit) {
            counts.merge(d.outcome.name(), 1, Integer::sum);
            if (d.outcome == Outcome.DECLINE) blocked += d.total;
            if (d.outcome == Outcome.APPROVE || d.outcome == Outcome.APPROVE_WITH_CHANGES) approved += d.total;
        }
        return Json.map("total", audit.size(), "counts", counts,
                "valueBlocked", Math.round(blocked * 100) / 100.0, "valueApproved", Math.round(approved * 100) / 100.0);
    }

    public synchronized void reset() {
        audit.clear();
        recent.clear();
    }
}
