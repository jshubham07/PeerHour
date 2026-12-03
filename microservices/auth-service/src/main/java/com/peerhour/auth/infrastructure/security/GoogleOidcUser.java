package com.peerhour.auth.infrastructure.security;

import com.peerhour.auth.domain.model.MemberAccount;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.OidcUserInfo;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;

import java.util.Collection;
import java.util.Map;

public final class GoogleOidcUser implements OidcUser {
    private final OidcUser delegate;
    private final MemberAccount account;

    public GoogleOidcUser(OidcUser delegate, MemberAccount account) {
        this.delegate = delegate;
        this.account = account;
    }

    public MemberAccount account() {
        return account;
    }

    @Override public Map<String, Object> getClaims() { return delegate.getClaims(); }
    @Override public OidcUserInfo getUserInfo() { return delegate.getUserInfo(); }
    @Override public OidcIdToken getIdToken() { return delegate.getIdToken(); }
    @Override public Map<String, Object> getAttributes() { return delegate.getAttributes(); }
    @Override public Collection<? extends GrantedAuthority> getAuthorities() { return delegate.getAuthorities(); }
    @Override public String getName() { return delegate.getName(); }
}
