package com.evento.service;

import com.evento.dto.Api.*;
import com.evento.model.*;
import java.math.BigDecimal;

final class Views {
    private Views() {}
    static VenueView venue(Venue v) {
        return new VenueView(v.id,v.name,v.type,v.address,v.description,v.capacity,v.status,v.imageUrl,v.equipment,v.hirePrice);
    }
    static EventView event(Event e) {
        return new EventView(e.id,e.title,e.description,e.category,e.organizer.id,e.organizer.name,e.duration,e.posterUrl,e.status);
    }
    static SessionView session(ShowSession s) {
        return new SessionView(s.id,s.event.id,s.event.title,s.venue.id,s.venue.name,s.startsAt,s.endsAt,s.status,s.standard,s.premium,s.vip);
    }
    static SeatView seat(Seat s, BigDecimal price, boolean available) {
        return new SeatView(s.id,s.venue.id,s.rowLabel,s.seatNumber,s.category,s.priceOverride,price,available);
    }
    static String label(Seat seat) { return seat.rowLabel + "-" + seat.seatNumber; }
}
