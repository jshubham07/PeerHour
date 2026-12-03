package com.peerhour.auth.application.port.in;

import com.peerhour.auth.domain.model.MemberAccount;

public interface RegisterMemberUseCase {

    MemberAccount register(String email, String displayName, String rawPassword);
}
