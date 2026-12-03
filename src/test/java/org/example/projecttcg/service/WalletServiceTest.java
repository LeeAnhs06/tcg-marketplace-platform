package org.example.projecttcg.service;

import org.example.projecttcg.model.User;
import org.example.projecttcg.model.WalletTransaction;
import org.example.projecttcg.repository.UserRepository;
import org.example.projecttcg.repository.WalletTransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WalletServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private WalletTransactionRepository walletTransactionRepository;

    @InjectMocks
    private WalletService walletService;

    @Test
    void credit_updatesBalanceAndRecordsTransaction() {
        User user = new User();
        user.setId(1L);
        user.setBalance(100.0);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(walletTransactionRepository.save(any(WalletTransaction.class))).thenAnswer(inv -> inv.getArgument(0));

        WalletTransaction tx = walletService.credit(1L, 50.0, WalletTransaction.TransactionType.DEPOSIT, "MANUAL", null, "Nạp tiền");

        assertEquals(150.0, user.getBalance());
        assertEquals(100.0, tx.getBalanceBefore());
        assertEquals(150.0, tx.getBalanceAfter());
        assertEquals(50.0, tx.getAmount());
    }

    @Test
    void debit_throwsWhenInsufficientBalance() {
        User user = new User();
        user.setId(1L);
        user.setBalance(30.0);

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        assertThrows(IllegalArgumentException.class, () ->
                walletService.debit(1L, 50.0, WalletTransaction.TransactionType.ORDER_PAYMENT, "ORDER", 10L, "Thanh toán"));
        verify(walletTransactionRepository, never()).save(any());
    }
}
