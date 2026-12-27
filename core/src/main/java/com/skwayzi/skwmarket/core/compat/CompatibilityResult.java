package com.skwayzi.skwmarket.core.compat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Verdict plus the list of reasons that produced it. */
public final class CompatibilityResult {

    private final Verdict verdict;
    private final List<Reason> reasons;

    public CompatibilityResult(Verdict verdict, List<Reason> reasons) {
        if (verdict == null) {
            throw new IllegalArgumentException("verdict == null");
        }
        this.verdict = verdict;
        this.reasons = Collections.unmodifiableList(
                reasons == null ? new ArrayList<Reason>() : new ArrayList<Reason>(reasons));
    }

    public Verdict getVerdict() {
        return verdict;
    }

    public List<Reason> getReasons() {
        return reasons;
    }

    /** True when the version can be installed (including WARNINGS). */
    public boolean isInstallable() {
        return verdict != Verdict.INCOMPATIBLE;
    }

    public boolean hasWarnings() {
        return verdict == Verdict.WARNINGS;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CompatibilityResult)) {
            return false;
        }
        CompatibilityResult r = (CompatibilityResult) o;
        return verdict == r.verdict && reasons.equals(r.reasons);
    }

    @Override
    public int hashCode() {
        return 31 * verdict.hashCode() + reasons.hashCode();
    }

    @Override
    public String toString() {
        return "CompatibilityResult{" + verdict + ", reasons=" + reasons + "}";
    }
}
