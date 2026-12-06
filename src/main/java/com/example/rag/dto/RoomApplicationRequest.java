package com.example.rag.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RoomApplicationRequest(
        @NotBlank(message = "신청자 이름을 입력해 주세요.")
        @Size(max = 50, message = "신청자 이름은 50자 이내로 입력해 주세요.")

        String applicantName,
        @NotBlank(message = "학번을 입력해 주세요.")

        @Pattern(regexp = "[0-9]{5}", message = "학번은 숫자 5자리로 입력해 주세요.")
        String studentNumber,

        @NotNull(message = "사용 희망일을 입력해 주세요.")
        LocalDate visitDate,

        @NotNull(message = "시작 시간을 입력해 주세요.")
        LocalTime startTime,

        @NotNull(message = "종료 시간을 입력해 주세요.")
        LocalTime endTime,

        @NotBlank(message = "사용 목적을 입력해 주세요.")
        @Size(max = 500, message = "사용 목적은 500자 이내로 입력해 주세요.")
        String purpose) {
}
