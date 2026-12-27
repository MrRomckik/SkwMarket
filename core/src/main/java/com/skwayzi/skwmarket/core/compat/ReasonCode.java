package com.skwayzi.skwmarket.core.compat;

/** Machine-readable compatibility check results. Messages are localized by clients. */
public enum ReasonCode {

    MIN_SDK_TOO_HIGH(true),
    MAX_SDK_TOO_LOW(true),
    NO_MATCHING_ABI(true),
    LOW_RAM(false),
    GLES_TOO_LOW(false),
    LOW_STORAGE(false),
    DENSITY_MISMATCH(false),
    CROWD_PROBLEMS(false);

    private final boolean blocking;

    ReasonCode(boolean blocking) {
        this.blocking = blocking;
    }

    /** True if this reason makes the version incompatible (not just a warning). */
    public boolean isBlocking() {
        return blocking;
    }
}
