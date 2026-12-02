package com.allinedu.identity.infrastructure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import com.allinedu.TestcontainersConfig;
import com.allinedu.identity.IdentityTestData;
import com.allinedu.identity.domain.model.AccountStatus;
import com.allinedu.identity.domain.model.Role;
import com.allinedu.identity.domain.model.RoleScope;
import com.allinedu.identity.domain.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

/** El adaptador JPA contra PostgreSQL real con el esquema de Supabase. Cada test se revierte al terminar. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import({TestcontainersConfig.class, UserPersistenceAdapter.class})
class UserPersistenceAdapterTest {

    @Autowired
    UserPersistenceAdapter adapter;

    @Autowired
    JdbcTemplate jdbc;

    IdentityTestData datos;

    @BeforeEach
    void setUp() {
        datos = new IdentityTestData(jdbc);
    }

    @Test
    void arma_el_usuario_desde_persona_cuenta_y_rol_vigente() {
        long id = datos.cuenta("Rosa", "Quispe Mamani", "rosa@test.allinedu", "clave", "ACTIVA");
        datos.rol(id, "DOCENTE");

        User user = adapter.findByEmail("rosa@test.allinedu").orElseThrow();

        assertThat(user.id()).isEqualTo(id);
        assertThat(user.name()).isEqualTo("Rosa Quispe Mamani");
        assertThat(user.role()).isEqualTo(Role.DOCENTE);
        assertThat(user.status()).isEqualTo(AccountStatus.ACTIVA);
        assertThat(user.passwordHash()).startsWith("$2");
        assertThat(user.roleScope()).isNull();
    }

    @Test
    void con_varios_roles_vigentes_gana_el_primero_y_se_ignoran_los_que_el_sistema_no_maneja() {
        long id = datos.cuenta("Luis", "Huamán", "luis@test.allinedu", "clave", "ACTIVA");
        datos.rol(id, "SUBDIRECTOR");
        datos.rol(id, "SECRETARIA");
        datos.rol(id, "DIRECTOR");

        User user = adapter.findByEmail("luis@test.allinedu").orElseThrow();

        assertThat(user.role()).isEqualTo(Role.DIRECTOR);
        assertThat(user.roleScope()).isEqualTo(RoleScope.INSTITUCION);
    }

    @Test
    void un_rol_con_vigencia_cerrada_no_cuenta() {
        long id = datos.cuenta("Ana", "Torres", "ana@test.allinedu", "clave", "ACTIVA");
        datos.rolCerrado(id, "DOCENTE");

        assertThat(adapter.findByEmail("ana@test.allinedu")).isEmpty();
    }

    @Test
    void la_secretaria_trae_a_quien_reporta() {
        long director = datos.cuenta("Dir", "Demo", "dir@test.allinedu", "clave", "ACTIVA");
        long secretaria = datos.cuenta("Sec", "Demo", "sec@test.allinedu", "clave", "ACTIVA");
        datos.rolReportandoA(secretaria, "SECRETARIA", director);

        assertThat(adapter.findByEmail("sec@test.allinedu").orElseThrow().supervisorUserId()).isEqualTo(director);
    }

    @Test
    void lee_el_estado_de_la_cuenta() {
        long id = datos.cuenta("Revo", "Cada", "revocada@test.allinedu", "clave", "REVOCADA");
        datos.rol(id, "DOCENTE");

        assertThat(adapter.findByEmail("revocada@test.allinedu").orElseThrow().canLogIn()).isFalse();
    }

    @Test
    void correo_inexistente() {
        assertThat(adapter.findByEmail("nadie@test.allinedu")).isEmpty();
    }
}
