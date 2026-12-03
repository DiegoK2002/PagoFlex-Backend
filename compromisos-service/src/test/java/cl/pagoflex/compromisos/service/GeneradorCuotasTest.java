
package cl.pagoflex.compromisos.service;

import cl.pagoflex.compromisos.model.Compromiso;
import cl.pagoflex.compromisos.model.CuotaCompromiso;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GeneradorCuotasTest {

    private Compromiso crearCompromiso(
            String monto,
            int cantidad,
            LocalDate vencimiento
    ) {
        Compromiso compromiso = new Compromiso();
        compromiso.setIdCompromiso(1L);
        compromiso.setIdUsuario(2L);
        compromiso.setIdEmpresa(3L);
        compromiso.setNombre("Compromiso de prueba");
        compromiso.setMonto(new BigDecimal(monto));
        compromiso.setFechaVencimiento(vencimiento);
        compromiso.setTotalCuotas(cantidad);
        return compromiso;
    }

    @Test
    void pagoUnicoNoGeneraCuotas() {
        Compromiso compromiso = crearCompromiso(
                "50000.00",
                1,
                LocalDate.of(2027, 1, 15)
        );

        List<CuotaCompromiso> cuotas =
                GeneradorCuotas.generar(compromiso);

        assertTrue(cuotas.isEmpty());
    }

    @Test
    void tresCuotasDistribuyenMontoExactamente() {
        Compromiso compromiso = crearCompromiso(
                "100000.00",
                3,
                LocalDate.of(2027, 1, 15)
        );

        List<CuotaCompromiso> cuotas =
                GeneradorCuotas.generar(compromiso);

        assertEquals(3, cuotas.size());
        assertEquals(
                new BigDecimal("33333.34"),
                cuotas.get(0).getMonto()
        );
        assertEquals(
                new BigDecimal("33333.33"),
                cuotas.get(1).getMonto()
        );
        assertEquals(
                new BigDecimal("33333.33"),
                cuotas.get(2).getMonto()
        );

        BigDecimal total = cuotas.stream()
                .map(CuotaCompromiso::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        assertEquals(0, total.compareTo(compromiso.getMonto()));
    }

    @Test
    void cincoCuotasTienenNumeracionYFechasCorrectas() {
        Compromiso compromiso = crearCompromiso(
                "100000.00",
                5,
                LocalDate.of(2027, 1, 31)
        );

        List<CuotaCompromiso> cuotas =
                GeneradorCuotas.generar(compromiso);

        assertEquals(5, cuotas.size());

        for (int i = 0; i < cuotas.size(); i++) {
            assertEquals(i + 1, cuotas.get(i).getNumeroCuota());
            assertEquals(1L, cuotas.get(i).getIdCompromiso());
            assertEquals("PENDIENTE", cuotas.get(i).getEstado());
        }

        assertEquals(
                LocalDate.of(2027, 2, 28),
                cuotas.get(1).getFechaVencimiento()
        );
        assertEquals(
                LocalDate.of(2027, 3, 31),
                cuotas.get(2).getFechaVencimiento()
        );
        assertEquals(
                LocalDate.of(2027, 4, 30),
                cuotas.get(3).getFechaVencimiento()
        );
    }

    @Test
    void doceCuotasConservanMontoYOrden() {
        Compromiso compromiso = crearCompromiso(
                "120000.00",
                12,
                LocalDate.of(2027, 1, 10)
        );

        List<CuotaCompromiso> cuotas =
                GeneradorCuotas.generar(compromiso);

        assertEquals(12, cuotas.size());

        BigDecimal total = BigDecimal.ZERO;

        for (int i = 0; i < cuotas.size(); i++) {
            CuotaCompromiso cuota = cuotas.get(i);

            assertEquals(i + 1, cuota.getNumeroCuota());
            assertEquals(
                    compromiso.getFechaVencimiento().plusMonths(i),
                    cuota.getFechaVencimiento()
            );

            total = total.add(cuota.getMonto());
        }

        assertEquals(0, total.compareTo(compromiso.getMonto()));
    }
}
