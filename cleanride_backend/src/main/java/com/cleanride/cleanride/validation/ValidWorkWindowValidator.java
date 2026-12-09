package com.cleanride.cleanride.validation;

import com.cleanride.cleanride.service.ShopHoursService;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import lombok.RequiredArgsConstructor;

import java.time.LocalTime;

@RequiredArgsConstructor
public class ValidWorkWindowValidator implements ConstraintValidator<ValidWorkWindow, WorkWindow> {

    private static final int SLOT_MINUTES = 30;

    private final ShopHoursService shopHoursService;

    @Override
    public boolean isValid(WorkWindow window, ConstraintValidatorContext context) {
        LocalTime start = window.getWorkStart();
        LocalTime end = window.getWorkEnd();

        if (start == null || end == null) {
            return true;   // @NotNull reports these
        }
        if (!start.isBefore(end)) {
            return fail(context, "A műszak kezdete a végénél korábbi legyen");
        }

        LocalTime opening = shopHoursService.getOpening();
        LocalTime closing = shopHoursService.getClosing();
        if (start.isBefore(opening) || end.isAfter(closing)) {
            return fail(context, "A műszaknak a nyitvatartáson belül kell lennie ("
                    + opening + "-" + closing + ")");
        }
        if (!onSlotGrid(start) || !onSlotGrid(end)) {
            return fail(context, "A műszak kezdete és vége 30 perces egységre essen");
        }
        return true;
    }

    private boolean onSlotGrid(LocalTime time) {
        return time.getSecond() == 0 && time.getNano() == 0 && time.getMinute() % SLOT_MINUTES == 0;
    }


    private boolean fail(ConstraintValidatorContext context, String message) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message)
                .addPropertyNode("workEnd")
                .addConstraintViolation();
        return false;
    }
}