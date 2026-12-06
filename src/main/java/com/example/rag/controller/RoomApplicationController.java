package com.example.rag.controller;

import java.time.LocalDate;
import java.util.List;
import com.example.rag.dto.CheckoutApplication;
import com.example.rag.dto.CheckoutSearch;
import com.example.rag.dto.RoomApplicationReceipt;
import com.example.rag.dto.RoomApplicationRequest;
import com.example.rag.dto.RoomUsage;
import com.example.rag.service.RoomApplicationService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/room-applications")
public class RoomApplicationController {
    private final RoomApplicationService service;

    public RoomApplicationController(RoomApplicationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoomApplicationReceipt create(@Valid @RequestBody RoomApplicationRequest request) {
        return service.create(request);
    }

    @GetMapping("/status")
    public RoomUsage usage(@RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return service.usage(date);
    }

    @PostMapping("/checkout/search")
    public List<CheckoutApplication> findForCheckout(@Valid @RequestBody CheckoutSearch request) {
        return service.findForCheckout(request.studentNumber());
    }

    @PostMapping(path = "/{id}/checkout-photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void uploadCheckoutPhoto(@PathVariable long id, @RequestParam String studentNumber,
            @RequestParam MultipartFile photo) {
        service.saveCheckoutPhoto(id, studentNumber, photo);
    }
}
