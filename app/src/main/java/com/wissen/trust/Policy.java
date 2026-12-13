package com.wissen.trust;

import java.util.Map;

/** Retailer-editable agent-channel policy. Mutable so the UI can tune it live. */
public final class Policy implements Json.JsonWritable {
    public int approveBelow = 200;          // risk score under this → approve
    public int declineAbove = 600;          // risk score over this → decline
    public int maxPromoCodes = 1;           // promo codes allowed per agent order
    public int maxScarceQty = 1;            // units of a scarce item per order
    public boolean requireVerifiedForScarce = true;
    public int velocityLimitPerMinute = 10; // orders per agent and customer per minute before velocity risk
    public double priceTolerance = 0.01;    // allowed gap between quoted and catalogue price
    public int returnWindowDays = 14;       // agent-channel return window

    public synchronized void update(Map<String, Object> m) {
        approveBelow = (int) clamp(Json.num(m, "approveBelow", approveBelow), 0, 1000);
        declineAbove = (int) clamp(Json.num(m, "declineAbove", declineAbove), 0, 1000);
        if (declineAbove < approveBelow) declineAbove = approveBelow;
        maxPromoCodes = (int) clamp(Json.num(m, "maxPromoCodes", maxPromoCodes), 0, 10);
        maxScarceQty = (int) clamp(Json.num(m, "maxScarceQty", maxScarceQty), 1, 10);
        requireVerifiedForScarce = Json.bool(m, "requireVerifiedForScarce", requireVerifiedForScarce);
        velocityLimitPerMinute = (int) clamp(Json.num(m, "velocityLimitPerMinute", velocityLimitPerMinute), 1, 1000);
        priceTolerance = clamp(Json.num(m, "priceTolerance", priceTolerance), 0, 0.5);
        returnWindowDays = (int) clamp(Json.num(m, "returnWindowDays", returnWindowDays), 0, 365);
    }

    public synchronized Policy copy() {
        Policy p = new Policy();
        p.approveBelow = approveBelow;
        p.declineAbove = declineAbove;
        p.maxPromoCodes = maxPromoCodes;
        p.maxScarceQty = maxScarceQty;
        p.requireVerifiedForScarce = requireVerifiedForScarce;
        p.velocityLimitPerMinute = velocityLimitPerMinute;
        p.priceTolerance = priceTolerance;
        p.returnWindowDays = returnWindowDays;
        return p;
    }

    private static double clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }

    @Override
    public synchronized Object toJson() {
        return Json.map("approveBelow", approveBelow, "declineAbove", declineAbove, "maxPromoCodes", maxPromoCodes,
                "maxScarceQty", maxScarceQty, "requireVerifiedForScarce", requireVerifiedForScarce,
                "velocityLimitPerMinute", velocityLimitPerMinute, "priceTolerance", priceTolerance,
                "returnWindowDays", returnWindowDays);
    }
}
