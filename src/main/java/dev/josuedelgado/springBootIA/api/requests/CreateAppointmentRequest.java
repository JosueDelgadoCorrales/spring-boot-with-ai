package dev.josuedelgado.springBootIA.api.requests;


import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;
import java.util.UUID;

//patientId, dateTime, reason
public record CreateAppointmentRequest(
        @NotNull UUID patientId,
        @NotNull @Future LocalDateTime dateTime,
        String reason

) {
}
