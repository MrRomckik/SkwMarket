package com.skwayzi.skwmarket.core.protocol;

import com.skwayzi.skwmarket.core.device.DeviceProfile;
import com.skwayzi.skwmarket.core.json.Json;

import java.util.LinkedHashMap;
import java.util.Map;

/** Device description attached to a review or a session (declared by the client). */
public final class DeviceSnapshot {

    private final String manufacturer;
    private final String model;
    private final int sdkInt;
    private final String androidRelease;
    private final String abi;

    public DeviceSnapshot(String manufacturer, String model, int sdkInt,
                          String androidRelease, String abi) {
        this.manufacturer = manufacturer == null ? "" : manufacturer;
        this.model = model == null ? "" : model;
        this.sdkInt = sdkInt;
        this.androidRelease = androidRelease == null ? "" : androidRelease;
        this.abi = abi == null ? "" : abi;
    }

    public static DeviceSnapshot fromProfile(DeviceProfile profile) {
        if (profile == null) {
            throw new IllegalArgumentException("profile == null");
        }
        String primaryAbi = profile.getAbis().isEmpty() ? "" : profile.getAbis().get(0);
        return new DeviceSnapshot(profile.getManufacturer(), profile.getModel(),
                profile.getSdkInt(), profile.getAndroidRelease(), primaryAbi);
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public String getModel() {
        return model;
    }

    public int getSdkInt() {
        return sdkInt;
    }

    public String getAndroidRelease() {
        return androidRelease;
    }

    public String getAbi() {
        return abi;
    }

    public Map<String, Object> toJsonObject() {
        Map<String, Object> obj = new LinkedHashMap<String, Object>();
        obj.put("manufacturer", manufacturer);
        obj.put("model", model);
        obj.put("sdkInt", Integer.valueOf(sdkInt));
        obj.put("androidRelease", androidRelease);
        obj.put("abi", abi);
        return obj;
    }

    public String toJson() {
        return Json.stringify(toJsonObject());
    }

    public static DeviceSnapshot fromJsonObject(Map<String, Object> obj) {
        return new DeviceSnapshot(
                Json.optString(obj, "manufacturer", ""),
                Json.optString(obj, "model", ""),
                Json.getInt(obj, "sdkInt"),
                Json.optString(obj, "androidRelease", ""),
                Json.optString(obj, "abi", ""));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DeviceSnapshot)) {
            return false;
        }
        DeviceSnapshot d = (DeviceSnapshot) o;
        return sdkInt == d.sdkInt
                && manufacturer.equals(d.manufacturer)
                && model.equals(d.model)
                && androidRelease.equals(d.androidRelease)
                && abi.equals(d.abi);
    }

    @Override
    public int hashCode() {
        int r = manufacturer.hashCode();
        r = 31 * r + model.hashCode();
        r = 31 * r + sdkInt;
        r = 31 * r + androidRelease.hashCode();
        r = 31 * r + abi.hashCode();
        return r;
    }

    @Override
    public String toString() {
        return "DeviceSnapshot{" + manufacturer + " " + model + ", Android " + androidRelease
                + " (API " + sdkInt + "), " + abi + "}";
    }
}
