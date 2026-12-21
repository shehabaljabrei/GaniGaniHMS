package com.ganigani.doctor;

public class ImagingRequest extends MedicalRequest {
    public ImagingRequest(String id, String appointmentId, String patientId, String doctorId, String date, String reason, String status, String facility, String result, String priority) {
        super(id, appointmentId, patientId, doctorId, date, reason, status, facility, result, priority);
    }

    @Override
    public String getRequestType() {
        return "Imaging";
    }
}
