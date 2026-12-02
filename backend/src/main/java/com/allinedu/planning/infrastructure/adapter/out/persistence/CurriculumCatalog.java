package com.allinedu.planning.infrastructure.adapter.out.persistence;

import com.allinedu.planning.domain.model.Curriculum;
import java.util.List;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

@Component
public class CurriculumCatalog {

    private final JdbcClient jdbc;

    public CurriculumCatalog(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Cacheable("curriculo")
    public Curriculum forCompetency(Long competencyId, Long cycleId, Long gradeId) {
        String standard = jdbc.sql("""
                        SELECT s.descripcion
                        FROM public.estandares_aprendizaje s
                        WHERE s.competencia_id = :competency AND s.ciclo_id = :cycle
                        ORDER BY s.id
                        LIMIT 1
                        """)
                .param("competency", competencyId)
                .param("cycle", cycleId)
                .query(String.class)
                .optional()
                .orElse(null);
        List<String> capacities = jdbc.sql("""
                        SELECT k.nombre
                        FROM public.capacidades k
                        WHERE k.competencia_id = :competency
                        ORDER BY k.orden
                        """)
                .param("competency", competencyId)
                .query(String.class)
                .list();
        List<String> performances = jdbc.sql("""
                        SELECT d.descripcion
                        FROM public.desempenos_grado d
                        WHERE d.competencia_id = :competency AND d.grado_id = :grade
                        ORDER BY d.id
                        """)
                .param("competency", competencyId)
                .param("grade", gradeId)
                .query(String.class)
                .list();
        return new Curriculum(standard, capacities, performances);
    }
}
