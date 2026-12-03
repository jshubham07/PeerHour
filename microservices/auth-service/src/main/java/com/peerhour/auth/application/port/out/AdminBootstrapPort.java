package com.peerhour.auth.application.port.out;

import com.peerhour.auth.domain.model.MemberAccount;

public interface AdminBootstrapPort {

    boolean createFirstAdministrator(MemberAccount administrator);
}
