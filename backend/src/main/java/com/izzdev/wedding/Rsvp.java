package com.izzdev.wedding;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "rsvps", schema = "public")
public class Rsvp {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 30)
    private String phone;

    @Column(nullable = false)
    private boolean attending;

    @Column(nullable = false)
    private int pax;

    @Column(length = 500)
    private String message;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected Rsvp() {}

    public Rsvp(String name, String phone, boolean attending, int pax, String message) {
        this.name = name;
        this.phone = phone;
        this.attending = attending;
        this.pax = attending ? pax : 0;
        this.message = message;
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getPhone() { return phone; }
    public boolean isAttending() { return attending; }
    public int getPax() { return pax; }
    public String getMessage() { return message; }
    public Instant getCreatedAt() { return createdAt; }
}
