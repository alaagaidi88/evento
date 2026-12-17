package com.evento.model;

import jakarta.persistence.*;

@MappedSuperclass
public abstract class Identified {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    public Long id;
}
