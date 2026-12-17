package com.evento.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.evento.model.Types.*;

@Entity
@Table(name="reservation_seats")
public class ReservationSeat extends Identified {
    @ManyToOne public Reservation reservation;
    @ManyToOne public ShowSession session;
    @ManyToOne public Seat seat;
    public BigDecimal price;
    public LocalDateTime releasedAt;
}
