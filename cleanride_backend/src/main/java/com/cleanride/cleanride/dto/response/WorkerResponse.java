package com.cleanride.cleanride.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@Builder
public class WorkerResponse {
    private Integer id;
    private String firstName;
    private String lastName;
    private String phone;
    private String email;
    private String workStart; /**HH:mm */
    private String workEnd; /**HH:mm */
    private String token;
}
