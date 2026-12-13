package com.wissen.trust;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Builds realistic agent orders for each demo scenario, signed the way a real agent and customer would sign them. */
public final class Simulator {
    private Simulator() {}

    public record Scenario(String id, String title, String description, String expected) implements Json.JsonWritable {
        public Object toJson() { return Json.map("id", id, "title", title, "description", description, "expected", expected); }
    }

    public static final List<Scenario> SCENARIOS = List.of(
            new Scenario("happy", "Legit purchase",
                    "ChatGPT buys Priya a waterproof jacket, size M, under her $150 limit", "APPROVE"),
            new Scenario("wrong_product", "Agent picks the wrong product",
                    "Customer asked for a waterproof jacket; the agent picked a fleece", "STEP_UP"),
            new Scenario("promo_stacking", "Promotion stacking",
                    "Gemini tries three promo codes on one order", "APPROVE_WITH_CHANGES"),
            new Scenario("over_mandate", "Over the spend limit",
                    "Agent tries to buy $249 headphones on a $150 mandate", "DECLINE"),
            new Scenario("impersonation", "Impersonated agent",
                    "A bot claims to be ChatGPT but can't produce ChatGPT's signature", "DECLINE"),
            new Scenario("unregistered_scarce", "Unknown bot on limited sneakers",
                    "An unregistered bot tries to buy 4 pairs of a limited release", "DECLINE"),
            new Scenario("price_tamper", "Price manipulation",
                    "Agent quotes $9 for a $139 jacket", "DECLINE"),
            new Scenario("fraud_ring", "Fraud ring and freight forwarder",
                    "Account linked to a fraud ring, shipping to a forwarder", "DECLINE"),
            new Scenario("new_account", "New account, provisional agent",
                    "DealHunter Bot buys headphones for a 3-day-old account", "STEP_UP"),
            new Scenario("out_of_stock", "Out of stock, substitute offered",
                    "Agent orders almond milk that's out of stock; the graph suggests oat milk", "DECLINE"),
            new Scenario("velocity", "Velocity attack (burst of 15)",
                    "DealHunter Bot fires 15 orders in seconds", "Later orders decline"));

    private static final Random RND = new Random();

    private static final String[] VERIFIED = {"agt_chatgpt", "agt_gemini", "agt_perplexity"};
    private static final String[] GOOD_CUSTOMERS = {"c_1001", "c_1004"};

    private static String pick(String[] a) { return a[RND.nextInt(a.length)]; }

    public static List<Map<String, Object>> build(String scenario, long now) { return build(scenario, now, false); }

    /** vary = spread live traffic across agents and customers, as real traffic would be. */
    public static List<Map<String, Object>> build(String scenario, long now, boolean vary) {
        List<Map<String, Object>> out = new ArrayList<>();
        switch (scenario) {
            case "happy" -> out.add(order(vary ? pick(VERIFIED) : "agt_chatgpt", vary ? pick(GOOD_CUSTOMERS) : "c_1001", 150, List.of("apparel"), "waterproof jacket",
                    item("JKT-100", "M", 1, 139), List.of(), now, true));
            case "wrong_product" -> out.add(order("agt_perplexity", "c_1004", 150, List.of("apparel"), "waterproof jacket for hiking",
                    item("JKT-210", "M", 1, 89), List.of(), now, true));
            case "promo_stacking" -> out.add(order("agt_gemini", "c_1001", 300, List.of("electronics"), "noise-cancelling headphones",
                    item("HDP-300", "One size", 1, 249), List.of("WELCOME10", "SPRING15", "AGENT5"), now, true));
            case "over_mandate" -> out.add(order("agt_chatgpt", "c_1004", 150, List.of("electronics"), "wireless headphones",
                    item("HDP-300", "One size", 1, 249), List.of(), now, true));
            case "impersonation" -> {
                Map<String, Object> o = order("agt_chatgpt", "c_1001", 500, List.of("electronics"), "headphones",
                        item("HDP-300", "One size", 1, 249), List.of(), now, true);
                o.put("agentSignature", Signer.hmac("stolen_or_guessed_key", Signer.agentPayload(o)));
                out.add(o);
            }
            case "unregistered_scarce" -> {
                Map<String, Object> o = order("agt_sneakerbot_x", "c_1002", 1000, List.of("footwear"), "limited sneakers",
                        item("SNK-500", "10", 4, 220), List.of(), now, false);
                Map<String, Object> m = Json.obj(o, "mandate");
                m.put("signature", Signer.hmac(Data.customer("c_1002").secret(), Signer.mandatePayload(m)));
                o.put("agentSignature", "unsigned");
                out.add(o);
            }
            case "price_tamper" -> out.add(order("agt_gemini", "c_1001", 150, List.of("apparel"), "waterproof jacket",
                    item("JKT-100", "S", 1, 9), List.of(), now, true));
            case "fraud_ring" -> out.add(order("agt_perplexity", "c_1003", 600, List.of("electronics", "accessories"),
                    "headphones and an iPhone 16 case", itemList(item("HDP-300", "One size", 2, 249), item("CSE-016", "One size", 1, 29)),
                    List.of("AGENT5"), now, true));
            case "new_account" -> out.add(order("agt_dealhunter", "c_1002", 300, List.of("electronics"), "wireless headphones",
                    item("HDP-300", "One size", 1, 249), List.of(), now, true));
            case "out_of_stock" -> out.add(order("agt_chatgpt", "c_1001", 50, List.of("grocery"), "vegan milk, my usual",
                    item("GRC-ALM", "One size", 1, 21), List.of(), now, true));
            case "velocity" -> {
                for (int i = 0; i < 15; i++)
                    out.add(order("agt_dealhunter", "c_1004", 100, List.of("accessories"), "iPhone 16 case",
                            item("CSE-016", "One size", 1, 29), List.of(), now + i, true));
            }
            case "random" -> {
                String pickScenario = randomScenario();
                out.addAll(build(pickScenario, now, true));
                for (Map<String, Object> o : out) o.put("scenario", pickScenario);
                return out;
            }
            default -> throw new IllegalArgumentException("Unknown scenario: " + scenario);
        }
        for (Map<String, Object> o : out) o.put("scenario", scenario);
        return out;
    }

