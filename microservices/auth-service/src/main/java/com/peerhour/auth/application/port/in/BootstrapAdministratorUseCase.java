package com.peerhour.auth.application.port.in;

import com.peerhour.auth.domain.model.MemberAccount;

public interface BootstrapAdministratorUseCase {

    MemberAccount bootstrap(String suppliedToken, String email, String displayName, String rawPassword);
}
