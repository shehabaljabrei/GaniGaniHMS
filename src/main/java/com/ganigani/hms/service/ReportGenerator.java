package com.ganigani.hms.service;

import com.ganigani.hms.util.TextStore;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.io.IOException;
import java.util.ArrayList;

public class ReportGenerator {
    private TextStore store;

    public ReportGenerator(TextStore store) {
        this.store = store;
    }

    public Report generateReport(LocalDate date) throws IOException {
        return generateReport(date, date);
    }

    public Report generateReport(LocalDate start, LocalDate end) throws IOException {
        if (end.isBefore(start)) {
            throw new IllegalArgumentException("End date cannot be before start date.");
        }
        ArrayList<String[]> all = new ArrayList<>(store.read("ganigani_appointments.txt", 5));
        ArrayList<String[]> included = new ArrayList<>();
        ArrayList<String> appointmentIds = new ArrayList<>();
        ArrayList<String[]> workload = new ArrayList<>();
        ArrayList<String[]> statuses = new ArrayList<>();
        for (String[] visit : all) {
            if (appointmentIds.contains(visit[0])) {
                throw new IllegalArgumentException("Duplicate appointment ID: " + visit[0]);
            }
            appointmentIds.add(visit[0]);
            if (!visit[4].equals("Booked")
                    && !visit[4].equals("Rescheduled")
                    && !visit[4].equals("Cancelled")
                    && !visit[4].equals("Completed")) {
                throw new IllegalArgumentException("Unknown appointment status: " + visit[4]);
            }
            LocalDate date = LocalDateTime.parse(visit[3]).toLocalDate();
            if (!date.isBefore(start) && !date.isAfter(end)) {
                included.add(visit);
                addCount(statuses, visit[4]);
                if (!visit[4].equals("Cancelled")) {
                    addCount(workload, visit[2]);
                }
            }
        }
        double gross = 0;
        double discount = 0;
        double net = 0;
        int bills = 0;
        ArrayList<String> billIds = new ArrayList<>();
        ArrayList<String> billedVisits = new ArrayList<>();
        for (String[] bill : store.read("ganigani_billing.txt", 9)) {
            String[] visit = find(all, bill[1]);
            if (visit == null || !visit[1].equals(bill[2])) {
                throw new IllegalArgumentException("Bill has an invalid appointment/patient link: " + bill[0]);
            }
            if (billIds.contains(bill[0]) || billedVisits.contains(bill[1])) {
                throw new IllegalArgumentException("Duplicate bill or billed appointment.");
            }
            billIds.add(bill[0]);
            billedVisits.add(bill[1]);
            double base = amount(bill[3]);
            double fee = amount(bill[4]);
            double surcharge = amount(bill[5]);
            double reduction = amount(bill[6]);
            double payable = amount(bill[7]);
            if (Math.abs(base + fee + surcharge - reduction - payable) > 0.011) {
                throw new IllegalArgumentException("Invalid bill totals: " + bill[0]);
            }
            if (!visit[4].equals("Completed")) {
                throw new IllegalArgumentException("Bill linked to an incomplete appointment: " + bill[0]);
            }
            if (find(included, bill[1]) != null) {
                gross += base + fee + surcharge;
                discount += reduction;
                net += payable;
                bills++;
            }
        }
        ArrayList<String[]> doctorRatings = new ArrayList<>();
        int clinicTotal = 0;
        int clinicCount = 0;
        for (String[] feedback : store.read("ganigani_feedback.txt", 8)) {
            String[] visit = find(included, feedback[1]);
            if (visit == null) {
                continue;
            }
            if (!visit[1].equals(feedback[2]) || !visit[2].equals(feedback[3]) || !visit[4].equals("Completed")) {
                throw new IllegalArgumentException("Feedback has an invalid visit link.");
            }
            int doctorRating = Integer.parseInt(feedback[4]);
            int clinicRating = Integer.parseInt(feedback[5]);
            if (doctorRating < 1 || doctorRating > 5 || clinicRating < 1 || clinicRating > 5) {
                throw new IllegalArgumentException("Rating must be from 1 to 5.");
            }
            String[] total = find(doctorRatings, feedback[3]);
            if (total == null) {
                total = new String[] {
                    feedback[3], "0", "0"
                };
                doctorRatings.add(total);
            }
            total[1] = String.valueOf(Integer.parseInt(total[1]) + doctorRating);
            total[2] = String.valueOf(Integer.parseInt(total[2]) + 1);
            clinicTotal += clinicRating;
            clinicCount++;
        }
        return new Report(start, end, included.size(), bills, gross, discount, net, statuses, workload, doctorRatings, clinicTotal, clinicCount);
    }

