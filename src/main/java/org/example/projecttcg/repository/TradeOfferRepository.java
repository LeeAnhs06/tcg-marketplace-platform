package org.example.projecttcg.repository;

import org.example.projecttcg.model.TradeOffer;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TradeOfferRepository extends JpaRepository<TradeOffer, Long> {
    List<TradeOffer> findByProposerIdOrRecipientIdOrderByCreatedAtDesc(Long proposerId, Long recipientId);
}
