package com.nexabank.gateway.web;

import com.nexabank.gateway.dto.PaymentResult;
import com.nexabank.gateway.dto.PaymentRequest;
import com.nexabank.gateway.service.PaymentRouter;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PaymentController {

    private final PaymentRouter service;

    public PaymentController(PaymentRouter service) {
        this.service = service;
    }

    /** Public API: accepts a withdrawal / top-up request. */
    @PostMapping("/transaction")
    public ResponseEntity<PaymentResult> transaction(@RequestBody PaymentRequest request) {
        return service.route(request);
    }

    /** Body is not valid JSON, or amount is not a number. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<PaymentResult> unreadable(HttpMessageNotReadableException e) {
        return ResponseEntity.status(400).body(PaymentResult.declined("Malformed request body"));
    }
}
