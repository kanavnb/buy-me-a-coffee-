package kg.coffee.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "creators")
public class Creator implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    /** Public page address: /c/{slug}. */
    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String displayName;

    private String bio;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal coffeePrice;

    @Column(precision = 12, scale = 2)
    private BigDecimal monthlyGoal;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public Creator(String email, String passwordHash, String slug, String displayName, BigDecimal coffeePrice) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.slug = slug;
        this.displayName = displayName;
        this.coffeePrice = coffeePrice;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_CREATOR"));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }
}
