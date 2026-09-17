package dev.josuedelgado.springBootIA.api.controllers;

import dev.josuedelgado.springBootIA.api.requests.CreateAppointmentRequest;
import dev.josuedelgado.springBootIA.api.responses.AppointmentResponse;
import dev.josuedelgado.springBootIA.handlers.commands.ScheduleAppointmentHandler;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    private final Map<UUID, AppointmentResponse> store = new ConcurrentHashMap<>();

    @PostMapping
    public ResponseEntity<AppointmentResponse> schedule(
           @Valid @RequestBody CreateAppointmentRequest request
    ){
        ScheduleAppointmentHandler.Command command = new ScheduleAppointmentHandler.Command(
          request.patientId(),
          request.dateTime(),
          request.reason()
        );
        ScheduleAppointmentHandler.Result result = resolve(command);
        return switch (result){
            case ScheduleAppointmentHandler.Result.Scheduled scheduled -> {
                AppointmentResponse response = new AppointmentResponse(
                        scheduled.id(),
                        scheduled.patientId(),
                        scheduled.dateTime(),
                        scheduled.reason()
                );
                yield ResponseEntity.created(URI.create("/appointments/" + scheduled.id())).body(response);
            }
            case ScheduleAppointmentHandler.Result.SlotUnavailable slotUnavailable -> {
                yield ResponseEntity.status(HttpStatus.CONFLICT).build();
            }
        };
    }

    private ScheduleAppointmentHandler.Result resolve(
            ScheduleAppointmentHandler.Command command
    ){
        if (store.values().stream()
                .anyMatch(a -> a.dateTime().equals(command.dateTime()))) {
            return new ScheduleAppointmentHandler.Result.SlotUnavailable(command.dateTime());
        } else {
            UUID id = UUID.randomUUID();
            AppointmentResponse appointment = new AppointmentResponse(
                    id,
                    command.patientId(),
                    command.dateTime(),
                    command.reason()
            );
            store.put(id, appointment);
            return new ScheduleAppointmentHandler.Result.Scheduled(
                    id,
                    command.patientId(),
                    command.dateTime(),
                    command.reason()
            );
    }


}
}
