package com.wissen.trust;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Dependency-free tests: run with ./test.sh. Exits non-zero on any failure. */
public final class EngineTest {
    private static int passed, failed;

    public static void main(String[] args) {
        scenarioOutcomes();
        velocityBurstDeclinesLaterOrders();
        tamperedOrderAfterSigningIsRejected();
        stepUpConfirmation();
        policyThresholdsChangeDecisions();
        outOfStockSuggestsSubstitute();
        promoStackingKeepsOneCode();
        jsonRoundTrip();
        System.out.printf("%n%d passed, %d failed%n", passed, failed);
        if (failed > 0) System.exit(1);
    }

    static TrustEngine fresh() { return new TrustEngine(new Policy()); }

    static TrustEngine.Decision runOne(TrustEngine e, String scenario) {
        long now = System.currentTimeMillis();
        List<Map<String, Object>> orders = Simulator.build(scenario, now);
        return e.evaluate(orders.get(0), now);
    }

    static void scenarioOutcomes() {
        for (Simulator.Scenario s : Simulator.SCENARIOS) {
            if (s.id().equals("velocity")) continue;
            TrustEngine.Decision d = runOne(fresh(), s.id());
            check("scenario " + s.id() + " → " + s.expected(), d.outcome.name().equals(s.expected()),
                    "got " + d.outcome + " score " + d.score + " reasons " + d.reasons);
        }
    }

    static void velocityBurstDeclinesLaterOrders() {
        TrustEngine e = fresh();
        long now = System.currentTimeMillis();
        List<String> outcomes = new ArrayList<>();
        for (Map<String, Object> o : Simulator.build("velocity", now)) outcomes.add(e.evaluate(o, now).outcome.name());
        check("velocity: first order is not declined", !outcomes.get(0).equals("DECLINE"), outcomes.toString());
        check("velocity: last order is declined", outcomes.get(outcomes.size() - 1).equals("DECLINE"), outcomes.toString());
    }

    @SuppressWarnings("unchecked")
    static void tamperedOrderAfterSigningIsRejected() {
        long now = System.currentTimeMillis();
        Map<String, Object> o = Simulator.build("happy", now).get(0);
        ((Map<String, Object>) ((List<Object>) o.get("items")).get(0)).put("qty", 5L); // change after signing
        TrustEngine.Decision d = fresh().evaluate(o, now);
        check("tampered order is declined", d.outcome == TrustEngine.Outcome.DECLINE, d.reasons.toString());
        check("tampered order fails identity", d.steps.get(0).status == TrustEngine.Status.FAIL, d.steps.get(0).findings.toString());
    }

    static void stepUpConfirmation() {
        TrustEngine e = fresh();
        TrustEngine.Decision d = runOne(e, "new_account");
        check("new_account needs step-up", d.outcome == TrustEngine.Outcome.STEP_UP, d.outcome.name());
        e.resolveStepUp(d.id, true);
        check("confirmed step-up becomes APPROVE", e.find(d.id).outcome == TrustEngine.Outcome.APPROVE, e.find(d.id).outcome.name());
        TrustEngine.Decision d2 = runOne(e, "new_account");
        e.resolveStepUp(d2.id, false);
        check("rejected step-up becomes DECLINE", e.find(d2.id).outcome == TrustEngine.Outcome.DECLINE, e.find(d2.id).outcome.name());
    }

    static void policyThresholdsChangeDecisions() {
        TrustEngine e = fresh();
        e.policy().update(Map.of("declineAbove", 400L));
        TrustEngine.Decision d = runOne(e, "new_account");
        check("stricter policy declines new_account (score " + d.score + ")", d.outcome == TrustEngine.Outcome.DECLINE, d.outcome.name());
    }

    static void outOfStockSuggestsSubstitute() {
        TrustEngine.Decision d = runOne(fresh(), "out_of_stock");
        check("out of stock suggests GRC-OAT", d.suggestions.stream().anyMatch(s -> "GRC-OAT".equals(s.get("sku"))), d.suggestions.toString());
    }

    static void promoStackingKeepsOneCode() {
        TrustEngine.Decision d = runOne(fresh(), "promo_stacking");
        check("promo stacking keeps only the first valid code (10%)", Math.abs(d.total - 224.10) < 0.01, "total " + d.total);
    }

    static void jsonRoundTrip() {
        String s = "{\"a\":[1,2.5,\"x\\\"y\"],\"b\":{\"c\":true,\"d\":null}}";
        check("JSON round trip", Json.write(Json.parse(s)).equals(s), Json.write(Json.parse(s)));
    }

    static void check(String name, boolean ok, String detail) {
        if (ok) { passed++; System.out.println("  PASS  " + name); }
        else { failed++; System.out.println("  FAIL  " + name + "  (" + detail + ")"); }
    }
}
