package cl.pagoflex.compromisos.service;

import cl.pagoflex.compromisos.client.EmpresasClient;
import cl.pagoflex.compromisos.client.UsuariosClient;
import cl.pagoflex.compromisos.model.Compromiso;
import cl.pagoflex.compromisos.repository.CompromisoRepository;

import feign.FeignException;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import cl.pagoflex.compromisos.repository.CuotaCompromisoRepository;
import org.springframework.transaction.annotation.Transactional;
import cl.pagoflex.compromisos.model.CuotaCompromiso;


@Service
public class CompromisoService {

    
    private final CompromisoRepository compromisoRepository;
    private final CuotaCompromisoRepository cuotaRepository;
    private final EmpresasClient empresasClient;
    private final UsuariosClient usuariosClient;

    public CompromisoService(
            CompromisoRepository compromisoRepository,
            CuotaCompromisoRepository cuotaRepository,
            EmpresasClient empresasClient,
            UsuariosClient usuariosClient
    ) {
        this.compromisoRepository = compromisoRepository;
        this.cuotaRepository = cuotaRepository;
        this.empresasClient = empresasClient;
        this.usuariosClient = usuariosClient;
    }

    @Transactional
    public Compromiso registrar(Compromiso datos) {

        validarDatos(datos);
        validarUsuario(datos.getIdUsuario());
        validarEmpresa(datos.getIdEmpresa());

        Compromiso compromiso = new Compromiso();

        compromiso.setIdUsuario(datos.getIdUsuario());
        compromiso.setIdEmpresa(datos.getIdEmpresa());
        compromiso.setNombre(datos.getNombre().trim());
        compromiso.setMonto(datos.getMonto());
        compromiso.setFechaVencimiento(datos.getFechaVencimiento());
        compromiso.setTotalCuotas(datos.getTotalCuotas());
        compromiso.setEstado("PENDIENTE");
        compromiso.setActivo(true);


        
        Compromiso guardado = compromisoRepository.save(compromiso);

        if (guardado.getTotalCuotas() > 1) {
            cuotaRepository.saveAll(
                    GeneradorCuotas.generar(guardado)
            );
        }

        return guardado;

    }

    public List<Compromiso> listarTodos() {
        return compromisoRepository.findAll();
    }

    public Compromiso buscarPorId(Long id) {

        return compromisoRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Compromiso no encontrado"
                        )
                );
    }

    public List<Compromiso> listarPorUsuario(Long idUsuario) {
        return compromisoRepository.findByIdUsuario(idUsuario);
    }


    
    public Compromiso marcarComoPagado(Long id) {

        if (id == null || id <= 0L) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El identificador del compromiso es invalido"
            );
        }

        
Compromiso actual = buscarPorId(id);

if (Boolean.TRUE.equals(actual.getActivo())
        && "PENDIENTE".equalsIgnoreCase(actual.getEstado())) {

    if (actual.getTotalCuotas() > 1) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Este compromiso debe pagarse por cuotas"
        );
    }

    boolean existeAnterior =
            compromisoRepository.existeCompromisoAnteriorPendiente(
                    actual.getIdUsuario(),
                    actual.getIdEmpresa(),
                    actual.getFechaVencimiento(),
                    actual.getIdCompromiso()
            );

    if (existeAnterior) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Primero debe pagar el compromiso anterior de la misma empresa"
        );
    }
}

int actualizados =
        compromisoRepository.marcarComoPagadoSiPendiente(id);

Compromiso compromiso = buscarPorId(id);


        if (actualizados == 1) {
            return compromiso;
        }

        if (Boolean.TRUE.equals(compromiso.getActivo())
                && "PAGADO".equalsIgnoreCase(
                        compromiso.getEstado()
                )) {
            return compromiso;
        }

        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El compromiso no esta pendiente o esta inactivo"
        );
    }



    public Compromiso actualizar(Long id, Compromiso datos) {

        validarDatos(datos);
        validarUsuario(datos.getIdUsuario());
        validarEmpresa(datos.getIdEmpresa());

        Compromiso compromiso = buscarPorId(id);

        compromiso.setIdUsuario(datos.getIdUsuario());
        compromiso.setIdEmpresa(datos.getIdEmpresa());
        compromiso.setNombre(datos.getNombre().trim());
        compromiso.setMonto(datos.getMonto());
        compromiso.setFechaVencimiento(datos.getFechaVencimiento());

        return compromisoRepository.save(compromiso);
    }



