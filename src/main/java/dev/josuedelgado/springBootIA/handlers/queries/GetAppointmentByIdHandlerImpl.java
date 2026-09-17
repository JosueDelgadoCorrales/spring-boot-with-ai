package dev.josuedelgado.springBootIA.handlers.queries;


import dev.josuedelgado.springBootIA.handlers.AppointmentMemoryStore;
import org.springframework.stereotype.Component;

@Component
public class GetAppointmentByIdHandlerImpl implements  GetAppointmentByIdHandler{

    private final AppointmentMemoryStore store;

    public GetAppointmentByIdHandlerImpl(AppointmentMemoryStore store) {
        this.store = store;
    }

    @Override
    public Result handle(Query query){
        return store.findById(query.id())
                .<Result>map(a ->
                        new Result.Found(a.id(), a.patientId(), a.dateTime(), a.reason()))
                .orElseGet(() -> new Result.NotFound(query.id()));
    }

}
