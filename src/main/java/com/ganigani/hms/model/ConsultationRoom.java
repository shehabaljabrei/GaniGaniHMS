package com.ganigani.hms.model;

public class ConsultationRoom extends HospitalAsset {
    public ConsultationRoom(String id, String name, String status, int capacity) {
        super(id, name, status, capacity);
    }

    @Override
    public String getAssetType() {
        return "ConsultationRoom";
    }
}
