package org.example.projecttcg.service;

import lombok.RequiredArgsConstructor;
import org.example.projecttcg.model.User;
import org.example.projecttcg.model.WalletTransaction;
import org.example.projecttcg.repository.UserRepository;
import org.example.projecttcg.repository.WalletTransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WalletService {

    private final UserRepository userRepository;
    private final WalletTransactionRepository walletTransactionRepository;

    public List<WalletTransaction> getUserTransactions(Long userId) {
        return walletTransactionRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public WalletTransaction credit(Long userId, Double amount, WalletTransaction.TransactionType type, String refType, Long refId, String description) {
        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException("Số tiền phải lớn hơn 0.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng."));

        double before = user.getBalance() != null ? user.getBalance() : 0.0;
        double after = before + amount;
        user.setBalance(after);
        userRepository.save(user);

        WalletTransaction tx = WalletTransaction.builder()
                .user(user)
                .type(type)
                .amount(amount)
                .balanceBefore(before)
                .balanceAfter(after)
                .referenceType(refType)
                .referenceId(refId)
                .description(description)
                .build();
        return walletTransactionRepository.save(tx);
    }

    @Transactional
    public WalletTransaction debit(Long userId, Double amount, WalletTransaction.TransactionType type, String refType, Long refId, String description) {
        if (amount == null || amount <= 0) {
            throw new IllegalArgumentException("Số tiền phải lớn hơn 0.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng."));

        double before = user.getBalance() != null ? user.getBalance() : 0.0;
        if (before < amount) {
            throw new IllegalArgumentException("Số dư tài khoản không đủ.");
        }
        double after = before - amount;
        user.setBalance(after);
        userRepository.save(user);

        WalletTransaction tx = WalletTransaction.builder()
                .user(user)
                .type(type)
                .amount(amount)
                .balanceBefore(before)
                .balanceAfter(after)
                .referenceType(refType)
                .referenceId(refId)
                .description(description)
                .build();
        return walletTransactionRepository.save(tx);
    }
}
