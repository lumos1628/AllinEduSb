package com.allinedu;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.MountableFile;

/**
 * PostgreSQL real en Docker para los tests, con el MISMO esquema que Supabase:
 * se copian las migraciones de supabase/migrations/ a /docker-entrypoint-initdb.d/,
 * y Postgres las ejecuta en orden al arrancar.
 * <p>
 * {@code @ServiceConnection} hace que Spring Boot use este contenedor como datasource
 * sin configurar URL, usuario ni contraseña: los tests nunca tocan el Supabase compartido.
 * El contenedor es uno solo para todos los contextos de test (se crea una vez por ejecución).
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfig {

    private static final String INIT = "/docker-entrypoint-initdb.d/";
    private static final Path MIGRACIONES = Path.of("..", "supabase", "migrations");

    private static final PostgreSQLContainer POSTGRES = crear();

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgres() {
        return POSTGRES;
    }

    private static PostgreSQLContainer crear() {
        PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine")
                .withCopyFileToContainer(
                        MountableFile.forClasspathResource("testcontainers/00_esquema_extensions.sql"),
                        INIT + "00_esquema_extensions.sql");
        try (Stream<Path> archivos = Files.list(MIGRACIONES)) {
            archivos.filter(p -> p.toString().endsWith(".sql")).sorted().forEach(migracion ->
                    postgres.withCopyFileToContainer(
                            MountableFile.forHostPath(migracion), INIT + migracion.getFileName()));
        } catch (IOException e) {
            throw new UncheckedIOException("No se encontraron las migraciones en " + MIGRACIONES.toAbsolutePath(), e);
        }
        return postgres;
    }
}
