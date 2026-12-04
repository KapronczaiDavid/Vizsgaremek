package com.cleanride.cleanride.dto.request;

import com.cleanride.cleanride.validation.StrongPassword;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ResetWorkerPasswordRequest {

    @NotBlank(message = "jelszó megadása kötelező")
    @StrongPassword
    private String password;
}
