package org.example.projecttcg.service;

import lombok.RequiredArgsConstructor;
import org.example.projecttcg.model.*;
import org.example.projecttcg.repository.CardRepository;
import org.example.projecttcg.repository.TradeOfferRepository;
import org.example.projecttcg.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TradeService {

    private final TradeOfferRepository tradeOfferRepository;
    private final UserRepository userRepository;
    private final CardRepository cardRepository;
    private final WalletService walletService;
    private final NotificationService notificationService;

    public List<TradeOffer> getUserTrades(Long userId) {
        return tradeOfferRepository.findByProposerIdOrRecipientIdOrderByCreatedAtDesc(userId, userId);
    }

    @Transactional
    public TradeOffer createOffer(Long proposerId, Long recipientId, Long offeredCardId, Long requestedCardId, Double cashAdjustment, String message) {
        if (proposerId.equals(recipientId)) {
            throw new IllegalArgumentException("Không thể tự trao đổi thẻ với chính mình.");
        }
        User proposer = userRepository.findById(proposerId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người đề xuất."));
        User recipient = userRepository.findById(recipientId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người nhận."));
        Card offered = cardRepository.findById(offeredCardId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thẻ đề xuất."));
        Card requested = cardRepository.findById(requestedCardId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thẻ yêu cầu."));

        TradeOffer offer = TradeOffer.builder()
                .proposer(proposer)
                .recipient(recipient)
                .offeredCard(offered)
                .requestedCard(requested)
                .cashAdjustment(cashAdjustment != null ? cashAdjustment : 0.0)
                .message(message)
                .status(TradeOffer.TradeStatus.PENDING)
                .build();
        TradeOffer saved = tradeOfferRepository.save(offer);

        String proposerName = proposer.getEmail();
        notificationService.notify(
                recipient,
                Notification.NotificationType.TRADE_OFFER,
                "Đề nghị trao đổi thẻ mới",
                proposerName + " muốn đổi " + offered.getName() + " lấy " + requested.getName(),
                "/collection"
        );
        return saved;
    }

    @Transactional
    public TradeOffer acceptOffer(Long offerId, Long recipientId) {
        TradeOffer offer = tradeOfferRepository.findById(offerId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đề nghị trao đổi."));
        if (!offer.getRecipient().getId().equals(recipientId)) {
            throw new IllegalArgumentException("Bạn không có quyền chấp nhận đề nghị này.");
        }
        if (offer.getStatus() != TradeOffer.TradeStatus.PENDING) {
            throw new IllegalArgumentException("Đề nghị trao đổi không còn ở trạng thái chờ.");
        }

        double cash = offer.getCashAdjustment() != null ? offer.getCashAdjustment() : 0.0;
        if (cash > 0) {
            walletService.debit(offer.getProposer().getId(), cash, WalletTransaction.TransactionType.ORDER_PAYMENT, "TRADE", offerId, "Bù tiền trao đổi thẻ");
            walletService.credit(offer.getRecipient().getId(), cash, WalletTransaction.TransactionType.SELLER_PAYOUT, "TRADE", offerId, "Nhận tiền bù trao đổi thẻ");
        } else if (cash < 0) {
            double absCash = Math.abs(cash);
            walletService.debit(offer.getRecipient().getId(), absCash, WalletTransaction.TransactionType.ORDER_PAYMENT, "TRADE", offerId, "Bù tiền trao đổi thẻ");
            walletService.credit(offer.getProposer().getId(), absCash, WalletTransaction.TransactionType.SELLER_PAYOUT, "TRADE", offerId, "Nhận tiền bù trao đổi thẻ");
        }

        offer.setStatus(TradeOffer.TradeStatus.ACCEPTED);
        offer.setRespondedAt(LocalDateTime.now());
        return tradeOfferRepository.save(offer);
    }

    @Transactional
    public TradeOffer rejectOffer(Long offerId, Long recipientId) {
        TradeOffer offer = tradeOfferRepository.findById(offerId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đề nghị trao đổi."));
        if (!offer.getRecipient().getId().equals(recipientId)) {
            throw new IllegalArgumentException("Bạn không có quyền từ chối đề nghị này.");
        }
        if (offer.getStatus() != TradeOffer.TradeStatus.PENDING) {
            throw new IllegalArgumentException("Đề nghị trao đổi không còn ở trạng thái chờ.");
        }
        offer.setStatus(TradeOffer.TradeStatus.REJECTED);
        offer.setRespondedAt(LocalDateTime.now());
        return tradeOfferRepository.save(offer);
    }
}
