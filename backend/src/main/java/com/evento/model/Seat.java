package com.evento.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.evento.model.Types.*;

@Entity
@Table(name="seats")
public class Seat extends Identified {
    @ManyToOne public Venue venue;
    public String rowLabel;
    public int seatNumber;
    @Enumerated(EnumType.STRING) public SeatCategory category;
    public BigDecimal priceOverride;
}
