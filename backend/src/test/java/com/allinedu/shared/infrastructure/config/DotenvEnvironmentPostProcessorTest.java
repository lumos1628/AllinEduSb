package com.allinedu.shared.infrastructure.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DotenvEnvironmentPostProcessorTest {

    @Test
    void quita_comillas_ignora_comentarios_y_valores_vacios(@TempDir Path dir) throws Exception {
        Path env = dir.resolve(".env");
        Files.writeString(env, """
                # comentario
                DB_URL='jdbc:postgresql://host:5432/postgres'
                DB_USER="edufast"
                PUERTO=8080
                VACIO=''
                SIN_IGUAL
                CON_IGUAL_EN_VALOR=a=b
                """);

        Map<String, Object> valores = DotenvEnvironmentPostProcessor.leer(env);

        assertThat(valores)
                .containsEntry("DB_URL", "jdbc:postgresql://host:5432/postgres")
                .containsEntry("DB_USER", "edufast")
                .containsEntry("PUERTO", "8080")
                .containsEntry("CON_IGUAL_EN_VALOR", "a=b")
                .doesNotContainKeys("VACIO", "SIN_IGUAL");
    }
}
