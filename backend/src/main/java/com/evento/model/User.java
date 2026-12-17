package com.evento.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.evento.model.Types.*;

@Entity
@Table(name="users")
public class User extends Identified {
    public String email;
    public String name;
    public String passwordHash;
    @Enumerated(EnumType.STRING) public Role role;
}