    private double amount(String value) {
        double number = Double.parseDouble(value);
        if (!Double.isFinite(number) || number < 0) {
            throw new IllegalArgumentException("Invalid bill totals.");
        }
        return number;
    }

    private String[] find(ArrayList<String[]> rows, String id) {
        for (String[] row : rows) {
            if (row[0].equals(id)) {
                return row;
            }
        }
        return null;
    }

    private void addCount(ArrayList<String[]> rows, String key) {
        String[] row = find(rows, key);
        if (row == null) {
            rows.add(new String[] {
                key, "1"
            });
        } else {
            row[1] = String.valueOf(Integer.parseInt(row[1]) + 1);
        }
    }
    
    public static class Report {
        private LocalDate start;
        private LocalDate end;
        private int appointments;
        private int bills;
        private double gross;
        private double discount;
        private double net;
        private ArrayList<String[]> statuses;
        private ArrayList<String[]> workload;
        private ArrayList<String[]> doctorRatings;
        private int clinicTotal;
        private int clinicCount;
        public Report(LocalDate start, LocalDate end, int appointments, int bills, double gross, double discount, double net, ArrayList<String[]> statuses, ArrayList<String[]> workload, ArrayList<String[]> doctorRatings, int clinicTotal, int clinicCount) {
            this.start = start;
            this.end = end;
            this.appointments = appointments;
            this.bills = bills;
            this.gross = gross;
            this.discount = discount;
            this.net = net;
            this.statuses = statuses;
            this.workload = workload;
            this.doctorRatings = doctorRatings;
            this.clinicTotal = clinicTotal;
            this.clinicCount = clinicCount;
        }
        
        public int getAppointments() {
            return appointments;
        }

        public int getBills() {
            return bills;
        }

        public double getNet() {
            return net;
        }

        public ArrayList<String[]> getWorkload() {
            return new ArrayList<>(workload);
        }

        public double getClinicAverage() {
            return clinicCount == 0 ? 0 : (double) clinicTotal / clinicCount;
        }

        @Override
        public String toString() {
            String text = "Hospital report: " + start + " to " + end + "\n\nAppointments: " + appointments + "\nBilled visits: " + bills;
            text += String.format(java.util.Locale.US, "\nGross charges (MYR): %.2f\nInsurance discounts (MYR): %.2f\nNet billed revenue (MYR): %.2f\n", gross, discount, net);
            text += "\nAppointment status\n";
            for (String[] row : statuses) {
                text += row[0] + ": " + row[1] + "\n";
            }
            text += "\nDoctor workload (excluding cancelled visits)\n";
            for (String[] row : workload) {
                text += row[0] + ": " + row[1] + "\n";
            }
            text += "\nAverage doctor ratings\n";
            if (doctorRatings.isEmpty()) {
                text += "No ratings in this date range.\n";
            }
            for (String[] row : doctorRatings) {
                double average = Double.parseDouble(row[1]) / Integer.parseInt(row[2]);
                text += row[0] + ": " + String.format(java.util.Locale.US, "%.2f", average) + " / 5\n";
            }
            text += clinicCount == 0 ? "\nClinic average: no ratings.\n" : String.format(java.util.Locale.US, "\nClinic average: %.2f / 5\n", getClinicAverage());
            return text + "\nRevenue uses visit dates and means billed charges, not payments collected.";
        }
    }
}
