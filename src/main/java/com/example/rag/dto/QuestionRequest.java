package com.example.rag.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record QuestionRequest(
        @NotBlank(message = "문의 내용을 입력해 주세요.")
        @Size(max = 500, message = "문의 내용은 500자 이내로 입력해 주세요.")
        String content) {
}
