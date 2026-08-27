package com.example.booking.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.example.booking.dto.reservation.ReservationCreateRequest;
import com.example.booking.dto.reservation.ReservationResponse;
import com.example.booking.dto.reservation.ReservationUpdateRequest;
import com.example.booking.entity.Reservation;
import com.example.booking.entity.ReservationStatus;
import com.example.booking.entity.Resource;
import com.example.booking.entity.User;
import com.example.booking.exception.InvalidReservationException;
import com.example.booking.exception.ReservationConflictException;
import com.example.booking.exception.ReservationNotFoundException;
import com.example.booking.exception.ResourceNotFoundException;
import com.example.booking.exception.ResourceUnavailableException;
import com.example.booking.exception.UnauthorizedException;
import com.example.booking.exception.UserNotFoundException;
import com.example.booking.mapper.ReservationMapper;
import com.example.booking.repository.ReservationRepository;
import com.example.booking.repository.ResourceRepository;
import com.example.booking.repository.UserRepository;
import com.example.booking.service.ReservationService;

import jakarta.persistence.criteria.Predicate;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservationServiceImpl implements ReservationService {

    private final ReservationRepository reservations;
    private final ResourceRepository resources;
    private final UserRepository users;

    public ReservationServiceImpl(
            ReservationRepository reservations,
            ResourceRepository resources,
            UserRepository users) {
        this.reservations = reservations;
        this.resources = resources;
        this.users = users;
    }

    private User findUser(String username) {
        return users.findByUsername(username)
                .orElseThrow(() ->
                        new UserNotFoundException("User not found: " + username));
    }

    private void validateTimes(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null || endTime == null) {
            throw new InvalidReservationException("Start time and end time are required");
        }

        if (!startTime.isBefore(endTime)) {
            throw new InvalidReservationException("Start time must be before end time");
        }

        if (startTime.isBefore(LocalDateTime.now())) {
            throw new InvalidReservationException("Start time cannot be in the past");
        }
    }

    private void checkConflict(
            Long resourceId,
            LocalDateTime startTime,
            LocalDateTime endTime,
            Long excludeId) {

        if (reservations.existsConflict(
                resourceId, startTime, endTime, excludeId)) {

            throw new ReservationConflictException(
                    "Resource is already reserved for the requested time period");
        }
    }

    @Override
    @Transactional
    public ReservationResponse create(
            ReservationCreateRequest request,
            String username) {

        validateTimes(request.startTime(), request.endTime());

        User user = findUser(username);

        Resource resource = resources.findById(request.resourceId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Resource not found: " + request.resourceId()));

        if (!resource.isAvailable()) {
            throw new ResourceUnavailableException(
                    "Resource is currently unavailable");
        }

        checkConflict(
                resource.getId(),
                request.startTime(),
                request.endTime(),
                null);

        Reservation reservation = new Reservation();
        reservation.setUser(user);
        reservation.setResource(resource);
        reservation.setStartTime(request.startTime());
        reservation.setEndTime(request.endTime());
        reservation.setPrice(resource.getPrice());
        reservation.setStatus(ReservationStatus.CONFIRMED);

        return ReservationMapper.toResponse(
                reservations.save(reservation));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ReservationResponse> list(
            String username,
            boolean admin,
            ReservationStatus status,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Pageable pageable) {

        if (minPrice != null && maxPrice != null
                && minPrice.compareTo(maxPrice) > 0) {
            throw new InvalidReservationException(
                    "minPrice cannot be greater than maxPrice");
        }

        Specification<Reservation> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (!admin) {
                predicates.add(
                        cb.equal(
                                root.get("user").get("username"),
                                username));
            }

            if (status != null) {
                predicates.add(
                        cb.equal(root.get("status"), status));
            }

            if (minPrice != null) {
                predicates.add(
                        cb.greaterThanOrEqualTo(
                                root.get("price"), minPrice));
            }

            if (maxPrice != null) {
                predicates.add(
                        cb.lessThanOrEqualTo(
                                root.get("price"), maxPrice));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };

        return reservations
                .findAll(specification, pageable)
                .map(ReservationMapper::toResponse);
    }

    private Reservation findOwnedReservation(
            Long id,
            String username,
            boolean admin) {

        Reservation reservation = reservations.findById(id)
                .orElseThrow(() ->
                        new ReservationNotFoundException(
                                "Reservation not found: " + id));

        if (!admin
                && !reservation.getUser().getUsername().equals(username)) {
            throw new UnauthorizedException(
                    "You do not have access to this reservation");
        }

        return reservation;
    }

    @Override
    @Transactional(readOnly = true)
    public ReservationResponse get(
            Long id,
            String username,
            boolean admin) {

        return ReservationMapper.toResponse(
                findOwnedReservation(id, username, admin));
    }

    @Override
    @Transactional
    public ReservationResponse update(
            Long id,
            ReservationUpdateRequest request,
            String username,
            boolean admin) {

        Reservation reservation =
                findOwnedReservation(id, username, admin);

        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new InvalidReservationException(
                    "Cancelled reservations cannot be modified");
        }

        // A cancellation does not need a new time/resource.
        // This also allows a user to cancel an existing reservation.
        if (request.status() == ReservationStatus.CANCELLED) {
            reservation.setStatus(ReservationStatus.CANCELLED);
            return ReservationMapper.toResponse(
                    reservations.save(reservation));
        }

        validateTimes(request.startTime(), request.endTime());

        Resource resource = resources.findById(request.resourceId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Resource not found: " + request.resourceId()));

        if (!resource.isAvailable()
                && !resource.getId().equals(reservation.getResource().getId())) {
            throw new ResourceUnavailableException(
                    "Resource is currently unavailable");
        }

        if (!admin && request.status() != reservation.getStatus()) {
            throw new UnauthorizedException(
                    "USER cannot change reservation status except cancellation");
        }

        checkConflict(
                resource.getId(),
                request.startTime(),
                request.endTime(),
                reservation.getId());

        reservation.setResource(resource);
        reservation.setStartTime(request.startTime());
        reservation.setEndTime(request.endTime());
        reservation.setPrice(resource.getPrice());
        reservation.setStatus(request.status());

        return ReservationMapper.toResponse(
                reservations.save(reservation));
    }

    @Override
    @Transactional
    public void delete(
            Long id,
            String username,
            boolean admin) {

        Reservation reservation =
                findOwnedReservation(id, username, admin);

        reservations.delete(reservation);
    }
}
