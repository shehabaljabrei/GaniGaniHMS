package com.ganigani.hms.model;

public class Ward extends HospitalAsset {
    public Ward(String id, String name, String status, int capacity) {
        super(id, name, status, capacity);
    }

    @Override
    public String getAssetType() {
        return "Ward";
    }
}
