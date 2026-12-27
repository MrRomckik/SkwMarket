package com.skwayzi.skwmarket.core.protocol;

/** Staff role, granted manually. */
public enum StaffRole {
    ADMIN("admin"),
    CREATOR("creator");

    private final String wire;

    StaffRole(String wire) {
        this.wire = wire;
    }

    public String getWire() {
        return wire;
    }

    public static StaffRole fromWire(String wire) {
        for (StaffRole r : values()) {
            if (r.wire.equals(wire)) {
                return r;
            }
        }
        throw new IllegalArgumentException("Unknown staff role: " + wire);
    }
}
