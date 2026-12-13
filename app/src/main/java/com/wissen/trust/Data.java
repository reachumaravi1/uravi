package com.wissen.trust;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Fictional sample data for the POC: agent registry, customers, product knowledge graph, promos. */
public final class Data {
    private Data() {}

    public record Agent(String id, String name, String platform, String protocol, String status,
                        int registeredDays, int goodOrders, int badOrders, String secret) implements Json.JsonWritable {
        public double badRate() {
            int total = goodOrders + badOrders;
            return total == 0 ? 0 : (double) badOrders / total;
        }

        public Object toJson() { // never expose the secret
            return Json.map("id", id, "name", name, "platform", platform, "protocol", protocol, "status", status,
                    "registeredDays", registeredDays, "goodOrders", goodOrders, "badOrders", badOrders,
                    "badRate", Math.round(badRate() * 10000) / 100.0);
        }
    }

    public record Customer(String id, String name, int accountAgeDays, double returnRate, boolean fraudRingLink,
                           String secret, String address, boolean freightForwarder) implements Json.JsonWritable {
        public Object toJson() {
            return Json.map("id", id, "name", name, "accountAgeDays", accountAgeDays, "returnRate", returnRate,
                    "fraudRingLink", fraudRingLink, "address", address, "freightForwarder", freightForwarder);
        }
    }

    public record Claim(String claim, String source) implements Json.JsonWritable {
        public Object toJson() { return Json.map("claim", claim, "source", source); }
    }

    public record Relation(String type, String sku) implements Json.JsonWritable {
        public Object toJson() { return Json.map("type", type, "sku", sku); }
    }

    public record Product(String sku, String name, String brand, String category, double price,
                          Map<String, Integer> stock, boolean scarce, String resaleRisk,
                          Map<String, Object> attributes, List<Claim> claims, List<Relation> relations)
            implements Json.JsonWritable {
        public Object toJson() {
            return Json.map("sku", sku, "name", name, "brand", brand, "category", category, "price", price,
                    "stock", stock, "scarce", scarce, "resaleRisk", resaleRisk, "attributes", attributes,
                    "claims", claims, "relations", relations);
        }

        /** schema.org Product JSON-LD: the agent-readable form the graph publishes. */
        public Object toJsonLd() {
            List<Object> props = new ArrayList<>();
            attributes.forEach((k, v) -> props.add(Json.map("@type", "PropertyValue", "name", k, "value", v)));
            int total = stock.values().stream().mapToInt(Integer::intValue).sum();
            return Json.map("@context", "https://schema.org", "@type", "Product", "sku", sku, "name", name,
                    "brand", Json.map("@type", "Brand", "name", brand), "category", category,
                    "additionalProperty", props,
                    "offers", Json.map("@type", "Offer", "price", price, "priceCurrency", "USD",
                            "availability", total > 0 ? "https://schema.org/InStock" : "https://schema.org/OutOfStock"));
        }
    }

