package com.agropulso.web.dto.property;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PropertyRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 255) String address,
        @Size(max = 120) String city,
        @Size(max = 2) String state
) {}
