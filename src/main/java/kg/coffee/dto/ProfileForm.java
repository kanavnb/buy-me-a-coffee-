package kg.coffee.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProfileForm {

    @NotBlank
    @Size(max = 60)
    private String displayName;

    @Size(max = 500)
    private String bio;

    @NotNull
    @DecimalMin(value = "10", message = "must be at least 10")
    @DecimalMax(value = "10000", message = "must be at most 10 000")
    @Digits(integer = 8, fraction = 2)
    private BigDecimal coffeePrice;

    @DecimalMin(value = "100", message = "must be at least 100")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal monthlyGoal;
}
