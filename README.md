# ProjectTCG — TCG Marketplace & Auction Platform

Nền tảng giao dịch, đấu giá trực tuyến và theo dõi giá thẻ bài sưu tầm (Pokémon, Yu-Gi-Oh!, v.v.), tích hợp ví điện tử và cơ chế giữ tiền trung gian (Escrow).

## 🎯 Bài toán giải quyết
- **Minh bạch giá cả**: Theo dõi lịch sử giá thị trường và cảnh báo tự động khi thẻ đạt ngưỡng giá mục tiêu.
- **Giao dịch an toàn**: Áp dụng cơ chế Escrow giữ tiền trung gian theo vòng đời đơn hàng và sổ cái ví điện tử (`WalletTransaction`) để đối soát dòng tiền.
- **Định giá thẻ hiếm**: Hệ thống đấu giá trực tuyến hỗ trợ Auto-Bid (Proxy Bidding), Reserve Price, Buy Now và Anti-Sniping.

## 🧩 Phân hệ nghiệp vụ chính
- **Marketplace & Order Escrow**: Multi-vendor checkout, vòng đời đơn hàng (`CREATED` -> `PAID` -> `SHIPPING` -> `DELIVERED` -> `COMPLETED`), đánh giá người bán (`SellerReview`).
- **Real-time Auction**: Đặt giá tự động (`AutoBid`), giá sàn, mua ngay, tự động gia hạn phút chót.
- **Wallet & Ledger**: Quản lý số dư và ghi nhận toàn bộ lịch sử giao dịch (`DEPOSIT`, `ORDER_PAYMENT`, `SELLER_PAYOUT`, `REFUND`, `PLATFORM_FEE`).
- **Price Intelligence & Collection**: Cảnh báo giá đa kênh (In-App + Email), quản lý bộ sưu tập và đề nghị trao đổi thẻ (`TradeOffer`).
- **RBAC**: Phân quyền `MEMBER`, `SELLER`, `ADMIN`.

## 🛠️ Tech Stack
- **Backend**: Java 17, Spring Boot 3.4, Spring Security, Spring Data JPA, Spring Mail, OAuth2
- **Frontend**: Thymeleaf, HTML/CSS/JS
- **Database**: H2 (Dev) / MySQL (Prod)
- **Build & Test**: Gradle, JUnit 5, Mockito
