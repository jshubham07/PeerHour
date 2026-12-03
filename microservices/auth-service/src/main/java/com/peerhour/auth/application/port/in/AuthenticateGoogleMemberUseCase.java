package com.peerhour.auth.application.port.in;

import com.peerhour.auth.application.dto.GoogleIdentity;
import com.peerhour.auth.domain.model.MemberAccount;

public interface AuthenticateGoogleMemberUseCase {
    MemberAccount authenticate(GoogleIdentity identity);
}
