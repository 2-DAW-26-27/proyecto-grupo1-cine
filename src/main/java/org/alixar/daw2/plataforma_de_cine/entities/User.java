package org.alixar.daw2.plataforma_de_cine.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString(exclude = {"roles", "identities"})
@EqualsAndHashCode(exclude = {"roles", "identities"})
@EntityListeners(AuditingEntityListener.class)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotEmpty(message = "{msg.user.email.notEmpty}")
    @Email(message = "{msg.user.email.invalid}")
    @Size(max = 100, message = "{msg.user.email.size}")
    @Column(name = "email", nullable = false, unique = true, length = 100)
    private String email;

    @Size(min = 8, message = "{msg.user.password.size}")
    @Column(name = "password", nullable = true)
    private String password;

    @NotNull(message = "{msg.user.enabled.notNull}")
    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    @Size(max = 50, message = "{msg.user.firstName.size}")
    @Column(name = "first_name", nullable = true, length = 50)
    private String firstName;

    @Size(max = 50, message = "{msg.user.lastName.size}")
    @Column(name = "last_name", nullable = true, length = 50)
    private String lastName;

    @Size(max = 255, message = "{msg.user.image.size}")
    @Column(name = "image", length = 255)
    private String image;

    @CreatedDate
    @Column(name = "created_date", updatable = false)
    private LocalDateTime createdDate;

    @LastModifiedDate
    @Column(name = "last_modified_date")
    private LocalDateTime lastModifiedDate;

    @Column(name = "last_password_change_date")
    private LocalDateTime lastPasswordChangeDate;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(
            name = "user_roles",
            joinColumns = @JoinColumn(name = "user_id"),
            inverseJoinColumns = @JoinColumn(name = "role_id")
    )
    private Set<Role> roles;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("provider ASC")
    private List<UserIdentity> identities = new ArrayList<>();

    public void setPassword(String password) {
        this.password = password;
        if (password != null) {
            this.lastPasswordChangeDate = LocalDateTime.now();
        }
    }
}