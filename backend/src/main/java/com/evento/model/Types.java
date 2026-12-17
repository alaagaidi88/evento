package com.evento.model;

public final class Types {
    private Types() {}
    public enum Role { ADMIN, ORGANIZER, CUSTOMER }
    public enum VenueType { CINEMA, THEATRE, OPERA, CONCERT_HALL, CONFERENCE_HALL, OTHER }
    public enum VenueStatus { ACTIVE, INACTIVE }
    public enum EventCategory { CONCERT, CINEMA, THEATRE, OPERA, CONFERENCE, OTHER }
    public enum EventStatus { DRAFT, PUBLISHED, CANCELLED, COMPLETED }
    public enum SessionStatus { SCHEDULED, CANCELLED, COMPLETED }
    public enum SeatCategory { STANDARD, PREMIUM, VIP }
    public enum BookingStatus { CONFIRMED, CANCELLED }
    public enum TicketStatus { VALID, CANCELLED }
}
