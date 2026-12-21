package com.ganigani.hms.model;

public class Lab extends HospitalAsset {
    public Lab(String id, String name, String status, int capacity) {
        super(id, name, status, capacity);
    }

    @Override
    public String getAssetType() {
        return "Lab";
    }
}
