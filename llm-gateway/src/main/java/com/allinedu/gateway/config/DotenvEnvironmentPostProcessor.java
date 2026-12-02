package com.allinedu.gateway.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.EnvironmentPostProcessor;
import org.springframework.boot.SpringApplication;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

/**
 * Lee el .env de desarrollo (por defecto ../backend/.env) y lo agrega al Environment
 * con la menor prioridad: las variables de entorno reales siempre ganan.
 * <p>
 * Se usa en vez de spring.config.import porque los .env del equipo escriben valores
 * entre comillas ('valor') y un archivo .properties las dejaría pegadas. En tests se
 * desactiva con allinedu.dotenv.enabled=false. Nunca imprime los valores (la API key
 * no puede terminar en los logs).
 */
public class DotenvEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    static final String NOMBRE = "dotenv";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        if (!environment.getProperty("allinedu.dotenv.enabled", Boolean.class, true)) {
            return;
        }
        Path archivo = Path.of(environment.getProperty("allinedu.dotenv.path", "../backend/.env"));
        if (!Files.isRegularFile(archivo)) {
            return;
        }
        try {
            environment.getPropertySources().addLast(new MapPropertySource(NOMBRE, leer(archivo)));
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo leer " + archivo.toAbsolutePath(), e);
        }
    }

    static Map<String, Object> leer(Path archivo) throws IOException {
        Map<String, Object> valores = new LinkedHashMap<>();
        for (String linea : Files.readAllLines(archivo, StandardCharsets.UTF_8)) {
            String limpia = linea.strip();
            int igual = limpia.indexOf('=');
            if (limpia.isEmpty() || limpia.startsWith("#") || igual < 1) {
                continue;
            }
            String clave = limpia.substring(0, igual).strip();
            String valor = sinComillas(limpia.substring(igual + 1).strip());
            // Un valor vacío no debe anular el valor por defecto de application.properties.
            if (!valor.isEmpty()) {
                valores.put(clave, valor);
            }
        }
        return valores;
    }

    private static String sinComillas(String valor) {
        boolean entreComillas = valor.length() >= 2
                && (valor.startsWith("'") && valor.endsWith("'") || valor.startsWith("\"") && valor.endsWith("\""));
        return entreComillas ? valor.substring(1, valor.length() - 1) : valor;
    }

    /** Después de cargar application.properties, para leer allinedu.dotenv.enabled del perfil activo. */
    @Override
    public int getOrder() {
        return Ordered.LOWEST_PRECEDENCE;
    }
}
