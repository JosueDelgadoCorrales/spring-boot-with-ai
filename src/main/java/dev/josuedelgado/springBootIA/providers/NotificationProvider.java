package dev.josuedelgado.springBootIA.providers;

import java.time.LocalDateTime;
import java.util.UUID;

public interface NotificationProvider {

    void notifySchedule(Confirmation confirmation);

    record Confirmation(UUID appointmentId, UUID patientId, LocalDateTime dateTime) {}
}
