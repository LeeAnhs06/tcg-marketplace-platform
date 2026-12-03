package org.example.projecttcg.repository;

import org.example.projecttcg.model.SellerReview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SellerReviewRepository extends JpaRepository<SellerReview, Long> {
    List<SellerReview> findBySellerIdOrderByCreatedAtDesc(Long sellerId);
    Optional<SellerReview> findByOrderId(Long orderId);
}
