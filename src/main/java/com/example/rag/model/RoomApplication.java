package com.example.rag.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class RoomApplication {
    private long id;
    private final String applicantName;
    private final LocalDate visitDate;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final String purpose;

    public RoomApplication(String applicantName, LocalDate visitDate,
            LocalTime startTime, LocalTime endTime, String purpose) {
        this.applicantName = applicantName;
        this.visitDate = visitDate;
        this.startTime = startTime;
        this.endTime = endTime;
        this.purpose = purpose;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public String getApplicantName() { return applicantName; }
    public LocalDate getVisitDate() { return visitDate; }
    public LocalTime getStartTime() { return startTime; }
    public LocalTime getEndTime() { return endTime; }
    public String getPurpose() { return purpose; }
}