public Compromiso restaurar(Long id) {
    Compromiso compromiso = buscarPorId(id);

    if (!"ANULADO".equals(compromiso.getEstado())
            && !"PENDIENTE".equals(compromiso.getEstado())) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El compromiso no se puede restaurar desde su estado actual."
        );
    }

    compromiso.setEstado("PENDIENTE");
    compromiso.setActivo(true);

    return compromisoRepository.save(compromiso);
}



    
public void eliminar(Long id) {
    Compromiso compromiso = buscarPorId(id);

    if ("PAGADO".equals(compromiso.getEstado())) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "No se puede anular un compromiso completamente pagado."
        );
    }

    compromiso.setEstado("ANULADO");
    compromiso.setActivo(false);

    compromisoRepository.save(compromiso);
}


    private void validarUsuario(Long idUsuario) {

        UsuariosClient.UsuarioResumen usuario;

        try {

            usuario = usuariosClient.buscarPorId(idUsuario);

        } catch (FeignException.NotFound error) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "El usuario asociado no existe"
            );

        } catch (FeignException error) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo consultar usuarios-service",
                    error
            );
        }

        if (usuario == null || usuario.idUsuario() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Respuesta invalida de usuarios-service"
            );
        }

        if (!usuario.idUsuario().equals(idUsuario)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "El usuario consultado no coincide"
            );
        }

        if (!Boolean.TRUE.equals(usuario.activo())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se pueden registrar compromisos con usuarios inactivos"
            );
        }
    }

    private void validarEmpresa(Long idEmpresa) {

        EmpresasClient.EmpresaResumen empresa;

        try {

            empresa = empresasClient.buscarPorId(idEmpresa);

        } catch (FeignException.NotFound error) {

            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "La empresa asociada no existe"
            );

        } catch (FeignException error) {

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "No se pudo consultar empresas-service",
                    error
            );
        }

        if (empresa == null || empresa.idEmpresa() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Respuesta invalida de empresas-service"
            );
        }

        if (!empresa.idEmpresa().equals(idEmpresa)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "La empresa consultada no coincide"
            );
        }

        if (!Boolean.TRUE.equals(empresa.activo())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No se pueden registrar compromisos con empresas inactivas"
            );
        }
    }

    private void validarDatos(Compromiso datos) {

        if (datos == null
                || datos.getIdUsuario() == null
                || datos.getIdEmpresa() == null
                || datos.getIdUsuario() <= 0
                || datos.getIdEmpresa() <= 0
                || datos.getNombre() == null
                || datos.getNombre().isBlank()
                || datos.getFechaVencimiento() == null
                || datos.getMonto() == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Todos los campos del compromiso son obligatorios"
            );
        }

        if (datos.getNombre().trim().length() > 100) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre admite hasta 100 caracteres"
            );
        }

        if (datos.getMonto().compareTo(BigDecimal.ZERO) <= 0) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El monto debe ser mayor que cero"
            );
        }


        
        if (datos.getTotalCuotas() < 1 || datos.getTotalCuotas() > 12) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La cantidad de cuotas debe estar entre 1 y 12"
            );
        }


    }


@Transactional

public CuotaCompromiso pagarCuota(
        Long idCompromiso,
        Integer numeroCuota,
        Long idPago
) {

    
if (idCompromiso == null || idCompromiso <= 0
        || numeroCuota == null || numeroCuota <= 0
        || idPago == null || idPago <= 0) {
    throw new ResponseStatusException(
            HttpStatus.BAD_REQUEST,
            "El compromiso, la cuota y el pago deben ser válidos"
    );
}


    Compromiso compromiso = compromisoRepository
            .buscarParaPagoDeCuota(idCompromiso)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Compromiso no encontrado"
            ));

    
