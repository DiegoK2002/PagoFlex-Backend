package cl.pagoflex.compromisos.config;

import cl.pagoflex.compromisos.model.Compromiso;
import cl.pagoflex.compromisos.repository.CompromisoRepository;
import cl.pagoflex.compromisos.service.CompromisoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Configuration
@EnableScheduling
public class CompromisosDemoConfig {

    private static final Logger log = LoggerFactory.getLogger(CompromisosDemoConfig.class);
    private static final String ADMIN = "admin@correo.ejemplo";
    private static final String CLAVE = "PagoFlex123";

    private static final String[] EMPRESAS = {
            "Aguas Cordillera", "Energía Metropolitana", "Conecta Hogar Fibra",
            "Comercial Los Robles", "Servicios Residenciales Los Aromos"
    };

    private static final String[] ESTADOS = {
            "PAGADO", "VENCIDO", "PENDIENTE", "EN_REVISION", "ANULADO"
    };

    private static final String[][] NOMBRES = {
            {
                    "Boleta de agua potable - domicilio",
                    "Consumo de agua - departamento",
                    "Cuenta de agua - segunda vivienda",
                    "Boleta de alcantarillado",
                    "Servicio de agua - local comercial"
            },
            {
                    "Cuenta de electricidad - hogar",
                    "Factura de luz - departamento",
                    "Consumo eléctrico - oficina",
                    "Boleta de electricidad - bodega",
                    "Suministro eléctrico - local"
            },
            {
                    "Internet fibra 600 Mbps",
                    "Plan de internet hogar",
                    "Fibra óptica - oficina",
                    "Internet y televisión familiar",
                    "Servicio de conectividad - domicilio"
            },
            {
                    "Compra mensual de supermercado",
                    "Compra de artículos de limpieza",
                    "Pedido de productos del hogar",
                    "Compra de mercadería",
                    "Abastecimiento de despensa"
            },
            {
                    "Gastos comunes - departamento",
                    "Cuota de mantención del edificio",
                    "Servicio de aseo mensual",
                    "Arriendo de estacionamiento",
                    "Mantención de áreas comunes"
            }
    };

    private final CompromisoRepository compromisos;
    private final CompromisoService servicio;
    private final RestClient http = RestClient.create();
    private boolean inicializado;

    
    public CompromisosDemoConfig(
            CompromisoRepository compromisos,
            CompromisoService servicio
    ) {
        this.compromisos = compromisos;
        this.servicio = servicio;
    }


