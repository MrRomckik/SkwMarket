package com.skwayzi.skwmarket.core.compat;

/** One compatibility finding: a code plus a human-readable English explanation. */
public final class Reason {

    private final ReasonCode code;
    private final String message;

    public Reason(ReasonCode code, String message) {
        if (code == null) {
            throw new IllegalArgumentException("code == null");
        }
        this.code = code;
        this.message = message == null ? "" : message;
    }

    public ReasonCode getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public boolean isBlocking() {
        return code.isBlocking();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Reason)) {
            return false;
        }
        Reason r = (Reason) o;
        return code == r.code && message.equals(r.message);
    }

    @Override
    public int hashCode() {
        return 31 * code.hashCode() + message.hashCode();
    }

    @Override
    public String toString() {
        return code + ": " + message;
    }
}
