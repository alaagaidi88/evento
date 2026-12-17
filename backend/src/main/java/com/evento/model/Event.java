package com.evento.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.evento.model.Types.*;

@Entity
@Table(name="events")
public class Event extends Identified {
    @ManyToOne public User organizer;
    public String title;
    public String description;
    @Enumerated(EnumType.STRING) public EventCategory category;
    public int duration;
    public String posterUrl;
    @Enumerated(EnumType.STRING) public EventStatus status;
}
