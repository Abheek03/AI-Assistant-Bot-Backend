package com.ai.assistant.backend.controller;

import com.ai.assistant.backend.request.CreateReservationRequest;
import com.ai.assistant.backend.request.UpdateReservationRequest;
import com.ai.assistant.backend.response.ReservationResponse;
import com.ai.assistant.backend.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/reservations")
@Tag(name = "Reservations", description = "Authoritative reservation management")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping
    @Operation(summary = "Create a new confirmed reservation")
    public ResponseEntity<ReservationResponse> createReservation(@Valid @RequestBody CreateReservationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(reservationService.createReservation(request));
    }

    @GetMapping
    @Operation(summary = "List reservations for tenant, optionally filtered by date or phone")
    public ResponseEntity<List<ReservationResponse>> getReservations(
            @RequestParam(required = false) UUID tenantId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String phone) {

        if (date != null) {
            return ResponseEntity.ok(reservationService.getReservationsByDate(tenantId, date));
        }
        if (phone != null && !phone.isBlank()) {
            return ResponseEntity.ok(reservationService.getReservationsByPhone(tenantId, phone));
        }
        return ResponseEntity.ok(reservationService.getAllReservations(tenantId));
    }

    @GetMapping("/{confirmationCode}")
    @Operation(summary = "Get reservation details by confirmation code")
    public ResponseEntity<ReservationResponse> getByCode(
            @PathVariable String confirmationCode,
            @RequestParam(required = false) UUID tenantId) {
        return ResponseEntity.ok(reservationService.getByConfirmationCode(tenantId, confirmationCode));
    }

    @PatchMapping("/{confirmationCode}")
    @Operation(summary = "Modify reservation details, date, time or party size")
    public ResponseEntity<ReservationResponse> updateReservation(
            @PathVariable String confirmationCode,
            @RequestParam(required = false) UUID tenantId,
            @Valid @RequestBody UpdateReservationRequest request) {
        return ResponseEntity.ok(reservationService.updateReservation(tenantId, confirmationCode, request));
    }

    @DeleteMapping("/{confirmationCode}")
    @Operation(summary = "Cancel a reservation")
    public ResponseEntity<ReservationResponse> cancelReservation(
            @PathVariable String confirmationCode,
            @RequestParam(required = false) UUID tenantId) {
        return ResponseEntity.ok(reservationService.cancelReservation(tenantId, confirmationCode));
    }
}
