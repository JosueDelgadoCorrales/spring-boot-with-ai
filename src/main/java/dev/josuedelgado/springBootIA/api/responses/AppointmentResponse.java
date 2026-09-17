package dev.josuedelgado.springBootIA.api.responses;

import java.time.LocalDateTime;
import java.util.UUID;

//id, patientId, dateTime, reason
public record AppointmentResponse(
        UUID id,
        UUID patientId,
        LocalDateTime dateTime,
        String reason
) {
}
