package use_case.availability;

import java.time.LocalDate;

public interface AvailabilityInputBoundary {
    void load(LocalDate firstDay);
    void save(AvailabilityInputData request);
}
