package com.repair.core.dto;

public record UserSessionDTO(
    Long userId,
    String login,
    String nomComplet,
    String role,
    boolean firstLogin
) {}