
package cl.pagoflex.compromisos.service;

import cl.pagoflex.compromisos.model.Compromiso;
import cl.pagoflex.compromisos.model.CuotaCompromiso;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class GeneradorCuotas {

    private GeneradorCuotas() {
    }

    public static List<CuotaCompromiso> generar(
            Compromiso compromiso
    ) {
        if (compromiso == null
                || compromiso.getIdCompromiso() == null
                || compromiso.getMonto() == null
                || compromiso.getFechaVencimiento() == null) {
            throw new IllegalArgumentException(
                    "Los datos del compromiso son invalidos"
            );
        }

        int cantidad = compromiso.getTotalCuotas();

        if (cantidad < 1 || cantidad > 120) {
            throw new IllegalArgumentException(
                    "La cantidad de cuotas es invalida"
            );
        }

        if (cantidad == 1) {
            return List.of();
        }

        BigDecimal montoTotal = compromiso.getMonto();

        BigInteger centavos;

        try {
            centavos = montoTotal
                    .movePointRight(2)
                    .toBigIntegerExact();
        } catch (ArithmeticException error) {
            throw new IllegalArgumentException(
                    "El monto admite como maximo dos decimales",
                    error
            );
        }

        BigInteger divisor = BigInteger.valueOf(cantidad);

        BigInteger[] division = centavos.divideAndRemainder(
                divisor
        );

        BigInteger montoBase = division[0];
        int sobrantes = division[1].intValueExact();

        if (montoBase.signum() <= 0) {
            throw new IllegalArgumentException(
                    "El monto no permite generar cuotas positivas"
            );
        }

        LocalDate primerVencimiento =
                compromiso.getFechaVencimiento();

        List<CuotaCompromiso> cuotas = new ArrayList<>();

        for (int indice = 0; indice < cantidad; indice++) {
            BigInteger montoCuota = montoBase;

            if (indice < sobrantes) {
                montoCuota = montoCuota.add(BigInteger.ONE);
            }

            CuotaCompromiso cuota = new CuotaCompromiso();

            cuota.setIdCompromiso(
                    compromiso.getIdCompromiso()
            );

            cuota.setNumeroCuota(indice + 1);

            cuota.setMonto(
                    new BigDecimal(montoCuota, 2)
            );

            cuota.setFechaVencimiento(
                    primerVencimiento.plusMonths(indice)
            );

            cuota.setEstado("PENDIENTE");

            cuotas.add(cuota);
        }

        return cuotas;
    }
}
