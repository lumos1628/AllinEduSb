package com.allinedu.identity.domain.port.out;

import com.allinedu.identity.domain.model.User;
import java.util.Optional;

/** PUERTO DE SALIDA: buscar la cuenta con su rol vigente. El adaptador la arma desde persona + cuenta + rol. */
public interface UserRepositoryPort {

    Optional<User> findByEmail(String email);
}
