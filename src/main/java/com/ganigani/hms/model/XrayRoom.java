package com.ganigani.hms.model;

public class XrayRoom extends HospitalAsset {
    public XrayRoom(String id, String name, String status, int capacity) {
        super(id, name, status, capacity);
    }

    @Override
    public String getAssetType() {
        return "XrayRoom";
    }
}
