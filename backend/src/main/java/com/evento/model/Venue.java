package com.evento.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.evento.model.Types.*;

@Entity
@Table(name="venues")
public class Venue extends Identified {
    public String name;
    @Enumerated(EnumType.STRING) public VenueType type;
    public String address;
    public String description;
    public int capacity;
    @Enumerated(EnumType.STRING) public VenueStatus status;
    public String imageUrl;
    public String equipment;
    public BigDecimal hirePrice;
}
