package com.cleanride.cleanride.service;

import com.cleanride.cleanride.entity.Worker;
import com.cleanride.cleanride.repository.WorkerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.time.LocalTime;

@Component
@RequiredArgsConstructor
public class ShopHoursChecker implements ApplicationRunner {

    private final WorkerRepository workerRepository;
    private final ShopHoursService shopHoursService;

    @Override
    public void run(ApplicationArguments args) {
        LocalTime opening = shopHoursService.getOpening();
        LocalTime closing = shopHoursService.getClosing();

        for (Worker worker : workerRepository.getAllWorkers()) {
            boolean outsideShopHours = worker.getWorkStart().isBefore(opening)
                    || worker.getWorkEnd().isAfter(closing);

            if (outsideShopHours) {
                throw new IllegalStateException("A munkatárs műszakja kívül esik a nyitvatartáson ("
                        + opening + "-" + closing + "): "
                        + worker.getFirstName() + " " + worker.getLastName()
                        + " (id " + worker.getId() + "), "
                        + worker.getWorkStart() + "-" + worker.getWorkEnd());
            }
        }
    }
}
