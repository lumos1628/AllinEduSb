package com.allinedu.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.allinedu.identity.domain.model.AccountStatus;
import com.allinedu.identity.domain.model.Role;
import com.allinedu.identity.domain.model.RoleScope;
import com.allinedu.identity.domain.model.Session;
import com.allinedu.identity.domain.model.User;
import com.allinedu.shared.domain.exception.UnauthorizedException;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Test del caso de uso SIN Spring ni base de datos: los puertos son lambdas (Lab 10). */
class LoginServiceTest {

    private static final String HASH = "hash-de-clave-correcta";

    private final Map<String, User> cuentas = new java.util.HashMap<>();
    private final LoginService service = new LoginService(
            email -> Optional.ofNullable(cuentas.get(email)),
            (raw, hash) -> hash.equals(HASH) && raw.equals("clave-correcta"),
            user -> "token-de-" + user.email());

    @Test
    void login_con_credenciales_validas_devuelve_token_y_usuario() {
        cuentas.put("tutor.4b@allinedu.test", docente(AccountStatus.ACTIVA));

        Session session = service.login("tutor.4b@allinedu.test", "clave-correcta");

        assertThat(session.token()).isEqualTo("token-de-tutor.4b@allinedu.test");
        assertThat(session.user().name()).isEqualTo("Rosa Quispe");
        assertThat(session.user().role()).isEqualTo(Role.DOCENTE);
    }

    @Test
    void login_de_directora_incluye_su_alcance() {
        cuentas.put("director@allinedu.test", new User(2L, "Directora Demo", "director@allinedu.test", HASH,
                AccountStatus.ACTIVA, Role.DIRECTOR, RoleScope.NIVEL_EDUCATIVO, (short) 1, null));

        Session session = service.login("director@allinedu.test", "clave-correcta");

        assertThat(session.user().roleScope()).isEqualTo(RoleScope.NIVEL_EDUCATIVO);
        assertThat(session.user().educationLevelId()).isEqualTo((short) 1);
    }

    @Test
    void login_de_secretaria_incluye_su_director_responsable() {
        cuentas.put("secretaria@allinedu.test", new User(3L, "Secretaria Demo", "secretaria@allinedu.test", HASH,
                AccountStatus.ACTIVA, Role.SECRETARIA, null, null, 2L));

        assertThat(service.login("secretaria@allinedu.test", "clave-correcta").user().supervisorUserId())
                .isEqualTo(2L);
    }

    @Test
    void el_correo_se_busca_sin_espacios_alrededor() {
        cuentas.put("tutor.4b@allinedu.test", docente(AccountStatus.ACTIVA));

        assertThat(service.login("  tutor.4b@allinedu.test ", "clave-correcta").token()).isNotBlank();
    }

    @Test
    void password_incorrecto_responde_credenciales_invalidas() {
        cuentas.put("tutor.4b@allinedu.test", docente(AccountStatus.ACTIVA));

        assertThatThrownBy(() -> service.login("tutor.4b@allinedu.test", "otra-clave"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Credenciales inválidas");
    }

    @Test
    void correo_inexistente_responde_lo_mismo_que_un_password_incorrecto() {
        assertThatThrownBy(() -> service.login("nadie@allinedu.test", "clave-correcta"))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessage("Credenciales inválidas");
    }

    @Test
    void una_cuenta_revocada_o_bloqueada_no_entra_aunque_la_clave_sea_correcta() {
        cuentas.put("revocada@allinedu.test", docente(AccountStatus.REVOCADA));
        cuentas.put("bloqueada@allinedu.test", docente(AccountStatus.BLOQUEADA));

        assertThatThrownBy(() -> service.login("revocada@allinedu.test", "clave-correcta"))
                .isInstanceOf(UnauthorizedException.class);
        assertThatThrownBy(() -> service.login("bloqueada@allinedu.test", "clave-correcta"))
                .isInstanceOf(UnauthorizedException.class);
    }

    private static User docente(AccountStatus status) {
        return new User(1L, "Rosa Quispe", "tutor.4b@allinedu.test", HASH, status, Role.DOCENTE, null, null, null);
    }
}
