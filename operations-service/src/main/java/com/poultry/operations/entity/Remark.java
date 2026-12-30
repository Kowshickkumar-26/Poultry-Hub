package com.poultry.operations.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "remarks")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Remark {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id", nullable = false)
    private Batch batch;

    @NotNull
    @Column(name = "remark_date", nullable = false)
    private LocalDate remarkDate;

    @NotBlank
    @Lob
    @Column(name = "note", nullable = false, columnDefinition = "TEXT")
    private String note;

    // Logical reference to poultry_auth_db.users.id
    @Column(name = "created_by", nullable = false)
    private Long createdByUserId;

    @Column(name = "created_by_name", length = 100)
    private String createdByName;

    @Column(name = "created_by_role", length = 20)
    private String createdByRole;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
