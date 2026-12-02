package com.allinedu.planning.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.allinedu.TestcontainersConfig;
import com.allinedu.planning.domain.model.Curriculum;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jdbc.test.autoconfigure.JdbcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.cache.interceptor.SimpleKey;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({TestcontainersConfig.class, CurriculumCatalog.class, CurriculumCatalogTest.CacheConfig.class})
class CurriculumCatalogTest {

    @Autowired
    CurriculumCatalog catalog;

    @Autowired
    CacheManager cacheManager;

    @Autowired
    JdbcTemplate jdbc;

    @Test
    void cachea_el_curriculo_y_la_segunda_llamada_no_consulta() {
        Short gradoId = jdbc.queryForObject(
                "select id from grados_educativos where codigo = 'PRI-04'", Short.class);
        Short cicloId = jdbc.queryForObject(
                "select ciclo_id from grados_educativos where codigo = 'PRI-04'", Short.class);
        Long competenciaId = jdbc.queryForObject("""
                select c.id from competencias c
                join versiones_curriculares v on v.id = c.version_curricular_id
                where c.codigo = 'MAT_CANTIDAD' and v.codigo = 'CNEB_2016'
                """, Long.class);
        Long grado = gradoId.longValue();
        Long ciclo = cicloId.longValue();

        Curriculum primera = catalog.forCompetency(competenciaId, ciclo, grado);
        jdbc.update("delete from capacidades where competencia_id = ?", competenciaId);
        Curriculum segunda = catalog.forCompetency(competenciaId, ciclo, grado);

        assertThat(primera.capacities()).isNotEmpty();
        assertThat(segunda).isEqualTo(primera);
        assertThat(cacheManager.getCache("curriculo")).isNotNull();
        assertThat(cacheManager.getCache("curriculo").get(new SimpleKey(competenciaId, ciclo, grado)))
                .isNotNull();
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableCaching
    static class CacheConfig {

        @Bean
        CacheManager cacheManager() {
            return new ConcurrentMapCacheManager("curriculo");
        }
    }
}
