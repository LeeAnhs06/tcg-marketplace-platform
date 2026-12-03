package org.example.projecttcg.service;

import org.example.projecttcg.model.Card;
import org.example.projecttcg.model.PriceAlert;
import org.example.projecttcg.model.User;
import org.example.projecttcg.repository.PriceAlertRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PriceAlertServiceTest {

    @Mock
    private PriceAlertRepository priceAlertRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private PriceAlertService priceAlertService;

    @Test
    void checkAndTriggerAlerts_triggersAndSendsEmailWhenPriceDropsToTarget() {
        User user = new User();
        user.setEmail("buyer@example.com");

        Card card = new Card();
        card.setId(10L);
        card.setName("Charizard");

        PriceAlert alert = new PriceAlert();
        alert.setId(1L);
        alert.setUser(user);
        alert.setCard(card);
        alert.setTargetPrice(50.0);
        alert.setStatus(PriceAlert.AlertStatus.ACTIVE);

        when(priceAlertRepository.findByCardIdAndStatus(10L, PriceAlert.AlertStatus.ACTIVE))
                .thenReturn(List.of(alert));

        priceAlertService.checkAndTriggerAlerts(10L, 45.0);

        assertEquals(PriceAlert.AlertStatus.TRIGGERED, alert.getStatus());
        verify(priceAlertRepository).save(alert);
        verify(emailService).sendPriceAlertEmail("buyer@example.com", "Charizard", 50.0, 45.0);
    }

    @Test
    void checkAndTriggerAlerts_doesNotTriggerWhenPriceAboveTarget() {
        PriceAlert alert = new PriceAlert();
        alert.setId(2L);
        alert.setTargetPrice(50.0);
        alert.setStatus(PriceAlert.AlertStatus.ACTIVE);

        when(priceAlertRepository.findByCardIdAndStatus(10L, PriceAlert.AlertStatus.ACTIVE))
                .thenReturn(List.of(alert));

        priceAlertService.checkAndTriggerAlerts(10L, 60.0);

        assertEquals(PriceAlert.AlertStatus.ACTIVE, alert.getStatus());
        verify(priceAlertRepository, never()).save(any());
        verifyNoInteractions(emailService);
    }
}
