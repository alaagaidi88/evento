package com.evento.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.evento.model.Types.*;

@Entity
@Table(name="sessions")
public class ShowSession extends Identified {
    @ManyToOne public Event event;
    @ManyToOne public Venue venue;
    public LocalDateTime startsAt;
    public LocalDateTime endsAt;
    @Enumerated(EnumType.STRING) public SessionStatus status;
    public BigDecimal standard;
    public BigDecimal premium;
    public BigDecimal vip;
}
