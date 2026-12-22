package com.tiagoshan.cajaclara.ventas;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record Anulacion(@NotBlank @Size(max = 200) String motivo) {
}
