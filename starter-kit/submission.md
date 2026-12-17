# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 01
- **Họ và tên:** Đỗ Hôngf Kỳ
- **Lớp:** HN-KS24-CNTT3
- **Link repository GitHub:** https://github.com/hongky06/HN-KS24-CNTT3_AIDD_Hackathon01
- **Hệ điều hành:** macOS
- **Phiên bản Java, Node.js:** Java 17, Node.js 26.14.0

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này):

```text
project convention: starter-kit/pawcare-clinic/PROJECT_CONVENTIONS.md
specification: starter-kit/pawcare-clinic/SPECIFICATION.md
implementation plan: starter-kit/pawcare-clinic/IMPLEMENTATION_PLAN.md
```

---

## 2. Bằng chứng chạy thật – mục 4.1 (Lọc theo tên, huỷ đơn)

Ghi đầu vào và kết quả chạy thật: ca thành công và ca lỗi (VD: lọc `" milo "`, trạng thái `UNKNOWN`, huỷ đơn đã huỷ, huỷ đơn không tồn tại).

```shell
curl 'http://127.0.0.1:8080/api/stays?petName=%20milo%20'
curl 'http://127.0.0.1:8080/api/stays?status=UNKNOWN'
curl -X PATCH 'http://127.0.0.1:8080/api/stays/1/cancel'
curl -X PATCH 'http://127.0.0.1:8080/api/stays/1/cancel'
curl -X PATCH 'http://127.0.0.1:8080/api/stays/999/cancel'
```

```text
`petName=%20milo%20` trả đúng Milo. `UNKNOWN` trả HTTP 400: {"error":"Invalid status filter"}.
Huỷ id 1 lần đầu trả HTTP 200 với status CANCELLED và dòng dữ liệu vẫn tồn tại.
Huỷ id 1 lần hai trả HTTP 409: {"error":"Only BOOKED stays can be cancelled"}.
Huỷ id 999 trả HTTP 404: {"error":"Stay not found"}.
```

---

## 3. Bằng chứng chạy thật – mục 4.2 (Đổi lịch và lịch sử)

Ghi các ca: phí 0, phí 15%, phí 30%, đổi quá 2 lần, ngày mới đủ chỗ, ngày mới sai, đơn đã qua ngày nhận chuồng, xem lịch sử.

```shell
curl -X PATCH -H 'Content-Type: application/json' -d '{"newDate":"2026-12-27"}' http://127.0.0.1:8080/api/stays/1/reschedule
curl -X PATCH -H 'Content-Type: application/json' -d '{"newDate":"2026-12-22"}' http://127.0.0.1:8080/api/stays/15/reschedule
curl -X PATCH -H 'Content-Type: application/json' -d '{"newDate":"2026-12-21"}' http://127.0.0.1:8080/api/stays/3/reschedule
curl -X PATCH -H 'Content-Type: application/json' -d '{"newDate":"2026-12-25"}' http://127.0.0.1:8080/api/stays/10/reschedule
curl -X PATCH -H 'Content-Type: application/json' -d '{"newDate":"2026-12-26"}' http://127.0.0.1:8080/api/stays/11/reschedule
```

```text
Milo id 1 đổi 2026-12-25 sang 2026-12-27, báo trước 5 ngày, fee 0; lịch sử có oldDate/newDate/daysBefore/fee/createdAt.
Lu id 15 đổi từ 2026-12-21 sang 2026-12-22, báo trước 1 ngày, fee 60.000.
Lucky id 3 đổi đúng ngày nhận 2026-12-20 sang 2026-12-21, báo trước 0 ngày, fee 150.000.
Tom id 10 (đã rescheduleCount 2) trả 409 maximum reschedule limit.
Pi id 16 (ngày nhận đã qua) trả 409 cannot reschedule passed check-in date.
Mun id 11 đổi sang 2026-12-26, SMALL đã có 4 đơn BOOKED id 6-9, trả 409 no available SMALL kennel.
Ngày 2026-02-31 trả 400 is not a valid calendar date.
```

