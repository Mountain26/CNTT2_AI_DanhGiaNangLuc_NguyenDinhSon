# Bài làm Applied AI

Họ tên: Nguyễn Đình Sơn (theo tên repository; người nộp cần xác nhận)
Mã sinh viên:
Lớp:
Repository: https://github.com/Mountain26/CNTT2_AI_DanhGiaNangLuc_NguyenDinhSon
Công cụ AI đã dùng: Codex. Nhật ký dưới đây mô tả công việc thực tế của agent; không khẳng định người nộp đã tự chạy các lệnh.

## 1. Nhật ký dùng AI (Mục 4.4 – tối thiểu 5 dòng, mỗi dòng đủ 4 cột)

| # | Bạn hỏi / giao việc gì cho AI | AI trả lời / sinh ra gì (tóm tắt) | Bạn giữ, sửa hay bỏ – vì sao | Bạn kiểm chứng bằng cách nào (lệnh, test, kết quả) |
|---|---|---|---|---|
| 1 | Push bản gốc trước với tên first commit | Khởi tạo Git riêng, kiểm tra tệp và push mã gốc | Giữ bản gốc nguyên trạng để có mốc so sánh | Agent so khớp HEAD và origin/main: faeeb65; không có khóa thật trong commit |
| 2 | Triển khai theo đề, sửa B1–B3 có kiểm chứng | Viết TicketRegressionTest trước rồi sửa tối thiểu TicketService | Giữ ba sửa đổi đúng luồng trạng thái và thứ tự đề bài | Agent chạy test trên bản gốc: 3/3 thất bại; chạy lại toàn bộ sau sửa |
| 3 | Tiếp tục Mục 4.2 theo đặc tả | Thêm assign, sla-breaches, stats và TicketFeaturesTest | Giữ SLA theo giờ tròn, so sánh >, trễ giảm rồi id tăng; bổ sung kiểm tra bộ lọc sai | Agent chạy gradlew test: toàn bộ 10 test đạt; có biên SLA, dữ liệu rỗng, rollback |
| 4 |  |  |  |  |
| 5 |  |  |  |  |

## 2. Lỗi đã sửa (Mục 4.1)

| Lỗi | Nguyên nhân (tệp, dòng) | Cách sửa | Test chứng minh |
|---|---|---|---|
| B1 | TicketService.java:43 bản gốc dùng ascending cho createdAt và id | Đổi cả hai thành descending | newestFirstIncludingIdTie: cùng createdAt phải lấy id lớn trước |
| B2 | TicketService.java:23 bản gốc cho OPEN chuyển CLOSED | OPEN chỉ chuyển IN_PROGRESS | cannotCloseOpenTicket: lỗi INVALID_TRANSITION |
| B3 | TicketService.java:65 bản gốc chỉ ghi thời điểm khi CLOSED | Ghi khi RESOLVED; mở lại xóa thời điểm | resolveSetsTimestampReopenClearsIt |

## 3. Tính năng AI POST /api/ai/triage (Mục 4.3)

### Prompt hệ thống bạn dùng (dán nguyên văn)

### Bạn xử lý thế nào khi mô hình trả sai định dạng, bịa dữ liệu, hoặc dịch vụ lỗi

### Một lần AI (trợ lý lập trình) gợi ý sai và bạn phát hiện ra
