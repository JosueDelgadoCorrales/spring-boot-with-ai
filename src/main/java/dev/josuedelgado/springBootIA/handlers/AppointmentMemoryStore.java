package dev.josuedelgado.springBootIA.handlers;

import dev.josuedelgado.springBootIA.api.responses.AppointmentResponse;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class AppointmentMemoryStore {
    private final Map<UUID, AppointmentResponse> appointments = new ConcurrentHashMap<>();

    //save
    public void save(AppointmentResponse appointment){
        appointments.put(appointment.id(), appointment);
    }
    //findById
    public Optional<AppointmentResponse> findById(UUID id){
        return Optional.ofNullable(appointments.get(id));
    }
    //existsByDateTime
    public boolean existsByDateTime(LocalDateTime dateTime){
        return appointments.values().stream()
                .anyMatch(appointment -> appointment.dateTime().equals(dateTime));
    }


}
