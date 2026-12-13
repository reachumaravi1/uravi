package com.wissen.trust;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * HMAC-SHA256 signatures standing in for the real agent-identity and mandate protocols
 * (signed agent requests, customer-signed mandates). Same idea, simpler keys.
 */
public final class Signer {
    private Signer() {}

    public static String hmac(String secret, String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    /** Constant-time comparison. */
    public static boolean matches(String expected, String given) {
        if (expected == null || given == null) return false;
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), given.getBytes(StandardCharsets.UTF_8));
    }

    /** What the agent signs: who it is, when, for whom, and exactly what it is buying. */
    public static String agentPayload(Map<String, Object> order) {
        StringBuilder sb = new StringBuilder();
        sb.append(Json.str(order, "agentId")).append('|')
          .append((long) Json.num(order, "timestamp", 0)).append('|')
          .append(Json.str(Json.obj(order, "mandate"), "customerId")).append('|');
        for (Object o : Json.list(order, "items")) {
            @SuppressWarnings("unchecked") Map<String, Object> it = (Map<String, Object>) o;
            sb.append(Json.str(it, "sku")).append(':').append(Json.str(it, "size")).append(':')
              .append((long) Json.num(it, "qty", 0)).append(':')
              .append(String.format(Locale.ROOT, "%.2f", Json.num(it, "quotedPrice", 0))).append(';');
        }
        sb.append('|');
        for (Object p : Json.list(order, "promoCodes")) sb.append(p).append(',');
        return sb.toString();
    }

    /** What the customer signs when delegating to an agent: spend cap, categories, intent, expiry. */
    public static String mandatePayload(Map<String, Object> mandate) {
        List<String> cats = new ArrayList<>();
        for (Object c : Json.list(mandate, "categories")) cats.add(String.valueOf(c));
        cats.sort(String::compareTo);
        return Json.str(mandate, "customerId") + '|' + Json.str(mandate, "agentId") + '|'
                + String.format(Locale.ROOT, "%.2f", Json.num(mandate, "maxAmount", 0)) + '|'
                + String.join(",", cats) + '|' + Json.str(mandate, "intent") + '|'
                + (long) Json.num(mandate, "expiresAt", 0);
    }

    /** Signs an order in place, as a legitimate agent (and its customer) would. */
    public static void signOrder(Map<String, Object> order, String agentSecret, String customerSecret) {
        Map<String, Object> mandate = Json.obj(order, "mandate");
        if (customerSecret != null) mandate.put("signature", hmac(customerSecret, mandatePayload(mandate)));
        if (agentSecret != null) order.put("agentSignature", hmac(agentSecret, agentPayload(order)));
    }
}
