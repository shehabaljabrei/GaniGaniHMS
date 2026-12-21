package com.ganigani.doctor;

public abstract class MedicalRequest {
    protected String id;
    protected String appointmentId;
    protected String patientId;
    protected String doctorId;
    protected String date;
    protected String reason;
    protected String status;
    protected String facility;
    protected String result;
    private String priority;

    public MedicalRequest(String id, String appointmentId, String patientId, String doctorId, String date, String reason, String status, String facility, String result, String priority) {
        this.id = id;
        this.appointmentId = appointmentId;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.date = date;
        this.reason = reason;
        this.status = status;
        this.facility = facility;
        this.result = result;
        this.priority = priority;
    }

    public abstract String getRequestType();
    public String getId() {
        return id;
    }

    public String getAppointmentId() {
        return appointmentId;
    }

    public String getPatientId() {
        return patientId;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getStatus() {
        return status;
    }

    public String getFacility() {
        return facility;
    }

    public String getReason() {
        return reason;
    }

    public String getResult() {
        return result;
    }

    public String getDate() {
        return date;
    }

    public void recordResult(String result) {
        if (!status.equals("Allocated")) {
            throw new IllegalArgumentException("Admin must allocate this request first.");
        }
        String checked = Validation.text(result, "Test result");
        if (checked.equals("-")) {
            throw new IllegalArgumentException("Enter the test result.");
        }
        this.result = checked;
        status = "Completed";
    }

    public void cancel() {
        if (!status.equals("Pending")) {
            throw new IllegalArgumentException("Only pending requests can be cancelled.");
        }
        status = "Cancelled";
    }

    public String toLine() {
        return id + "|" + appointmentId + "|" + patientId + "|" + doctorId + "|" + date + "|" + getRequestType() + "|" + reason + "|" + status + "|" + facility + "|" + result + "|" + priority;
    }

    public String getPriority() {
        return priority;
    }

}
