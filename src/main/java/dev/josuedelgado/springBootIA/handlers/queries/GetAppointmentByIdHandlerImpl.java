package dev.josuedelgado.springBootIA.handlers.queries;


import dev.josuedelgado.springBootIA.handlers.AppointmentMemoryStore;
import dev.josuedelgado.springBootIA.persistence.repositories.AppointmentRepository;
import org.springframework.stereotype.Component;

@Component
public class GetAppointmentByIdHandlerImpl implements  GetAppointmentByIdHandler{

    private final AppointmentRepository repository;

    public GetAppointmentByIdHandlerImpl(AppointmentRepository repository) {
        this.repository = repository;
    }

    @Override
    public Result handle(Query query){
        return repository.findById(query.id())
                .<Result>map(a ->
                        new Result.Found(a.getId(), a.getPatientId(), a.getDateTime(), a.getReason()))
                .orElseGet(() -> new Result.NotFound(query.id()));
    }

}
