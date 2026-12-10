package com.ai.assistant.backend.service;

import com.ai.assistant.backend.converter.DtoConverter;
import com.ai.assistant.backend.domain.entity.Reservation;
import com.ai.assistant.backend.repository.ReservationRepository;
import com.ai.assistant.backend.request.CreateReservationRequest;
import com.ai.assistant.backend.request.UpdateReservationRequest;
import com.ai.assistant.backend.response.ReservationResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Service
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);
    public static final UUID DEFAULT_TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private final ReservationRepository reservationRepository;
    private final AvailabilityService availabilityService;
    private final DashboardNotifier dashboardNotifier;
    private final DtoConverter dtoConverter;

    public ReservationService(ReservationRepository reservationRepository,
                              AvailabilityService availabilityService,
                              DashboardNotifier dashboardNotifier,
                              DtoConverter dtoConverter) {
        this.reservationRepository = reservationRepository;
        this.availabilityService = availabilityService;
        this.dashboardNotifier = dashboardNotifier;
        this.dtoConverter = dtoConverter;
    }

    @Transactional
    public ReservationResponse createReservation(CreateReservationRequest request) {
        UUID tenantId = request.tenantId() != null ? request.tenantId() : DEFAULT_TENANT_ID;
        int partySize = request.partySize() != null && request.partySize() > 0 ? request.partySize() : 1;

        // Deterministic capacity check and reserve
        availabilityService.reserveCapacity(tenantId, request.reservationDate(), request.reservationTime(), partySize);

        // Generate preliminary confirmation code if not populated by trigger
        String confirmationCode = "RES-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();

        Reservation reservation = Reservation.builder()
                .tenantId(tenantId)
                .confirmationCode(confirmationCode)
                .customerName(request.customerName().trim())
                .customerPhone(request.customerPhone().trim())
                .customerEmail(request.customerEmail() != null ? request.customerEmail().trim() : null)
                .reservationDate(request.reservationDate())
                .reservationTime(request.reservationTime())
                .partySize(partySize)
                .serviceName(request.serviceName())
                .staffMember(request.staffMember())
                .resourceName(request.resourceName())
                .status(Reservation.ReservationStatus.CONFIRMED)
                .specialNotes(request.specialNotes())
                .build();

        Reservation saved = reservationRepository.save(reservation);
        ReservationResponse response = dtoConverter.toReservationResponse(saved);

        // Realtime update to dashboard
        dashboardNotifier.notifyReservationCreated(response);

        return response;
    }

    @Transactional(readOnly = true)
    public ReservationResponse getByConfirmationCode(UUID tenantId, String confirmationCode) {
        UUID effectiveTenant = tenantId != null ? tenantId : DEFAULT_TENANT_ID;
        Reservation reservation = reservationRepository.findByTenantIdAndConfirmationCode(effectiveTenant, confirmationCode.toUpperCase().trim())
                .orElseThrow(() -> new IllegalArgumentException("Reservation not found with code: " + confirmationCode));
        return dtoConverter.toReservationResponse(reservation);
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> getReservationsByDate(UUID tenantId, LocalDate date) {
        UUID effectiveTenant = tenantId != null ? tenantId : DEFAULT_TENANT_ID;
        return reservationRepository.findByTenantIdAndReservationDateOrderByReservationTimeAsc(effectiveTenant, date)
                .stream()
                .map(dtoConverter::toReservationResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> getReservationsByPhone(UUID tenantId, String customerPhone) {
        UUID effectiveTenant = tenantId != null ? tenantId : DEFAULT_TENANT_ID;
        return reservationRepository.findByTenantIdAndCustomerPhoneOrderByReservationDateDesc(effectiveTenant, customerPhone.trim())
                .stream()
                .map(dtoConverter::toReservationResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ReservationResponse> getAllReservations(UUID tenantId) {
        UUID effectiveTenant = tenantId != null ? tenantId : DEFAULT_TENANT_ID;
        return reservationRepository.findByTenantIdOrderByReservationDateDescReservationTimeDesc(effectiveTenant)
                .stream()
                .map(dtoConverter::toReservationResponse)
                .toList();
    }

    @Transactional
    public ReservationResponse updateReservation(String confirmationCode, UpdateReservationRequest request) {
        return updateReservation(DEFAULT_TENANT_ID, confirmationCode, request);
    }

    @Transactional
    public ReservationResponse updateReservation(UUID tenantId, String confirmationCode, UpdateReservationRequest request) {
        UUID effectiveTenant = tenantId != null ? tenantId : DEFAULT_TENANT_ID;
        Reservation reservation = reservationRepository.findByTenantIdAndConfirmationCode(effectiveTenant, confirmationCode.toUpperCase().trim())
                .orElseThrow(() -> new IllegalArgumentException("Reservation not found with code: " + confirmationCode));

        if (reservation.getStatus() == Reservation.ReservationStatus.CANCELLED) {
            throw new IllegalStateException("Cannot update a cancelled reservation");
        }

        LocalDate newDate = request.reservationDate() != null ? request.reservationDate() : reservation.getReservationDate();
        LocalTime newTime = request.reservationTime() != null ? request.reservationTime() : reservation.getReservationTime();
        int newPartySize = request.partySize() != null && request.partySize() > 0 ? request.partySize() : (reservation.getPartySize() != null ? reservation.getPartySize() : 1);

        int currentPartySize = reservation.getPartySize() != null ? reservation.getPartySize() : 1;
        boolean timeOrPartyChanged = !newDate.equals(reservation.getReservationDate()) ||
                                     !newTime.equals(reservation.getReservationTime()) ||
                                     newPartySize != currentPartySize;

        if (timeOrPartyChanged) {
            // Release old capacity
            availabilityService.releaseCapacity(effectiveTenant, reservation.getReservationDate(), reservation.getReservationTime(), currentPartySize);
            // Reserve new capacity
            availabilityService.reserveCapacity(effectiveTenant, newDate, newTime, newPartySize);

            reservation.setReservationDate(newDate);
            reservation.setReservationTime(newTime);
            reservation.setPartySize(newPartySize);
        }

        if (request.serviceName() != null) reservation.setServiceName(request.serviceName());
        if (request.staffMember() != null) reservation.setStaffMember(request.staffMember());
        if (request.resourceName() != null) reservation.setResourceName(request.resourceName());
        if (request.customerName() != null) reservation.setCustomerName(request.customerName().trim());
        if (request.customerPhone() != null) reservation.setCustomerPhone(request.customerPhone().trim());
        if (request.customerEmail() != null) reservation.setCustomerEmail(request.customerEmail().trim());
        if (request.specialNotes() != null) reservation.setSpecialNotes(request.specialNotes());

        Reservation updated = reservationRepository.save(reservation);
        ReservationResponse response = dtoConverter.toReservationResponse(updated);

        dashboardNotifier.notifyReservationUpdated(response);
        return response;
    }

    @Transactional
    public ReservationResponse cancelReservation(String confirmationCode) {
        return cancelReservation(DEFAULT_TENANT_ID, confirmationCode);
    }

    @Transactional
    public ReservationResponse cancelReservation(UUID tenantId, String confirmationCode) {
        UUID effectiveTenant = tenantId != null ? tenantId : DEFAULT_TENANT_ID;
        Reservation reservation = reservationRepository.findByTenantIdAndConfirmationCode(effectiveTenant, confirmationCode.toUpperCase().trim())
                .orElseThrow(() -> new IllegalArgumentException("Reservation not found with code: " + confirmationCode));

        if (reservation.getStatus() == Reservation.ReservationStatus.CANCELLED) {
            return dtoConverter.toReservationResponse(reservation);
        }

        reservation.setStatus(Reservation.ReservationStatus.CANCELLED);
        int partySize = reservation.getPartySize() != null ? reservation.getPartySize() : 1;
        availabilityService.releaseCapacity(effectiveTenant, reservation.getReservationDate(), reservation.getReservationTime(), partySize);

        Reservation saved = reservationRepository.save(reservation);
        ReservationResponse response = dtoConverter.toReservationResponse(saved);

        dashboardNotifier.notifyReservationCancelled(response);
        return response;
    }
}
