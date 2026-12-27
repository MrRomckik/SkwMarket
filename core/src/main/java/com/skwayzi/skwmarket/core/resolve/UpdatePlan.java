package com.skwayzi.skwmarket.core.resolve;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Set of updates available for installed packages on a specific device. */
public final class UpdatePlan {

    private final List<UpdateItem> updates;

    public UpdatePlan(List<UpdateItem> updates) {
        this.updates = Collections.unmodifiableList(
                updates == null ? new ArrayList<UpdateItem>() : new ArrayList<UpdateItem>(updates));
    }

    public List<UpdateItem> getUpdates() {
        return updates;
    }

    public boolean isEmpty() {
        return updates.isEmpty();
    }

    public int size() {
        return updates.size();
    }

    @Override
    public String toString() {
        return "UpdatePlan{updates=" + updates + "}";
    }
}
