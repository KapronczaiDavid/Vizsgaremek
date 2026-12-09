package com.cleanride.cleanride.dto.request;

import com.cleanride.cleanride.validation.StrongPassword;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import com.cleanride.cleanride.validation.ValidWorkWindow;
import com.cleanride.cleanride.validation.WorkWindow;
import lombok.*;

import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ValidWorkWindow
public class CreateWorkerRequest implements WorkWindow {

    @NotBlank(message = "a keresztnév megadása kötelező")
    @Size(max = 50, message = "a keresztnév legfeljebb 50 karakter lehet")
    private String firstName;

    @NotBlank(message = "a vezetéknév megadása kötelező")
    @Size(max = 50, message = "a vezetéknév legfeljebb 50 karakter lehet")
    private String lastName;

    @NotBlank(message = "a telefonszám megadása kötelező")
    @Size(max = 20, message = "a telefonszám legfeljebb 20 karakter lehet")
    private String phone;

    @NotBlank(message = "az email cím megadása kötelező")
    @Email(message = "Az email nem érvényes")
    @Size(max = 100, message = "az email cím legfeljebb 100 karakter lehet")
    private String email;

    @NotBlank(message = "jelszó megadása kötelező")
    @StrongPassword
    private String password;

    @NotNull(message = "a műszak kezdete kötelező")
    private LocalTime workStart;

    @NotNull(message = "a műszak vége kötelező")
    private LocalTime workEnd;
}
