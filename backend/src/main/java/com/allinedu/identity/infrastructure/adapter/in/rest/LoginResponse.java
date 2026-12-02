package com.allinedu.identity.infrastructure.adapter.in.rest;

import com.allinedu.identity.domain.model.Session;

/** DTO de salida del login: el mismo contrato que web/src/services/api.ts (LoginResponse). */
public record LoginResponse(
        String token,
        Long userId,
        String name,
        String email,
        String role,
        String roleScope,
        Short educationLevelId,
        Long supervisorUserId) {

    static LoginResponse from(Session session) {
        var user = session.user();
        return new LoginResponse(
                session.token(),
                user.id(),
                user.name(),
                user.email(),
                user.role().name(),
                user.roleScope() == null ? null : user.roleScope().name(),
                user.educationLevelId(),
                user.supervisorUserId());
    }
}
