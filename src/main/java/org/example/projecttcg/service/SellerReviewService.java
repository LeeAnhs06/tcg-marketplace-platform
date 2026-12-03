package org.example.projecttcg.service;

import lombok.RequiredArgsConstructor;
import org.example.projecttcg.model.Order;
import org.example.projecttcg.model.SellerReview;
import org.example.projecttcg.repository.OrderRepository;
import org.example.projecttcg.repository.SellerReviewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SellerReviewService {

    private final SellerReviewRepository sellerReviewRepository;
    private final OrderRepository orderRepository;

    public List<SellerReview> getSellerReviews(Long sellerId) {
        return sellerReviewRepository.findBySellerIdOrderByCreatedAtDesc(sellerId);
    }

    public double getAverageRating(Long sellerId) {
        List<SellerReview> reviews = sellerReviewRepository.findBySellerIdOrderByCreatedAtDesc(sellerId);
        if (reviews.isEmpty()) {
            return 0.0;
        }
        return reviews.stream().mapToInt(SellerReview::getRating).average().orElse(0.0);
    }

    @Transactional
    public SellerReview createReview(Long orderId, Long buyerId, int rating, String comment) {
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Đánh giá phải từ 1 đến 5 sao.");
        }
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng."));

        if (!order.getBuyer().getId().equals(buyerId)) {
            throw new IllegalArgumentException("Bạn không có quyền đánh giá đơn hàng này.");
        }
        if (order.getStatus() != Order.OrderStatus.COMPLETED) {
            throw new IllegalArgumentException("Chỉ có thể đánh giá sau khi đơn hàng hoàn tất.");
        }
        if (sellerReviewRepository.findByOrderId(orderId).isPresent()) {
            throw new IllegalArgumentException("Đơn hàng này đã được đánh giá.");
        }

        SellerReview review = SellerReview.builder()
                .order(order)
                .buyer(order.getBuyer())
                .seller(order.getSeller())
                .rating(rating)
                .comment(comment)
                .build();
        return sellerReviewRepository.save(review);
    }
}
