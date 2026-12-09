package com.cleanride.cleanride.validation;

import java.time.LocalTime;

public interface WorkWindow {
    LocalTime getWorkStart();
    LocalTime getWorkEnd();
}