package org.example.projecttcg.service;

import lombok.RequiredArgsConstructor;
import org.example.projecttcg.model.Listing;
import org.example.projecttcg.model.PriceAlert;
import org.example.projecttcg.repository.PriceAlertRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PriceAlertService {

    private final PriceAlertRepository priceAlertRepository;
    private final EmailService emailService;
    private final NotificationService notificationService;

    public List<PriceAlert> getAlertsByUserId(Long userId) {
        return priceAlertRepository.findByUserId(userId);
    }

    @Transactional
    public PriceAlert createAlert(PriceAlert alert) {
        alert.setStatus(PriceAlert.AlertStatus.ACTIVE);
        return priceAlertRepository.save(alert);
    }

    @Transactional
    public void checkAndTriggerAlerts(Long cardId, double currentMarketPrice) {
        List<PriceAlert> activeAlerts = priceAlertRepository.findByCardIdAndStatus(cardId, PriceAlert.AlertStatus.ACTIVE);
        for (PriceAlert alert : activeAlerts) {
            boolean isBelow = alert.getCondition() == null || alert.getCondition() == PriceAlert.AlertCondition.BELOW_TARGET;
            boolean triggered = isBelow
                    ? currentMarketPrice <= alert.getTargetPrice()
                    : currentMarketPrice >= alert.getTargetPrice();
            if (triggered) {
                alert.setStatus(PriceAlert.AlertStatus.TRIGGERED);
                priceAlertRepository.save(alert);
                if (alert.getUser() != null) {
                    String cardName = alert.getCard() != null ? alert.getCard().getName() : "Card #" + cardId;
                    notificationService.notify(
                            alert.getUser(),
                            org.example.projecttcg.model.Notification.NotificationType.PRICE_ALERT,
                            "Cảnh báo giá: " + cardName,
                            String.format("Thẻ %s đã đạt mức giá $%.2f (mục tiêu: $%.2f).", cardName, currentMarketPrice, alert.getTargetPrice()),
                            "/cards/" + cardId
                    );
                    if (alert.getUser().getEmail() != null) {
                        emailService.sendPriceAlertEmail(
                                alert.getUser().getEmail(),
                                cardName,
                                alert.getTargetPrice(),
                                currentMarketPrice
                        );
                    }
                }
            }
        }
    }

    @Transactional
    public void snoozeAlert(Long alertId) {
        PriceAlert alert = priceAlertRepository.findById(alertId)
                .orElseThrow(() -> new IllegalArgumentException("Alert not found"));
        alert.setStatus(PriceAlert.AlertStatus.SNOOZED);
        priceAlertRepository.save(alert);
    }

    @Transactional
    public void disableAlert(Long alertId) {
        PriceAlert alert = priceAlertRepository.findById(alertId)
                .orElseThrow(() -> new IllegalArgumentException("Alert not found"));
        alert.setStatus(PriceAlert.AlertStatus.DISABLED);
        priceAlertRepository.save(alert);
    }

    @Transactional
    public void deleteAlert(Long alertId) {
        priceAlertRepository.deleteById(alertId);
    }
}
