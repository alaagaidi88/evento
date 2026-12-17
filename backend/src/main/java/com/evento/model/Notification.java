package com.evento.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.evento.model.Types.*;

@Entity
@Table(name="notifications")
public class Notification extends Identified {
    @ManyToOne public User user;
    public String message;
    public LocalDateTime createdAt;
    public LocalDateTime readAt;
}
