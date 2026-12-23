package com.tokiomarine.transfers.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

import javax.validation.Valid;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Digits;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.tokiomarine.transfers.application.TransferService;

@Validated
@RestController
@RequestMapping("/api/transfers")
public class TransferController {

    private final TransferService service;

    public TransferController(TransferService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TransferResponse schedule(@Valid @RequestBody ScheduleTransferRequest request) {
        return TransferResponse.from(service.schedule(request.toCommand()));
    }

    @GetMapping
    public List<TransferResponse> statement() {
        return service.listAll().stream()
                .map(TransferResponse::from)
                .collect(Collectors.toList());
    }

    @GetMapping("/fee")
    public FeePreviewResponse previewFee(
            @RequestParam
            @DecimalMin(value = "0.01", message = "deve ser maior que zero")
            @Digits(integer = 13, fraction = 2, message = ScheduleTransferRequest.AMOUNT_DIGITS_MESSAGE)
            BigDecimal amount,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate transferDate) {
        return new FeePreviewResponse(service.previewFee(amount, transferDate));
    }
}
