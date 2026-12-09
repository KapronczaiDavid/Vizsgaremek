package com.cleanride.cleanride.service;

import com.cleanride.cleanride.repository.ShopHoursRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalTime;

@Service
@RequiredArgsConstructor
public class ShopHoursService {

    private final ShopHoursRepository shopHoursRepository;

    public LocalTime getOpening() {
        return shopHoursRepository.getShopHours()[0];
    }

    public LocalTime getClosing() {
        return shopHoursRepository.getShopHours()[1];
    }
}
