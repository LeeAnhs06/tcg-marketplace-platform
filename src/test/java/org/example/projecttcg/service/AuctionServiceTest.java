package org.example.projecttcg.service;

import org.example.projecttcg.model.*;
import org.example.projecttcg.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuctionServiceTest {

    @Mock
    private AuctionRepository auctionRepository;
    @Mock
    private AuctionBidRepository auctionBidRepository;
    @Mock
    private AutoBidRepository autoBidRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private CardRepository cardRepository;

    @InjectMocks
    private AuctionService auctionService;

    @Test
    void buyNow_completesAuctionImmediately() {
        User seller = new User();
        seller.setId(1L);
        User buyer = new User();
        buyer.setId(2L);

        Auction auction = Auction.builder()
                .id(10L)
                .seller(seller)
                .startPrice(100.0)
                .minIncrement(10.0)
                .currentPrice(100.0)
                .buyNowPrice(250.0)
                .endTime(LocalDateTime.now().plusHours(2))
                .status(Auction.AuctionStatus.ACTIVE)
                .build();

        when(auctionRepository.findById(10L)).thenReturn(Optional.of(auction));
        when(userRepository.findById(2L)).thenReturn(Optional.of(buyer));
        when(auctionBidRepository.findByAuctionIdOrderByBidPriceDesc(10L)).thenReturn(List.of());
        when(auctionRepository.save(any(Auction.class))).thenAnswer(inv -> inv.getArgument(0));

        Auction result = auctionService.buyNow(10L, 2L);

        assertEquals(Auction.AuctionStatus.COMPLETED, result.getStatus());
        assertEquals(buyer, result.getWinner());
        assertEquals(250.0, result.getCurrentPrice());
        verify(auctionBidRepository).save(argThat(b -> b.getStatus() == AuctionBid.BidStatus.WON && b.getBidPrice() == 250.0));
    }

    @Test
    void checkAndEndAuctions_marksEndedNoReserveWhenBelowReservePrice() {
        User seller = new User();
        seller.setId(1L);
        User bidder = new User();
        bidder.setId(2L);

        Auction auction = Auction.builder()
                .id(20L)
                .seller(seller)
                .startPrice(50.0)
                .minIncrement(5.0)
                .currentPrice(80.0)
                .reservePrice(100.0)
                .endTime(LocalDateTime.now().minusMinutes(1))
                .status(Auction.AuctionStatus.ACTIVE)
                .build();

        AuctionBid bid = AuctionBid.builder()
                .id(1L)
                .auction(auction)
                .user(bidder)
                .bidPrice(80.0)
                .status(AuctionBid.BidStatus.LEADING)
                .build();

        when(auctionRepository.findByStatusAndEndTimeBefore(eq(Auction.AuctionStatus.ACTIVE), any()))
                .thenReturn(List.of(auction));
        when(auctionBidRepository.findByAuctionIdOrderByBidPriceDesc(20L)).thenReturn(List.of(bid));

        auctionService.checkAndEndAuctions();

        assertEquals(Auction.AuctionStatus.ENDED_NO_RESERVE, auction.getStatus());
        assertNull(auction.getWinner());
        assertEquals(AuctionBid.BidStatus.LOST, bid.getStatus());
    }

    @Test
    void placeBid_triggersCompetingAutoBid() {
        User seller = new User();
        seller.setId(1L);
        User manualBidder = new User();
        manualBidder.setId(2L);
        User autoBidder = new User();
        autoBidder.setId(3L);

        Auction auction = Auction.builder()
                .id(30L)
                .seller(seller)
                .startPrice(100.0)
                .minIncrement(10.0)
                .currentPrice(100.0)
                .endTime(LocalDateTime.now().plusHours(1))
                .status(Auction.AuctionStatus.ACTIVE)
                .build();

        AutoBid autoBid = AutoBid.builder()
                .id(1L)
                .auction(auction)
                .user(autoBidder)
                .maxAmount(150.0)
                .active(true)
                .build();

        when(auctionRepository.findById(30L)).thenReturn(Optional.of(auction));
        when(userRepository.findById(2L)).thenReturn(Optional.of(manualBidder));
        when(auctionBidRepository.findByAuctionIdOrderByBidPriceDesc(30L)).thenReturn(List.of());
        when(auctionBidRepository.save(any(AuctionBid.class))).thenAnswer(inv -> inv.getArgument(0));
        when(autoBidRepository.findByAuctionIdAndActiveTrueOrderByMaxAmountDesc(30L)).thenReturn(List.of(autoBid));

        auctionService.placeBid(30L, 2L, 110.0);

        assertEquals(120.0, auction.getCurrentPrice());
        verify(auctionBidRepository).save(argThat(b -> Boolean.TRUE.equals(b.getIsAutoBid()) && b.getBidPrice() == 120.0));
    }
}
