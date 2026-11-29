package kg.coffee.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class SupportForm {

    @NotBlank
    @Size(max = 60)
    private String supporterName;

    @Size(max = 500)
    private String message;

    @NotNull
    @Min(1)
    @Max(10)
    private Integer coffees = 1;

    /** Only the creator sees the message. */
    private boolean privateMessage;
}
