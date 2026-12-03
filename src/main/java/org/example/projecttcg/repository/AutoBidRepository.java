package org.example.projecttcg.repository;

import org.example.projecttcg.model.AutoBid;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AutoBidRepository extends JpaRepository<AutoBid, Long> {
    Optional<AutoBid> findByAuctionIdAndUserId(Long auctionId, Long userId);
    List<AutoBid> findByAuctionIdAndActiveTrueOrderByMaxAmountDesc(Long auctionId);
}