    @SafeVarargs
    private static <V> Map<String, V> m(Object... kv) {
        Map<String, V> out = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            @SuppressWarnings("unchecked") V v = (V) kv[i + 1];
            out.put((String) kv[i], v);
        }
        return out;
    }

    public static final List<Agent> AGENTS = List.of(
            new Agent("agt_chatgpt", "ChatGPT Shopping", "OpenAI", "Agentic Commerce Protocol", "verified", 420, 18250, 41, "sk_chatgpt_demo"),
            new Agent("agt_gemini", "Gemini Shopping", "Google", "Agent Payments Protocol (AP2)", "verified", 310, 9120, 30, "sk_gemini_demo"),
            new Agent("agt_perplexity", "Perplexity Buy", "Perplexity", "Visa Trusted Agent Protocol", "verified", 190, 4210, 22, "sk_perplexity_demo"),
            new Agent("agt_dealhunter", "DealHunter Bot", "Unknown startup", "Web Bot Auth", "provisional", 12, 40, 9, "sk_dealhunter_demo"));

    public static final List<Customer> CUSTOMERS = List.of(
            new Customer("c_1001", "Priya S.", 1500, 0.05, false, "cust_1001_key", "12 Elm St, Austin TX", false),
            new Customer("c_1002", "Jordan M.", 3, 0.0, false, "cust_1002_key", "88 Pine Ave, Denver CO", false),
            new Customer("c_1003", "Alex R.", 40, 0.42, true, "cust_1003_key", "Unit 4, 900 Harbor Rd, Miami FL", true),
            new Customer("c_1004", "Sam K.", 820, 0.12, false, "cust_1004_key", "5 Lake Dr, Chicago IL", false));

    public static final List<Product> PRODUCTS = List.of(
            new Product("JKT-100", "Storm Shell Waterproof Jacket", "Brand-X", "apparel", 139,
                    m("S", 12, "M", 8, "L", 0), false, "low",
                    m("waterproof", true, "waterproofRatingMm", 10000, "breathable", true, "colour", "navy"),
                    List.of(new Claim("Waterproof to 10,000 mm", "Lab test report LT-2291 (2026)"),
                            new Claim("PFC-free coating", "Supplier certificate SC-88")),
                    List.of(new Relation("substitute", "JKT-210"), new Relation("bundle", "CSE-016"))),
            new Product("JKT-210", "Trail Fleece Jacket", "Brand-X", "apparel", 89,
                    m("S", 5, "M", 14, "L", 9), false, "low",
                    m("waterproof", false, "breathable", true, "colour", "olive"),
                    List.of(new Claim("Recycled polyester fleece", "Supplier certificate SC-91")),
                    List.of(new Relation("substitute", "JKT-100"))),
            new Product("SNK-500", "AirPulse Retro (limited release)", "Stride", "footwear", 220,
                    m("9", 6, "10", 4, "11", 2), true, "high",
                    m("limitedEdition", true, "colour", "white/red"),
                    List.of(new Claim("Authentic limited edition", "Brand allocation record AL-552")),
                    List.of()),
            new Product("HDP-300", "QuietMax Noise-Cancelling Headphones", "Sonix", "electronics", 249,
                    m("One size", 40), false, "medium",
                    m("noiseCancelling", true, "wireless", true, "batteryHours", 30),
                    List.of(new Claim("30-hour battery", "Manufacturer spec sheet MS-3001")),
                    List.of(new Relation("bundle", "CSE-016"))),
            new Product("CSE-016", "Slim Case for iPhone 16", "Guardline", "accessories", 29,
                    m("One size", 120), false, "low",
                    m("compatibleWith", "iPhone 16", "dropProtectionM", 2),
                    List.of(new Claim("Drop protection up to 2 m", "Drop test DT-77")),
                    List.of()),
            new Product("GRC-OAT", "Organic Oat Milk 1L (6-pack)", "Fieldgood", "grocery", 18,
                    m("One size", 300), false, "low",
                    m("organic", true, "vegan", true, "glutenFree", false),
                    List.of(new Claim("Certified organic", "USDA Organic certificate 44-1932")),
                    List.of(new Relation("substitute", "GRC-ALM"))),
            new Product("GRC-ALM", "Unsweetened Almond Milk 1L (6-pack)", "Fieldgood", "grocery", 21,
                    m("One size", 0), false, "low",
                    m("organic", false, "vegan", true, "glutenFree", true),
                    List.of(new Claim("Gluten-free", "GFCO certificate GF-2210")),
                    List.of(new Relation("substitute", "GRC-OAT"))));

    /** Valid promo codes and their discount. */
    public static final Map<String, Double> PROMOS = Map.of("WELCOME10", 0.10, "AGENT5", 0.05, "SPRING15", 0.15);

    public static Agent agent(String id) {
        return AGENTS.stream().filter(a -> a.id().equals(id)).findFirst().orElse(null);
    }

    public static Customer customer(String id) {
        return CUSTOMERS.stream().filter(c -> c.id().equals(id)).findFirst().orElse(null);
    }

    public static Product product(String sku) {
        return PRODUCTS.stream().filter(p -> p.sku().equals(sku)).findFirst().orElse(null);
    }
}
