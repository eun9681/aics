package com.example.rag.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record RoomUsage(LocalDate date, int currentCount, List<Application> applications) {
    public record Application(LocalTime startTime, LocalTime endTime, boolean photoUploaded) {
    }
}
