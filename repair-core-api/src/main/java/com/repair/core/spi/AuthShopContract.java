package com.repair.core.spi;

import com.repair.core.dto.ReparateurSummaryDTO;
import com.repair.core.dto.UserSessionDTO;
import java.util.List;
import java.util.Optional;

public interface AuthShopContract {
    Optional<UserSessionDTO> authenticate(String login, String rawPassword);
    void forceChangePassword(Long userId, String newPassword);
    boolean hasRole(Long userId, String role);
    List<ReparateurSummaryDTO> getAllReparateurs();
}