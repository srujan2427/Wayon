package com.wayon.service;

import com.wayon.entity.Driver;
import com.wayon.entity.Vehicle;
import com.wayon.exception.ApiException;
import com.wayon.repository.DriverRepository;
import com.wayon.repository.VehicleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DriverDispatchService {

    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;

    public DriverDispatchService(VehicleRepository vehicleRepository, DriverRepository driverRepository) {
        this.vehicleRepository = vehicleRepository;
        this.driverRepository = driverRepository;
    }

    @Transactional
    public Vehicle assignAvailableVehicle(Long categoryId) {
        List<Vehicle> available = vehicleRepository.findAvailableVehiclesForUpdate(categoryId, Driver.Status.AVAILABLE);
        if (available.isEmpty()) {
            throw new ApiException(HttpStatus.CONFLICT, "NO_DRIVERS_AVAILABLE",
                    "All demo drivers in this vehicle category are currently assigned to active rides. Please try another category or complete an ongoing ride.");
        }
        Vehicle selected = available.get(0);
        Driver driver = selected.getDriver();
        driver.setStatus(Driver.Status.ON_RIDE);
        driverRepository.save(driver);
        return selected;
    }

    @Transactional
    public void releaseDriver(Long driverId, boolean incrementTrips) {
        Driver driver = driverRepository.findByIdForUpdate(driverId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "DRIVER_NOT_FOUND", "Assigned driver record not found."));
        driver.setStatus(Driver.Status.AVAILABLE);
        if (incrementTrips) {
            driver.setTotalTrips(driver.getTotalTrips() + 1);
        }
        driverRepository.save(driver);
    }
}
