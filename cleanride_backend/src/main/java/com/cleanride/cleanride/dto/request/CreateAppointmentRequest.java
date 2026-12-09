package com.cleanride.cleanride.dto.request;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor

public class CreateAppointmentRequest {
    @NotNull(message = "autó megadása kötelezö")
    private Integer vehicleId;

    @NotNull(message = "az időpont megadása kötelező")
    @Future(message = "az időpont a jövőben legyen")
    private LocalDateTime appointmentDateTime;

    @NotEmpty(message = "legalább egy szolgáltatást ki kell választani")
    private List<Integer> serviceIds;


    private Integer workerId;

    private String notes;
}