package com.evento.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.evento.model.Types.*;

@Entity
@Table(name="tickets")
public class Ticket extends Identified {
    @ManyToOne public ReservationSeat reservationSeat;
    public String code;
    @Enumerated(EnumType.STRING) public TicketStatus status;
}
