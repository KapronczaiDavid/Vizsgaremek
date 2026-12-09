package com.cleanride.cleanride.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;


@Getter
@Setter
@AllArgsConstructor
@Builder
public class AppointmentServiceItemResponse {
    private String name;
    private Integer price;
}
