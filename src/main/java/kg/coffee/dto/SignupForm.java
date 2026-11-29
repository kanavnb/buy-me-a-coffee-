package kg.coffee.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class SignupForm {

    @NotBlank
    @Email
    @Size(max = 120)
    private String email;

    @NotBlank
    @Size(min = 8, max = 72, message = "must be 8-72 characters")
    private String password;

    @NotBlank
    @Size(max = 60)
    private String displayName;

    @NotBlank
    @Pattern(regexp = "[a-z0-9](?:[a-z0-9-]{1,28})[a-z0-9]", message = "3-30 characters: lowercase letters, digits and dashes")
    private String slug;

    @NotNull
    @DecimalMin(value = "10", message = "must be at least 10")
    @DecimalMax(value = "10000", message = "must be at most 10 000")
    @Digits(integer = 8, fraction = 2)
    private BigDecimal coffeePrice = new BigDecimal("150");
}
