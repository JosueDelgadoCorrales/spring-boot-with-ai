package dev.josuedelgado.springBootIA.handlers.commands;

import dev.josuedelgado.springBootIA.api.responses.AppointmentResponse;
import dev.josuedelgado.springBootIA.handlers.AppointmentMemoryStore;
import dev.josuedelgado.springBootIA.persistence.model.AppointmentEntity;
import dev.josuedelgado.springBootIA.persistence.repositories.AppointmentRepository;
import dev.josuedelgado.springBootIA.providers.NotificationProvider;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ScheduleAppointmentHandlerImpl implements ScheduleAppointmentHandler {

    private final AppointmentRepository repository;
    private final NotificationProvider notificationProvider;

    public ScheduleAppointmentHandlerImpl(AppointmentRepository repository, NotificationProvider notificationProvider) {
        this.repository = repository;
        this.notificationProvider = notificationProvider;
    }

    @Override
    public Result handle(Command command) {


        if (repository.existsByDateTime(command.dateTime())) {
            return new Result.SlotUnavailable(command.dateTime());
        }

        var saved = repository.save(new AppointmentEntity(
                command.patientId(),
                command.dateTime(),
                command.reason()
        ));

        notificationProvider.notifySchedule(
                new NotificationProvider.Confirmation(saved.getId(), saved.getPatientId(), saved.getDateTime())
        );
        return new Result.Scheduled(
                saved.getId(),
                saved.getPatientId(),
                saved.getDateTime(),
                saved.getReason()
        );
    }
}
