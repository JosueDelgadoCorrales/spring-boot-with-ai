package dev.josuedelgado.springBootIA.handlers.commands;

import dev.josuedelgado.springBootIA.api.responses.AppointmentResponse;
import dev.josuedelgado.springBootIA.handlers.AppointmentMemoryStore;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ScheduleAppointmentHandlerImpl implements ScheduleAppointmentHandler{

    private final AppointmentMemoryStore store;

    public ScheduleAppointmentHandlerImpl(AppointmentMemoryStore store) {
        this.store = store;
    }

    @Override
    public Result handle(Command command){


        if(store.existsByDateTime(command.dateTime())) {
            return new Result.SlotUnavailable(command.dateTime());
        }


        UUID id = UUID.randomUUID();
        store.save(new AppointmentResponse(id, command.patientId(), command.dateTime(), command.reason()));


        return new Result.Scheduled(
                id,
                command.patientId(),
                command.dateTime(),
                command.reason()
        );
    }
}
