package org.example.projecttcg.service;

import org.example.projecttcg.model.Order;
import org.example.projecttcg.model.SellerReview;
import org.example.projecttcg.model.User;
import org.example.projecttcg.repository.OrderRepository;
import org.example.projecttcg.repository.SellerReviewRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SellerReviewServiceTest {

    @Mock
    private SellerReviewRepository sellerReviewRepository;

    @Mock
    private OrderRepository orderRepository;

    @InjectMocks
    private SellerReviewService sellerReviewService;

    @Test
    void createReview_succeedsForCompletedOrder() {
        User buyer = new User();
        buyer.setId(1L);
        User seller = new User();
        seller.setId(2L);

        Order order = Order.builder()
                .id(10L)
                .buyer(buyer)
                .seller(seller)
                .status(Order.OrderStatus.COMPLETED)
                .build();

        when(orderRepository.findById(10L)).thenReturn(Optional.of(order));
        when(sellerReviewRepository.findByOrderId(10L)).thenReturn(Optional.empty());
        when(sellerReviewRepository.save(any(SellerReview.class))).thenAnswer(inv -> inv.getArgument(0));

        SellerReview review = sellerReviewService.createReview(10L, 1L, 5, "Giao hàng nhanh");

        assertEquals(5, review.getRating());
        assertEquals(seller, review.getSeller());
        assertEquals(buyer, review.getBuyer());
    }
}
