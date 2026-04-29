package com.priyansh.payment.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "wallets", indexes = {
    @Index(name = "idx_wallet_user_id", columnList = "user_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal balance;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal dailySpent;

    @Column(nullable = false)
    private LocalDateTime dailyResetAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Version  // Optimistic locking — prevents concurrent balance corruption
    private Long version;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        dailyResetAt = LocalDateTime.now().toLocalDate().atStartOfDay();
        if (balance == null) balance = BigDecimal.ZERO;
        if (dailySpent == null) dailySpent = BigDecimal.ZERO;
    }
}