CuotaCompromiso confirmada = cuotaRepository
        .findByIdPagoConfirmado(idPago)
        .orElse(null);

if (confirmada != null) {
    if (idCompromiso.equals(confirmada.getIdCompromiso())
            && numeroCuota.equals(confirmada.getNumeroCuota())
            && "PAGADO".equalsIgnoreCase(confirmada.getEstado())) {
        return confirmada;
    }

    throw new ResponseStatusException(
            HttpStatus.CONFLICT,
            "El identificador de pago ya pertenece a otra cuota"
    );
}
        

    if (!Boolean.TRUE.equals(compromiso.getActivo())
            || !"PENDIENTE".equalsIgnoreCase(compromiso.getEstado())) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El compromiso no está disponible para pagar"
        );
    }

    if (compromiso.getTotalCuotas() <= 1) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Este compromiso es de pago único"
        );
    }

    if (numeroCuota > compromiso.getTotalCuotas()) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El número de cuota no existe"
        );
    }

    boolean existeAnterior =
            compromisoRepository.existeCompromisoAnteriorPendiente(
                    compromiso.getIdUsuario(),
                    compromiso.getIdEmpresa(),
                    compromiso.getFechaVencimiento(),
                    compromiso.getIdCompromiso()
            );

    if (existeAnterior) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Primero debe pagar el compromiso anterior de la misma empresa"
        );
    }

    List<CuotaCompromiso> cuotas =
            cuotaRepository.findByIdCompromisoOrderByNumeroCuotaAsc(
                    idCompromiso
            );

    if (cuotas.size() != compromiso.getTotalCuotas()) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El plan de cuotas está incompleto"
        );
    }

    for (int i = 0; i < cuotas.size(); i++) {
        CuotaCompromiso cuota = cuotas.get(i);

        if (!idCompromiso.equals(cuota.getIdCompromiso())
                || !Integer.valueOf(i + 1).equals(cuota.getNumeroCuota())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El plan de cuotas es inconsistente"
            );
        }

        String estadoEsperado = i + 1 < numeroCuota
                ? "PAGADO" : "PENDIENTE";

        if (!estadoEsperado.equalsIgnoreCase(cuota.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Las cuotas deben pagarse en orden"
            );
        }
    }

    CuotaCompromiso cuotaActual = cuotas.get(numeroCuota - 1);

    
    int actualizadas = cuotaRepository.confirmarCuotaConPago(
            idCompromiso,
            numeroCuota,
            idPago
    );


    if (actualizadas != 1) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "La cuota ya no está disponible para pagar"
        );
    }

    if (numeroCuota.equals(compromiso.getTotalCuotas())) {
        compromiso.setEstado("PAGADO");
        compromisoRepository.save(compromiso);
    }

    
    cuotaActual.setEstado("PAGADO");
    cuotaActual.setIdPagoConfirmado(idPago);
    return cuotaActual;

}


public CuotaCompromiso consultarCuota(
        Long idCompromiso,
        Integer numeroCuota
) {
    if (idCompromiso == null || idCompromiso <= 0
            || numeroCuota == null || numeroCuota <= 0) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El compromiso y la cuota deben ser validos"
        );
    }

    Compromiso compromiso = buscarPorId(idCompromiso);

    if (!Boolean.TRUE.equals(compromiso.getActivo())) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El compromiso esta inactivo"
        );
    }

    if (compromiso.getTotalCuotas() <= 1) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Este compromiso es de pago unico"
        );
    }

    if (numeroCuota > compromiso.getTotalCuotas()) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "El numero de cuota no existe"
        );
    }

    List<CuotaCompromiso> cuotas =
            cuotaRepository.findByIdCompromisoOrderByNumeroCuotaAsc(
                    idCompromiso
            );

    if (cuotas.size() != compromiso.getTotalCuotas()) {
        throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "El plan de cuotas esta incompleto"
        );
    }

    return cuotas.stream()
            .filter(c -> numeroCuota.equals(c.getNumeroCuota()))
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Cuota no encontrada"
            ));
}

}
