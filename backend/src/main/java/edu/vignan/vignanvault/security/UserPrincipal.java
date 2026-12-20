package edu.vignan.vignanvault.security;

import edu.vignan.vignanvault.auth.entity.RoleName;
import edu.vignan.vignanvault.auth.entity.User;
import edu.vignan.vignanvault.auth.entity.VerificationStatus;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class UserPrincipal implements UserDetails {

    private final UUID id;
    private final String email;
    private final String passwordHash;
    private final RoleName role;
    private final boolean active;
    private final VerificationStatus verificationStatus;
    private final Collection<? extends GrantedAuthority> authorities;

    public UserPrincipal(User user, VerificationStatus verificationStatus) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.passwordHash = user.getPasswordHash();
        this.role = user.getRole().getName();
        this.active = user.isActive();
        this.verificationStatus = verificationStatus;
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + this.role.name()));
    }

    public UUID getId() { return id; }
    public RoleName getRole() { return role; }
    public boolean isActive() { return active; }
    public VerificationStatus getVerificationStatus() { return verificationStatus; }

    public boolean isVerifiedStudent() {
        return role == RoleName.STUDENT && active && verificationStatus == VerificationStatus.VERIFIED;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() { return authorities; }

    @Override
    public String getPassword() { return passwordHash; }

    @Override
    public String getUsername() { return email; }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return active; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return active; }
}
