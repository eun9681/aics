package com.example.rag.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CheckoutSearch(
        @NotBlank(message = "학번을 입력해 주세요.")
        @Pattern(regexp = "[0-9]{5}", message = "학번은 숫자 5자리로 입력해 주세요.")
        String studentNumber) {
}
