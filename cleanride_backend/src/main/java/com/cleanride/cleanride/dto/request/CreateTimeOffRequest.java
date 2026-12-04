package com.cleanride.cleanride.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CreateTimeOffRequest {

    @NotNull(message = "a szabadság kezdete kötelező")
    private LocalDate startDate;

    /** opcionális: ha nem tudja a dolgozo meddig van el(táppénz) = üresen lehet hagyni igy open ended lesz amit majd az admin tudd le zárni  */
    private LocalDate endDate;

    @Size(max = 500, message = "az indoklás legfeljebb 500 karakter lehet")
    private String reason;
}