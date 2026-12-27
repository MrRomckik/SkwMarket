package com.skwayzi.skwmarket.core.protocol;

/** Activity rank, earned automatically or granted manually. */
public enum Rank {
    NEWBIE("newbie"),
    MEMBER("member"),
    PERMANENT("permanent");

    private final String wire;

    Rank(String wire) {
        this.wire = wire;
    }

    public String getWire() {
        return wire;
    }

    public static Rank fromWire(String wire) {
        for (Rank r : values()) {
            if (r.wire.equals(wire)) {
                return r;
            }
        }
        throw new IllegalArgumentException("Unknown rank: " + wire);
    }
}
