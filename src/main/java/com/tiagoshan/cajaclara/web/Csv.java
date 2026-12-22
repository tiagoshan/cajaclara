package com.tiagoshan.cajaclara.web;

/** CSV separado por punto y coma, como lo abre Excel en español. */
final class Csv {

    private Csv() {
    }

    static String celda(Object valor) {
        String texto = valor == null ? "" : valor.toString();
        // un texto que empieza así se ejecutaría como fórmula al abrirlo en una hoja de cálculo
        if (!texto.isEmpty() && "=+-@\t\r".indexOf(texto.charAt(0)) >= 0) {
            texto = "'" + texto;
        }
        return "\"" + texto.replace("\"", "\"\"") + "\"";
    }

    static String fila(Object... valores) {
        return java.util.Arrays.stream(valores).map(Csv::celda)
                .collect(java.util.stream.Collectors.joining(";")) + "\r\n";
    }
}
