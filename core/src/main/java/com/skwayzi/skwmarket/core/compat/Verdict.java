package com.skwayzi.skwmarket.core.compat;

/** Overall compatibility verdict for one application version on one device. */
public enum Verdict {
    /** No issues found. */
    COMPATIBLE,
    /** Installable, but some concerns should be shown to the user. */
    WARNINGS,
    /** Cannot be installed / is not expected to run on this device. */
    INCOMPATIBLE
}
