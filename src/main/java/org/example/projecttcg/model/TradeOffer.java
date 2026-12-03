package org.example.projecttcg.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "trade_offers")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TradeOffer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "proposer_id")
    private User proposer;

    @ManyToOne(optional = false)
    @JoinColumn(name = "recipient_id")
    private User recipient;

    @ManyToOne(optional = false)
    @JoinColumn(name = "offered_card_id")
    private Card offeredCard;

    @ManyToOne(optional = false)
    @JoinColumn(name = "requested_card_id")
    private Card requestedCard;

    @Builder.Default
    private Double cashAdjustment = 0.0; // positive: proposer pays recipient

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private TradeStatus status = TradeStatus.PENDING;

    @Column(columnDefinition = "TEXT")
    private String message;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime respondedAt;

    public enum TradeStatus {
        PENDING, ACCEPTED, REJECTED, CANCELLED
    }
}
