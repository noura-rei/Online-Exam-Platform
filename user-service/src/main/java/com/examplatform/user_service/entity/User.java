package com.examplatform.user_service.entity;
import lombok.Data;
@Entity
@Table
@Id
@GeneratedValue
@Column
@Enumerated
@PrePersist
@Data
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column
    private String firstName;

    @Column
    private String lastName;

    @Column
    @Unique
    @NotNull
    private String email;

    @Column
    @NotNull
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @NotNull
    private Role role;

    @Column
    @NotNull
    private Boolean enabled;

    @Column
    private LocalDateTime createdAt = LocalDateTime.now();


}