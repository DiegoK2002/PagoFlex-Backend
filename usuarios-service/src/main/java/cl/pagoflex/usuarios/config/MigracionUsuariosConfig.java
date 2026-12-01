package cl.pagoflex.usuarios.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@Order(0)
public class MigracionUsuariosConfig implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    public MigracionUsuariosConfig(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        permitirNulos("rut", "VARCHAR(16)");
        permitirNulos("comuna", "VARCHAR(120)");

        if (!existeColumna("requiere_cambio_contrasena")) {
            jdbcTemplate.execute(
                    "ALTER TABLE usuarios " +
                    "ADD COLUMN requiere_cambio_contrasena " +
                    "BOOLEAN NOT NULL DEFAULT FALSE"
            );
        }
    }

    private void permitirNulos(String columna, String tipo) {
        String estado = jdbcTemplate.queryForObject(
                "SELECT IS_NULLABLE FROM information_schema.COLUMNS " +
                "WHERE TABLE_SCHEMA = DATABASE() " +
                "AND TABLE_NAME = 'usuarios' " +
                "AND COLUMN_NAME = ?",
                String.class,
                columna
        );

        if ("NO".equalsIgnoreCase(estado)) {
            jdbcTemplate.execute(
                    "ALTER TABLE usuarios MODIFY COLUMN " +
                    columna + " " + tipo + " NULL"
            );
        }
    }

    private boolean existeColumna(String columna) {
        Integer cantidad = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM information_schema.COLUMNS " +
                "WHERE TABLE_SCHEMA = DATABASE() " +
                "AND TABLE_NAME = 'usuarios' " +
                "AND COLUMN_NAME = ?",
                Integer.class,
                columna
        );

        return cantidad != null && cantidad > 0;
    }
}
