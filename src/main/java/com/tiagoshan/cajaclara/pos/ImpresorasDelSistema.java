package com.tiagoshan.cajaclara.pos;

import com.tiagoshan.cajaclara.comun.ConflictoException;
import java.util.Arrays;
import java.util.List;
import javax.print.DocFlavor;
import javax.print.PrintException;
import javax.print.PrintService;
import javax.print.PrintServiceLookup;
import javax.print.SimpleDoc;
import org.springframework.stereotype.Component;

@Component
class ImpresorasDelSistema implements Impresoras {

    @Override
    public List<String> nombres() {
        return Arrays.stream(PrintServiceLookup.lookupPrintServices(null, null)).map(PrintService::getName).toList();
    }

    @Override
    public void enviar(String nombre, byte[] datos) {
        PrintService impresora = Arrays.stream(PrintServiceLookup.lookupPrintServices(null, null))
                .filter(s -> s.getName().equals(nombre)).findFirst()
                .orElseThrow(() -> new ConflictoException("La impresora " + nombre + " no está conectada"));
        try {
            impresora.createPrintJob().print(new SimpleDoc(datos, DocFlavor.BYTE_ARRAY.AUTOSENSE, null), null);
        } catch (PrintException e) {
            throw new ConflictoException("No se pudo imprimir en " + nombre + ". Revisa que esté encendida.");
        }
    }
}
