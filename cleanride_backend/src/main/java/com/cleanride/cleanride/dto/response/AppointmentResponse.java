package com.cleanride.cleanride.dto.response;

import com.cleanride.cleanride.entity.enums.Status;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@Builder
public class AppointmentResponse {
    private Integer id;
    private LocalDateTime appointmentDateTime;
    private LocalDateTime endDateTime;
    private Status status;
    private Integer totalPrice;
    private String workerFirstName;
    private String vehicleLicensePlate;
    private List<AppointmentServiceItemResponse> services;
    private String notes;
}