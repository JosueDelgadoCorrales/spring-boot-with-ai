package dev.josuedelgado.springBootIA.api.controllers;

import dev.josuedelgado.springBootIA.api.requests.CreateAppointmentRequest;
import dev.josuedelgado.springBootIA.api.responses.AppointmentResponse;
import dev.josuedelgado.springBootIA.handlers.commands.ScheduleAppointmentHandler;
import dev.josuedelgado.springBootIA.handlers.queries.GetAppointmentByIdHandler;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/appointments")
public class AppointmentController {

    private final ScheduleAppointmentHandler scheduleAppointmentHandler;
    private final GetAppointmentByIdHandler getAppointmentByIdHandler;

    private final Map<UUID, AppointmentResponse> store = new ConcurrentHashMap<>();

    public AppointmentController(ScheduleAppointmentHandler scheduleAppointmentHandler, GetAppointmentByIdHandler getAppointmentByIdHandler) {
        this.scheduleAppointmentHandler = scheduleAppointmentHandler;
        this.getAppointmentByIdHandler = getAppointmentByIdHandler;
    }

    @PostMapping
    public ResponseEntity<AppointmentResponse> schedule(
            @Valid @RequestBody CreateAppointmentRequest request
    ) {
        ScheduleAppointmentHandler.Command command = new ScheduleAppointmentHandler.Command(
                request.patientId(),
                request.dateTime(),
                request.reason()
        );
        ScheduleAppointmentHandler.Result result = scheduleAppointmentHandler.handle(command);
        return switch (result) {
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
    ) {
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

    @GetMapping("/{id}")
    public ResponseEntity<AppointmentResponse> getAppointment(@PathVariable UUID id) {
        GetAppointmentByIdHandler.Query query = new GetAppointmentByIdHandler.Query(id);
        GetAppointmentByIdHandler.Result result = getAppointmentByIdHandler.handle(query);
        return switch (result) {
            case GetAppointmentByIdHandler.Result.Found found ->
                    ResponseEntity.ok(
                            new AppointmentResponse(found.id(), found.patientId(), found.dateTime(), found.reason())
                    );
            case GetAppointmentByIdHandler.Result.NotFound _ ->
                    ResponseEntity.notFound().build();
        };
    }
}
