package com.allinedu.identity.infrastructure.adapter.out.persistence;

import com.allinedu.identity.domain.model.AccountStatus;
import com.allinedu.identity.domain.model.Role;
import com.allinedu.identity.domain.model.RoleScope;
import com.allinedu.identity.domain.model.User;
import com.allinedu.identity.domain.port.out.UserRepositoryPort;
import com.allinedu.identity.infrastructure.adapter.out.persistence.entity.AsignacionRolEntity;
import com.allinedu.identity.infrastructure.adapter.out.persistence.entity.CuentaUsuarioEntity;
import com.allinedu.identity.infrastructure.adapter.out.persistence.repository.AsignacionRolJpaRepository;
import com.allinedu.identity.infrastructure.adapter.out.persistence.repository.CuentaUsuarioJpaRepository;
import java.util.Comparator;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * ADAPTADOR del puerto UserRepositoryPort: arma el User a partir de persona + cuenta + la
 * asignación de rol vigente. Si la cuenta tiene varios roles vigentes, gana el primero de
 * {@link Role}; los roles que el sistema todavía no maneja (p. ej. SUBDIRECTOR) se ignoran.
 */
@Component
class UserPersistenceAdapter implements UserRepositoryPort {

    private final CuentaUsuarioJpaRepository cuentas;
    private final AsignacionRolJpaRepository asignaciones;

    UserPersistenceAdapter(CuentaUsuarioJpaRepository cuentas, AsignacionRolJpaRepository asignaciones) {
        this.cuentas = cuentas;
        this.asignaciones = asignaciones;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<User> findByEmail(String email) {
        return cuentas.findByCorreo(email).flatMap(cuenta ->
                asignaciones.findByCuentaIdAndVigenteHastaIsNull(cuenta.getId()).stream()
                        .flatMap(asignacion -> roleOf(asignacion).map(role -> new Asignada(role, asignacion)).stream())
                        .min(Comparator.comparingInt(asignada -> asignada.role().ordinal()))
                        .map(asignada -> toDomain(cuenta, asignada)));
    }

    private static User toDomain(CuentaUsuarioEntity cuenta, Asignada asignada) {
        AsignacionRolEntity asignacion = asignada.asignacion();
        return new User(
                cuenta.getId(),
                cuenta.getPersona().getNombreCompleto(),
                cuenta.getCorreo(),
                cuenta.getPasswordHash(),
                AccountStatus.valueOf(cuenta.getEstado()),
                asignada.role(),
                scopeOf(asignada.role(), asignacion),
                asignacion.getNivelEducativoId(),
                asignacion.getReportaACuentaUsuarioId());
    }

    private static Optional<Role> roleOf(AsignacionRolEntity asignacion) {
        try {
            return Optional.of(Role.valueOf(asignacion.getRol().getCodigo()));
        } catch (IllegalArgumentException rolNoManejado) {
            return Optional.empty();
        }
    }

    /** Solo la dirección tiene alcance: toda la IE, o un nivel educativo si la asignación lo indica. */
    private static RoleScope scopeOf(Role role, AsignacionRolEntity asignacion) {
        if (role != Role.DIRECTOR) {
            return null;
        }
        return asignacion.getNivelEducativoId() == null ? RoleScope.INSTITUCION : RoleScope.NIVEL_EDUCATIVO;
    }

    private record Asignada(Role role, AsignacionRolEntity asignacion) {
    }
}
