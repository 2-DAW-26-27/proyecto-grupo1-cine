package org.alixar.daw2.plataforma_de_cine.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterForm {

    @NotBlank(message = "{msg.user.email.notEmpty}")
    @Email(message = "{msg.user.email.invalid}")
    @Size(max = 100, message = "{msg.user.email.size}")
    private String email;

    @NotBlank(message = "{msg.user.password.notEmpty}")
    @Size(min = 8, message = "{msg.user.password.size}")
    private String password;

    @NotBlank(message = "{msg.user.firstName.notEmpty}")
    @Size(max = 50, message = "{msg.user.firstName.size}")
    private String firstName;

    @NotBlank(message = "{msg.user.lastName.notEmpty}")
    @Size(max = 50, message = "{msg.user.lastName.size}")
    private String lastName;
}