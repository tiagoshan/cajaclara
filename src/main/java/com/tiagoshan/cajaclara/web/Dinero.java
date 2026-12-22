package com.tiagoshan.cajaclara.web;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import org.springframework.stereotype.Component;

/** Formato de dinero para las pantallas; desde Thymeleaf: {@code ${@dinero.formato(valor)}}. */
@Component("dinero")
public class Dinero {

    public String formato(BigDecimal valor) {
        NumberFormat formato = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO"));
        formato.setMaximumFractionDigits(2);
        return "$ " + formato.format(valor);
    }
}
