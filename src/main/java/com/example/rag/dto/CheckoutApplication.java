package com.example.rag.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record CheckoutApplication(
        long id, LocalDate visitDate,
        LocalTime startTime,
        LocalTime endTime
) {

}
