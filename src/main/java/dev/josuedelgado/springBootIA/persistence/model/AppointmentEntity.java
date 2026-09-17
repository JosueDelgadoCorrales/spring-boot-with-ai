package dev.josuedelgado.springBootIA.persistence.model;


import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "appointments")
public class AppointmentEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    private UUID patientId;
    private LocalDateTime dateTime;
    private String reason;

    public AppointmentEntity(){
    }

    public AppointmentEntity(UUID patientId, LocalDateTime dateTime, String reason) {
        this.patientId = patientId;
        this.dateTime = dateTime;
        this.reason = reason;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPatientId() {
        return patientId;
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }

    public String getReason() {
        return reason;
    }
}