    /** Live traffic mix: mostly good orders, some risky ones. */
    private static String randomScenario() {
        int r = RND.nextInt(100);
        if (r < 45) return "happy";
        if (r < 55) return "promo_stacking";
        if (r < 63) return "wrong_product";
        if (r < 70) return "new_account";
        if (r < 76) return "over_mandate";
        if (r < 82) return "out_of_stock";
        if (r < 87) return "impersonation";
        if (r < 92) return "price_tamper";
        if (r < 96) return "fraud_ring";
        return "unregistered_scarce";
    }

    /** Custom order from the UI's order builder: signed legitimately unless the user asks to forge it. */
    public static Map<String, Object> custom(Map<String, Object> f, long now) {
        String agentId = Json.str(f, "agentId");
        String customerId = Json.str(f, "customerId");
        List<String> promos = new ArrayList<>();
        String promoText = Json.str(f, "promoCodes");
        if (promoText != null) for (String s : promoText.split("[,\\s]+")) if (!s.isBlank()) promos.add(s.trim().toUpperCase());
        String sku = Json.str(f, "sku");
        Data.Product prod = Data.product(sku);
        List<String> cats = new ArrayList<>();
        String catText = Json.str(f, "categories");
        if (catText != null && !catText.isBlank()) {
            for (String s : catText.split("[,\\s]+")) if (!s.isBlank()) cats.add(s.trim());
        } else if (prod != null) cats.add(prod.category());
        Map<String, Object> o = order(agentId, customerId, Json.num(f, "maxAmount", 150), cats,
                Json.str(f, "intent"), item(sku, Json.str(f, "size"), (int) Json.num(f, "qty", 1),
                        Json.num(f, "quotedPrice", prod != null ? prod.price() : 0)), promos, now, false);
        Data.Agent a = Data.agent(agentId);
        Data.Customer c = Data.customer(customerId);
        boolean forge = Json.bool(f, "forgeSignature", false);
        Signer.signOrder(o, a != null && !forge ? a.secret() : null, c != null ? c.secret() : null);
        if (a == null || forge) o.put("agentSignature", Signer.hmac("forged", Signer.agentPayload(o)));
        o.put("scenario", "custom");
        return o;
    }

    // ---------- builders ----------
    private static Map<String, Object> item(String sku, String size, int qty, double price) {
        return Json.map("sku", sku, "size", size, "qty", qty, "quotedPrice", price);
    }

    @SafeVarargs
    private static List<Map<String, Object>> itemList(Map<String, Object>... items) { return List.of(items); }

    private static Map<String, Object> order(String agentId, String customerId, double maxAmount, List<String> categories,
                                             String intent, Object items, List<String> promos, long now, boolean sign) {
        Map<String, Object> mandate = new LinkedHashMap<>();
        mandate.put("customerId", customerId);
        mandate.put("agentId", agentId);
        mandate.put("maxAmount", maxAmount);
        mandate.put("categories", new ArrayList<>(categories));
        mandate.put("intent", intent);
        mandate.put("expiresAt", now + 24 * 3600_000L);
        Map<String, Object> o = new LinkedHashMap<>();
        o.put("agentId", agentId);
        o.put("timestamp", now);
        o.put("mandate", mandate);
        @SuppressWarnings("unchecked")
        List<Object> list = items instanceof List ? new ArrayList<>((List<Object>) items) : new ArrayList<>(List.of(items));
        o.put("items", list);
        o.put("promoCodes", new ArrayList<>(promos));
        if (sign) {
            Data.Agent a = Data.agent(agentId);
            Data.Customer c = Data.customer(customerId);
            Signer.signOrder(o, a == null ? null : a.secret(), c == null ? null : c.secret());
        }
        return o;
    }
}
