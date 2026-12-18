package tn.enetcom.maintenance.dto;

import tn.enetcom.maintenance.model.Role;

public record AuthResponse(
        Long id,
        String nomComplet,
        String email,
        Role role
) {
}