    @Scheduled(initialDelay = 9000, fixedDelay = 20000)
    public synchronized void cargarDatosDeDemostracion() {
        if (inicializado) return;
        try {
            
        if (compromisos.count() > 0) {
            actualizarTitulosIniciales();

            if (!crearCincoCompromisosConCuotas()) {
                return;
            }

            inicializado = true;
            return;
        }


            Map<String, Object> usuario = encontrarPorTexto(
                    obtener("http://localhost:8081/api/v1/usuarios", true),
                    "correo", "crojas@correo.ejemplo");
            if (usuario == null) return;
            long idUsuario = numero(usuario, "idUsuario");

            Map<String, Long> empresas = new HashMap<>();
            for (Map<String, Object> empresa : obtener("http://localhost:8082/api/v1/empresas", false)) {
                empresas.put(String.valueOf(empresa.get("nombre")), numero(empresa, "idEmpresa"));
            }
            for (String nombre : EMPRESAS) {
                if (!empresas.containsKey(nombre)) return;
            }

            List<Compromiso> datos = new ArrayList<>();
            LocalDate hoy = LocalDate.now();
            for (int tipo = 0; tipo < ESTADOS.length; tipo++) {
                for (int numero = 1; numero <= 5; numero++) {
                    Compromiso c = new Compromiso();
                    c.setIdUsuario(idUsuario);
                    c.setIdEmpresa(empresas.get(EMPRESAS[tipo]));
                    c.setNombre(NOMBRES[tipo][numero - 1]);
                    c.setMonto(BigDecimal.valueOf(10000L + (tipo + 1) * 15000L + numero * 2250L));
                    c.setFechaVencimiento(switch (tipo) {
                        case 0 -> hoy.minusDays(30L + numero * 5L);
                        case 1 -> hoy.minusDays(2L + numero * 3L);
                        case 2 -> hoy.plusDays(5L + numero * 7L);
                        case 3 -> hoy.plusDays(12L + numero * 4L);
                        default -> hoy.plusDays(18L + numero * 3L);
                    });
                    c.setEstado(tipo == 1 ? "PENDIENTE" : ESTADOS[tipo]);
                    
                    c.setActivo(!"ANULADO".equals(c.getEstado()));

                    datos.add(c);
                }
            }
            
        compromisos.saveAll(datos);

        if (!crearCincoCompromisosConCuotas()) {
            return;
        }

        inicializado = true;
        log.info("Treinta compromisos de demostracion preparados");

        } catch (Exception ex) {
            log.warn("Inicialización de compromisos pendiente: {}", ex.getMessage());
        }
    }


private boolean crearCincoCompromisosConCuotas() {

    Map<String, Object> usuario = encontrarPorTexto(
            obtener("http://localhost:8081/api/v1/usuarios", true),
            "correo",
            "crojas@correo.ejemplo"
    );

    if (usuario == null) {
        return false;
    }

    long idUsuario = numero(usuario, "idUsuario");

    Map<String, Long> empresas = new HashMap<>();

    for (Map<String, Object> empresa :
            obtener("http://localhost:8082/api/v1/empresas", false)) {

        empresas.put(
                String.valueOf(empresa.get("nombre")),
                numero(empresa, "idEmpresa")
        );
    }

    for (String nombreEmpresa : EMPRESAS) {
        if (!empresas.containsKey(nombreEmpresa)) {
            return false;
        }
    }

    String[] nombres = {
            "Agua potable en cuotas",
            "Electricidad en cuotas",
            "Internet en cuotas",
            "Compra del hogar en cuotas",
            "Servicios residenciales en cuotas"
    };

    int[] cantidades = {2, 3, 4, 6, 12};

    List<Compromiso> existentes =
            compromisos.findByIdUsuario(idUsuario);

    for (int i = 0; i < nombres.length; i++) {

        String nombre = nombres[i];

        boolean existe = existentes.stream()
                .anyMatch(c -> nombre.equals(c.getNombre()));

        if (existe) {
            continue;
        }

        Compromiso nuevo = new Compromiso();

        nuevo.setIdUsuario(idUsuario);
        nuevo.setIdEmpresa(empresas.get(EMPRESAS[i]));
        nuevo.setNombre(nombre);

        nuevo.setMonto(
                BigDecimal.valueOf(40000L + i * 12500L)
        );

        nuevo.setFechaVencimiento(
                LocalDate.now().plusDays(30L + i * 10L)
        );

        nuevo.setTotalCuotas(cantidades[i]);

        servicio.registrar(nuevo);
    }

    return true;
}

    
private void actualizarTitulosIniciales() {
    for (Compromiso compromiso : compromisos.findAll()) {
        String nombre = compromiso.getNombre();
        if (nombre == null) continue;

        boolean modificado = false;

        for (int tipo = 0; tipo < ESTADOS.length; tipo++) {
            for (int numero = 1; numero <= 5; numero++) {
                if (nombre.equals("DEMO - " + ESTADOS[tipo] + " " + numero)) {
                    compromiso.setNombre(NOMBRES[tipo][numero - 1]);
                    modificado = true;
                }
            }
        }

        if ("ANULADO".equals(compromiso.getEstado())
                && java.util.Arrays.asList(NOMBRES[4])
                        .contains(compromiso.getNombre())) {
            compromiso.setActivo(false);
            modificado = true;
        }

        if (modificado) {
            compromisos.save(compromiso);
        }
    }
}


    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> obtener(String url, boolean conAdministrador) {
        RestClient.RequestHeadersSpec<?> peticion = http.get().uri(url);
        if (conAdministrador) {
            peticion = peticion.headers(headers -> headers.setBasicAuth(ADMIN, CLAVE));
        }
        List<?> elementos = peticion.retrieve().body(List.class);
        if (elementos == null) return List.of();
        return (List<Map<String, Object>>) (List<?>) elementos;
    }

    private Map<String, Object> encontrarPorTexto(List<Map<String, Object>> datos, String campo, String valor) {
        for (Map<String, Object> dato : datos) {
            if (valor.equals(dato.get(campo))) return dato;
        }
        return null;
    }

    private long numero(Map<String, Object> datos, String campo) {
        return ((Number) datos.get(campo)).longValue();
    }
}
