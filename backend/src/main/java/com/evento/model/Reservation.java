package com.evento.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.evento.model.Types.*;

@Entity
@Table(name="reservations")
public class Reservation extends Identified {
    @ManyToOne public User customer;
    @ManyToOne public ShowSession session;
    @Enumerated(EnumType.STRING) public BookingStatus status;
    public BigDecimal total;
    public LocalDateTime createdAt;
}
