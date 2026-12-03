package com.peerhour.auth.application.port.in;

import com.peerhour.auth.domain.model.MemberAccount;

public interface AuthenticateMemberUseCase {

    MemberAccount authenticate(String email, String rawPassword);
}
