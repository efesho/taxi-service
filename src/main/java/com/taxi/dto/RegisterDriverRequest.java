package com.taxi.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegisterDriverRequest {

    @NotBlank
    @Email
    private String email;
    @NotBlank
    @Size(min = 8)
    private String password;
    @NotBlank
    private String fullName;
    @NotBlank
    @Pattern(regexp = "^\\+?[0-9]{10,15}$")
    private String phone;
    @NotBlank
    private String licenseNumber;
    @NotBlank
    private String carModel;
    @NotBlank
    private String carPlate;
}