---

## 4. Bằng chứng chạy thật – mục 4.3 (Hoàn tất đơn và báo cáo)

Ghi các ca: hoàn tất có `PAW10`, giảm chạm mức 100.000, không nhập mã, mã sai hoặc đơn 1 đêm, đơn chưa tới ngày nhận chuồng, đổi/huỷ sau khi hoàn tất, báo cáo một ngày, báo cáo thiếu ngày.

```shell
curl -X POST -H 'Content-Type: application/json' -d '{"loyaltyCode":"PAW10"}' http://127.0.0.1:8080/api/stays/3/complete
curl -X POST -H 'Content-Type: application/json' -d '{}' http://127.0.0.1:8080/api/stays/13/complete
curl -X POST -H 'Content-Type: application/json' -d '{"loyaltyCode":"BAD"}' http://127.0.0.1:8080/api/stays/16/complete
curl 'http://127.0.0.1:8080/api/reports/daily?date=2026-12-19'
curl 'http://127.0.0.1:8080/api/reports/daily?date=2026-02-31'
```

```text
Lucky id 3 hoàn tất với PAW10: discount 50.000, finalAmount 450.000.
Coco id 13 không nhập mã: discount 0, finalAmount 200.000.
Pi id 16 nhập mã BAD: HTTP 400 invalid loyaltyCode.
Đơn 1 đêm được tạo với ngày nhận TODAY, nhập PAW10 trả HTTP 400 PAW10 requires at least 2 nights.
Hoàn tất đơn 1 ngày nhận trong tương lai trả HTTP 409.
Huỷ/đổi đơn COMPLETED id 5 đều trả HTTP 409.
Báo cáo 2026-12-19: SMALL booked 1/available 3, LARGE 1/available 3; 2 đơn hoàn tất, totalPrice 650.000, totalFee 60.000, discount 40.000, finalAmount 670.000.
Ngày báo cáo thiếu/sai trả 400.
```

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | `stay.setStatus(CANCELLED);` trong `cancelStay`, ngay sau khi tìm đơn, nhưng không còn kiểm tra `stay.getStatus() == BOOKED`. | Huỷ lại id 4 Kiki đang CANCELLED hoặc id 5 Max đang COMPLETED đều bị đổi thành CANCELLED thay vì trả 409. | Thêm kiểm tra trạng thái: nếu status != BOOKED thì ném ApiException 409 trước khi setStatus. |
| 2 | `long daysBefore = ChronoUnit.DAYS.between(stay.getCheckInDate(), newDate);` và dùng biến này để tính phí. | Milo id 1 đổi ngày nhận từ 2026-12-25 sang 2026-12-27: mã tính 2 ngày và 15% phí (60.000) thay vì báo trước 5 ngày và phí 0. | Tính `ChronoUnit.DAYS.between(today, stay.getCheckInDate())`, với fee 0 cho ≥3, 15% cho 1-2, 30% cho 0, âm thì 409. |
| 3 | `countByCheckInDateAndStatus(newDate, StayStatus.BOOKED)` không truyền kennelType. | Khi SMALL đã đủ 4 đơn trên 2026-12-26, đổi một đơn LARGE sang cùng ngày vẫn bị chặn hoặc kiểm đếm sai sức chứa theo từng loại thay vì đếm riêng SMALL/LARGE. | Dùng `countByCheckInDateAndKennelTypeAndStatus(newDate, stay.getKennelType(), StayStatus.BOOKED)` với ngưỡng 4 cho đúng loại chuồng. |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
git log --oneline
7065b12 Implement PawCare business features and evidence
d0837e4 Initial starter kit

git diff --stat d0837e4 HEAD
16 files changed, 596 insertions(+), 20 deletions(-)

git status
On branch main
nothing to commit, working tree clean

npm run build
vite v5.4.21 building for production...
32 modules transformed.
✓ built in 340ms

Backend: JAVA_HOME pointing to Java 17, ./gradlew compileJava
BUILD SUCCESSFUL
```
