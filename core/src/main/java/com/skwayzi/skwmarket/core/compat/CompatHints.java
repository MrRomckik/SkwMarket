package com.skwayzi.skwmarket.core.compat;

/** Optional external knowledge (e.g. crowd reports) passed into the compatibility check. */
public final class CompatHints {

    public static final CompatHints NONE = new CompatHints(false);

    private final boolean problemsReportedOnDeviceModel;

    public CompatHints(boolean problemsReportedOnDeviceModel) {
        this.problemsReportedOnDeviceModel = problemsReportedOnDeviceModel;
    }

    public boolean hasProblemsOnDeviceModel() {
        return problemsReportedOnDeviceModel;
    }

    public CompatHints withProblemsOnDeviceModel(boolean value) {
        return new CompatHints(value);
    }
}
