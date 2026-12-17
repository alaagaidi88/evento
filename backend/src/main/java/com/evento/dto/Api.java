package com.evento.dto;

import com.evento.model.Types.*;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class Api {
    private Api() {}
    public record Registration(@NotBlank @Size(max=120) String name,
        @NotBlank @Email @Size(max=254) String email, @NotBlank @Size(min=8,max=72) String password) {}
    public record Profile(@NotBlank @Size(max=120) String name) {}
    public record RoleChange(@NotNull Role role) {}
    public record UserView(Long id, String name, String email, Role role) {}
    public record VenueInput(@NotBlank @Size(max=150) String name, @NotNull VenueType type,
        @NotBlank @Size(max=255) String address, @NotBlank @Size(max=4000) String description,
        @Min(1) @Max(100000) int capacity, @NotNull VenueStatus status,
        @NotNull @Size(max=500) String imageUrl, @NotNull @Size(max=500) String equipment,
        @NotNull @PositiveOrZero @Digits(integer=10,fraction=2) BigDecimal hirePrice) {}
    public record VenueView(Long id, String name, VenueType type, String address, String description,
        int capacity, VenueStatus status, String imageUrl, String equipment, BigDecimal hirePrice) {}
    public record SeatInput(@Positive long venueId, @NotBlank @Pattern(regexp="[A-Za-z0-9]{1,12}") String rowLabel,
        @Min(1) @Max(100000) int seatNumber, @NotNull SeatCategory category,
        @PositiveOrZero @Digits(integer=10,fraction=2) BigDecimal priceOverride) {}
    public record SeatView(Long id, Long venueId, String rowLabel, int seatNumber, SeatCategory category,
        BigDecimal priceOverride, BigDecimal price, boolean available) {}
    public record EventInput(@NotBlank @Size(max=180) String title,
        @NotBlank @Size(max=4000) String description, @NotNull EventCategory category,
        @Min(1) @Max(1440) int duration, @NotNull @Size(max=500) String posterUrl) {}
    public record EventView(Long id, String title, String description, EventCategory category,
        Long organizerId, String organizer, int duration, String posterUrl, EventStatus status) {}
    public record EventState(@NotNull EventStatus status) {}
    public record SessionInput(@Positive long eventId, @Positive long venueId,
        @NotNull LocalDateTime startsAt, @NotNull LocalDateTime endsAt, @NotNull SessionStatus status,
        @NotNull @PositiveOrZero @Digits(integer=8,fraction=2) BigDecimal standard,
        @NotNull @PositiveOrZero @Digits(integer=8,fraction=2) BigDecimal premium,
        @NotNull @PositiveOrZero @Digits(integer=8,fraction=2) BigDecimal vip) {}
    public record SessionView(Long id, Long eventId, String event, Long venueId, String venue,
        LocalDateTime startsAt, LocalDateTime endsAt, SessionStatus status,
        BigDecimal standard, BigDecimal premium, BigDecimal vip) {}
    public record BookingInput(@Positive long sessionId, @NotEmpty @Size(max=20) List<@NotNull @Positive Long> seatIds) {}
    public record BookingView(Long id, Long customerId, String customer, SessionView session,
        BookingStatus status, BigDecimal total, LocalDateTime createdAt, List<String> seats, List<String> tickets) {}
    public record TicketView(String code, TicketStatus status, String event, LocalDateTime startsAt,
        String venue, String seat, SeatCategory category, String qrCode) {}
    public record Verification(String code, TicketStatus status) {}
    public record NotificationView(Long id, String message, LocalDateTime createdAt, LocalDateTime readAt) {}
    public record Recommendation(VenueView venue, int score, List<String> reasons) {}
    public record PopularEvent(EventView event, long seatsBooked) {}
    public record Occupancy(String venue, long bookedSeats, long configuredSeats, double percent) {}
    public record Statistics(long users, long venues, long events, long reservations, BigDecimal revenue,
        long upcomingSessions, List<PopularEvent> popular, List<Occupancy> occupancy, String currency, String zone) {}
}
