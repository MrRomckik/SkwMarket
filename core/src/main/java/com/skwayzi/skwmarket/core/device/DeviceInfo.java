package com.skwayzi.skwmarket.core.device;

/**
 * Basic device description, preserved from the original SkwMarket Legacy client.
 */
public class DeviceInfo {

    private final String manufacturer;
    private final String model;
    private final String androidVersion;
    private final String architecture;

    public DeviceInfo(String manufacturer, String model, String androidVersion, String architecture) {
        this.manufacturer = manufacturer;
        this.model = model;
        this.androidVersion = androidVersion;
        this.architecture = architecture;
    }

    public String getManufacturer() {
        return manufacturer;
    }

    public String getModel() {
        return model;
    }

    public String getAndroidVersion() {
        return androidVersion;
    }

    public String getArchitecture() {
        return architecture;
    }

    public String toDisplayString() {
        return "SkwMarket Legacy\n" +
                manufacturer + " " + model + "\n" +
                "Android " + androidVersion + "\n" +
                "Arch: " + architecture;
    }
}
