package com.skwayzi.skwmarket.core.protocol;

/** Quick compatibility mark attached to a review. */
public enum WorksResult {
    STARTED("started"),
    PARTIAL("partial"),
    CRASHES("crashes"),
    NOT_INSTALLED("not_installed");

    private final String wire;

    WorksResult(String wire) {
        this.wire = wire;
    }

    public String getWire() {
        return wire;
    }

    public static WorksResult fromWire(String wire) {
        for (WorksResult r : values()) {
            if (r.wire.equals(wire)) {
                return r;
            }
        }
        throw new IllegalArgumentException("Unknown works result: " + wire);
    }
}
