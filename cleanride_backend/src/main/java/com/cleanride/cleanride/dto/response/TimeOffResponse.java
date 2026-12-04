package com.cleanride.cleanride.dto.response;

import lombok.*;

        import java.time.LocalDate;

@Getter
@Setter
@AllArgsConstructor
@Builder
public class TimeOffResponse {
    private Integer id;
    private Integer workerId;
    private LocalDate startDate;
    private LocalDate endDate;  /** null ha open-ended */
    private Boolean noEndDate;  /** true = nincsen neki még end_datje , az admin nem endelte */
    private String reason;
}
