package com.daena.backend.contact.model;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "contact_messages", indexes = {
    @Index(name = "idx_contact_created", columnList = "created_at"),
    @Index(name = "idx_contact_status",  columnList = "status"),
    @Index(name = "idx_contact_email",   columnList = "email")
})
public class ContactMessage {

    @Id
    @GeneratedValue
    @UuidGenerator
    @Column(updatable = false, nullable = false, columnDefinition = "uuid")
    private UUID id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, length = 255)
    private String email;

    @Column(length = 30)
    private String phone;

    @Column(nullable = false, length = 100)
    private String subject;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Status status = Status.UNREAD;

    @Column(name = "admin_notes", columnDefinition = "TEXT")
    private String adminNotes;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    public enum Status { UNREAD, READ, REPLIED, ARCHIVED }

    public ContactMessage() {}

    // ── Getters & Setters ─────────────────────────────────────────────────

    public UUID getId()                     { return id; }
    public void setId(UUID id)              { this.id = id; }

    public String getName()                 { return name; }
    public void setName(String name)        { this.name = name; }

    public String getEmail()                { return email; }
    public void setEmail(String email)      { this.email = email; }

    public String getPhone()                { return phone; }
    public void setPhone(String phone)      { this.phone = phone; }

    public String getSubject()              { return subject; }
    public void setSubject(String subject)  { this.subject = subject; }

    public String getMessage()              { return message; }
    public void setMessage(String message)  { this.message = message; }

    public Status getStatus()               { return status; }
    public void setStatus(Status status)    { this.status = status; }

    public String getAdminNotes()                   { return adminNotes; }
    public void setAdminNotes(String adminNotes)    { this.adminNotes = adminNotes; }

    public LocalDateTime getCreatedAt()             { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getReadAt()                { return readAt; }
    public void setReadAt(LocalDateTime readAt)     { this.readAt = readAt; }
}
