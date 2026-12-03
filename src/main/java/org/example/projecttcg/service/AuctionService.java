package org.example.projecttcg.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.projecttcg.model.*;
import org.example.projecttcg.repository.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuctionService {

    private final AuctionRepository auctionRepository;
    private final AuctionBidRepository auctionBidRepository;
    private final AutoBidRepository autoBidRepository;
    private final UserRepository userRepository;
    private final CardRepository cardRepository;

    public List<Auction> getActiveAuctions() {
        return auctionRepository.findByStatus(Auction.AuctionStatus.ACTIVE);
    }

    public Auction getAuctionById(Long id) {
        return auctionRepository.findById(id).orElse(null);
    }

    public List<AuctionBid> getBidsForAuction(Long auctionId) {
        return auctionBidRepository.findByAuctionIdOrderByBidPriceDesc(auctionId);
    }

    @Transactional
    public Auction createAuction(Long sellerId, Long cardId, Double startPrice, Double minIncrement, LocalDateTime endTime, Listing.CardCondition condition, String description) {
        return createAuction(sellerId, cardId, startPrice, minIncrement, endTime, condition, description, null, null);
    }

    @Transactional
    public Auction createAuction(Long sellerId, Long cardId, Double startPrice, Double minIncrement, LocalDateTime endTime, Listing.CardCondition condition, String description, Double reservePrice, Double buyNowPrice) {
        User seller = userRepository.findById(sellerId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người bán."));
        Card card = cardRepository.findById(cardId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thẻ bài."));

        if (endTime.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Thời gian kết thúc phải ở tương lai.");
        }

        Auction auction = Auction.builder()
                .seller(seller)
                .card(card)
                .startPrice(startPrice)
                .minIncrement(minIncrement)
                .currentPrice(startPrice)
                .endTime(endTime)
                .cardCondition(condition)
                .status(Auction.AuctionStatus.ACTIVE)
                .reservePrice(reservePrice)
                .buyNowPrice(buyNowPrice)
                .description(description)
                .build();

        return auctionRepository.save(auction);
    }

    @Transactional
    public AuctionBid placeBid(Long auctionId, Long userId, Double bidPrice) {
        Auction auction = auctionRepository.findById(auctionId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiên đấu giá."));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng."));

        if (auction.getStatus() != Auction.AuctionStatus.ACTIVE || auction.getEndTime().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Phiên đấu giá đã kết thúc hoặc không còn hoạt động.");
        }

        if (auction.getSeller().getId().equals(userId)) {
            throw new IllegalArgumentException("Bạn không thể đấu giá trên thẻ bài của chính mình.");
        }

        List<AuctionBid> existingBids = auctionBidRepository.findByAuctionIdOrderByBidPriceDesc(auctionId);
        double minRequiredBid = auction.getCurrentPrice() + (existingBids.isEmpty() ? 0.0 : auction.getMinIncrement());
        if (bidPrice < minRequiredBid) {
            throw new IllegalArgumentException("Mức giá đặt phải tối thiểu là " + minRequiredBid + "đ.");
        }

        for (AuctionBid prev : existingBids) {
            if (prev.getStatus() == AuctionBid.BidStatus.LEADING) {
                prev.setStatus(AuctionBid.BidStatus.OUTBID);
                auctionBidRepository.save(prev);
            }
        }

        AuctionBid bid = AuctionBid.builder()
                .auction(auction)
                .user(user)
                .bidPrice(bidPrice)
                .bidTime(LocalDateTime.now())
                .isAutoBid(false)
                .status(AuctionBid.BidStatus.LEADING)
                .build();

        AuctionBid savedBid = auctionBidRepository.save(bid);

        // Update current price and bid count
        auction.setCurrentPrice(bidPrice);
        auction.setBidCount((auction.getBidCount() == null ? 0 : auction.getBidCount()) + 1);

        // Anti-Sniping Mechanism: Extend by 3 minutes if bid placed in final 2 minutes
        if (auction.getEndTime().isBefore(LocalDateTime.now().plusMinutes(2))) {
            auction.setEndTime(auction.getEndTime().plusMinutes(3));
            auction.setExtendedCount((auction.getExtendedCount() == null ? 0 : auction.getExtendedCount()) + 1);
            log.info("Auction ID {} extended by 3 minutes due to a last-minute bid.", auctionId);
        }

        auctionRepository.save(auction);
        resolveAutoBids(auction, userId);
        return savedBid;
    }

    @Transactional
    public AutoBid setAutoBid(Long auctionId, Long userId, Double maxAmount) {
        Auction auction = auctionRepository.findById(auctionId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiên đấu giá."));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng."));

        if (auction.getStatus() != Auction.AuctionStatus.ACTIVE || auction.getEndTime().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Phiên đấu giá đã kết thúc hoặc không còn hoạt động.");
        }
        if (auction.getSeller().getId().equals(userId)) {
            throw new IllegalArgumentException("Bạn không thể đặt auto-bid trên thẻ bài của chính mình.");
        }
        double minRequired = auction.getCurrentPrice() + auction.getMinIncrement();
        if (maxAmount < minRequired) {
            throw new IllegalArgumentException("Mức giá tối đa phải lớn hơn hoặc bằng " + minRequired + "đ.");
        }

        AutoBid autoBid = autoBidRepository.findByAuctionIdAndUserId(auctionId, userId)
                .orElse(AutoBid.builder().auction(auction).user(user).build());
        autoBid.setMaxAmount(maxAmount);
        autoBid.setActive(true);
        autoBid.setUpdatedAt(LocalDateTime.now());
        AutoBid saved = autoBidRepository.save(autoBid);

        List<AuctionBid> currentBids = auctionBidRepository.findByAuctionIdOrderByBidPriceDesc(auctionId);
        Long currentLeaderId = currentBids.isEmpty() ? null : currentBids.get(0).getUser().getId();
        if (!userId.equals(currentLeaderId)) {
            double nextBid = currentBids.isEmpty() ? auction.getStartPrice() : auction.getCurrentPrice() + auction.getMinIncrement();
            if (nextBid <= maxAmount) {
                placeAutoBidInternal(auction, user, nextBid);
                resolveAutoBids(auction, userId);
            }
        }
        return saved;
    }

    @Transactional
    public Auction buyNow(Long auctionId, Long userId) {
        Auction auction = auctionRepository.findById(auctionId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiên đấu giá."));
        User buyer = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng."));

        if (auction.getStatus() != Auction.AuctionStatus.ACTIVE || auction.getEndTime().isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Phiên đấu giá đã kết thúc hoặc không còn hoạt động.");
        }
        if (auction.getBuyNowPrice() == null) {
            throw new IllegalArgumentException("Phiên đấu giá này không hỗ trợ Mua Ngay.");
        }
        if (auction.getSeller().getId().equals(userId)) {
            throw new IllegalArgumentException("Bạn không thể mua thẻ bài của chính mình.");
        }

        List<AuctionBid> existingBids = auctionBidRepository.findByAuctionIdOrderByBidPriceDesc(auctionId);
        for (AuctionBid prev : existingBids) {
            if (prev.getStatus() == AuctionBid.BidStatus.LEADING) {
                prev.setStatus(AuctionBid.BidStatus.LOST);
                auctionBidRepository.save(prev);
            }
        }

        AuctionBid winBid = AuctionBid.builder()
                .auction(auction)
                .user(buyer)
                .bidPrice(auction.getBuyNowPrice())
                .bidTime(LocalDateTime.now())
                .isAutoBid(false)
                .status(AuctionBid.BidStatus.WON)
                .build();
        auctionBidRepository.save(winBid);

        auction.setCurrentPrice(auction.getBuyNowPrice());
        auction.setBidCount((auction.getBidCount() == null ? 0 : auction.getBidCount()) + 1);
        auction.setWinner(buyer);
        auction.setStatus(Auction.AuctionStatus.COMPLETED);
        auction.setEndTime(LocalDateTime.now());
        return auctionRepository.save(auction);
    }

    private void resolveAutoBids(Auction auction, Long lastBidderId) {
        List<AutoBid> activeAutoBids = autoBidRepository.findByAuctionIdAndActiveTrueOrderByMaxAmountDesc(auction.getId());
        for (AutoBid autoBid : activeAutoBids) {
            if (autoBid.getUser().getId().equals(lastBidderId)) {
                continue;
            }
            double nextBid = auction.getCurrentPrice() + auction.getMinIncrement();
            if (autoBid.getMaxAmount() >= nextBid) {
                placeAutoBidInternal(auction, autoBid.getUser(), nextBid);
                lastBidderId = autoBid.getUser().getId();
                break;
            }
        }
    }

    private void placeAutoBidInternal(Auction auction, User user, double bidPrice) {
        List<AuctionBid> existingBids = auctionBidRepository.findByAuctionIdOrderByBidPriceDesc(auction.getId());
        for (AuctionBid prev : existingBids) {
            if (prev.getStatus() == AuctionBid.BidStatus.LEADING) {
                prev.setStatus(AuctionBid.BidStatus.OUTBID);
                auctionBidRepository.save(prev);
            }
        }

        AuctionBid auto = AuctionBid.builder()
                .auction(auction)
                .user(user)
                .bidPrice(bidPrice)
                .bidTime(LocalDateTime.now())
                .isAutoBid(true)
                .status(AuctionBid.BidStatus.LEADING)
                .build();
        auctionBidRepository.save(auto);

        auction.setCurrentPrice(bidPrice);
        auction.setBidCount((auction.getBidCount() == null ? 0 : auction.getBidCount()) + 1);
        auctionRepository.save(auction);
    }

    @Scheduled(fixedRate = 30000) // Scan every 30 seconds
    @Transactional
    public void checkAndEndAuctions() {
        LocalDateTime now = LocalDateTime.now();
        List<Auction> activeExpired = auctionRepository.findByStatusAndEndTimeBefore(Auction.AuctionStatus.ACTIVE, now);

        for (Auction auction : activeExpired) {
            try {
                List<AuctionBid> bids = auctionBidRepository.findByAuctionIdOrderByBidPriceDesc(auction.getId());
                if (!bids.isEmpty()) {
                    AuctionBid highestBid = bids.get(0);
                    if (auction.getReservePrice() != null && auction.getCurrentPrice() < auction.getReservePrice()) {
                        auction.setStatus(Auction.AuctionStatus.ENDED_NO_RESERVE);
                        for (AuctionBid b : bids) {
                            b.setStatus(AuctionBid.BidStatus.LOST);
                            auctionBidRepository.save(b);
                        }
                        log.info("Auction ID {} ended without meeting reserve price {}.", auction.getId(), auction.getReservePrice());
                    } else {
                        auction.setWinner(highestBid.getUser());
                        auction.setStatus(Auction.AuctionStatus.COMPLETED);
                        for (int i = 0; i < bids.size(); i++) {
                            AuctionBid b = bids.get(i);
                            b.setStatus(i == 0 ? AuctionBid.BidStatus.WON : AuctionBid.BidStatus.LOST);
                            auctionBidRepository.save(b);
                        }
                        log.info("Auction ID {} completed. Winner is User ID {}.", auction.getId(), highestBid.getUser().getId());
                    }
                } else {
                    auction.setStatus(Auction.AuctionStatus.CANCELLED);
                    log.info("Auction ID {} cancelled. No bids were placed.", auction.getId());
                }
                auctionRepository.save(auction);
            } catch (Exception e) {
                log.error("Lỗi khi kết thúc phiên đấu giá ID " + auction.getId(), e);
            }
        }
    }

    @Transactional
    public void payAuction(Long auctionId, Long userId) {
        Auction auction = auctionRepository.findById(auctionId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy phiên đấu giá."));

        if (auction.getStatus() != Auction.AuctionStatus.COMPLETED) {
            throw new IllegalArgumentException("Phiên đấu giá chưa hoàn thành.");
        }

        if (auction.getWinner() == null || !auction.getWinner().getId().equals(userId)) {
            throw new IllegalArgumentException("Bạn không phải là người chiến thắng phiên đấu giá này.");
        }

        if (auction.getIsPaid()) {
            throw new IllegalArgumentException("Hóa đơn đấu giá này đã được thanh toán rồi.");
        }

        User winner = auction.getWinner();
        User seller = auction.getSeller();
        double price = auction.getCurrentPrice();

        if (winner.getBalance() < price) {
            throw new IllegalArgumentException("Số dư tài khoản không đủ để thanh toán. Vui lòng nạp thêm tiền.");
        }

        winner.setBalance(winner.getBalance() - price);
        seller.setBalance(seller.getBalance() + price);

        userRepository.save(winner);
        userRepository.save(seller);

        auction.setIsPaid(true);
        auctionRepository.save(auction);
        log.info("Auction ID {} paid successfully. {} transferred from User {} to User {}.", auctionId, price, winner.getId(), seller.getId());
    }
}
