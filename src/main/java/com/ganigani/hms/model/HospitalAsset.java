package com.ganigani.hms.model;

public abstract class HospitalAsset {
    private String assetId;
    private String name;
    private String status;
    private int capacity;

    public HospitalAsset(String id, String name, String status, int capacity) {
        assetId = id;
        this.name = name;
        this.status = status;
        this.capacity = capacity;
    }

    public String getAssetId() {
        return assetId;
    }

    public String getName() {
        return name;
    }

    public String getStatus() {
        return status;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setName(String v) {
        name = v;
    }

    public void setStatus(String v) {
        status = v;
    }

    public void setCapacity(int v) {
        capacity = v;
    }

    public abstract String getAssetType();
}
