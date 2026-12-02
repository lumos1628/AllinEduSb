package com.allinedu;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/**
 * La aplicación completa arranca sobre el esquema de Supabase: si una entidad JPA no coincide
 * con las migraciones, Hibernate (ddl-auto=validate) falla y este test también.
 */
@SpringBootTest
@ActiveProfiles("test")
@Import(TestcontainersConfig.class)
class SupabaseSchemaTest {

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void la_aplicacion_arranca_y_las_migraciones_de_supabase_estan_aplicadas() {
        Integer tablas = jdbc.queryForObject(
                "select count(*) from information_schema.tables where table_schema = 'public'", Integer.class);
        assertThat(tablas).isGreaterThan(50);
        assertThat(jdbc.queryForObject("select to_regclass('public.secciones') is not null", Boolean.class)).isTrue();
        assertThat(jdbc.queryForObject("select to_regclass('public.contextos_aula') is not null", Boolean.class)).isTrue();
    }
}
