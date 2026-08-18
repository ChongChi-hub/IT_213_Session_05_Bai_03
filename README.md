# Bài 3: Đọc hiểu & Dò lỗi — Lập trình phòng thủ chống ảo tưởng tham số

**Sinh viên thực hiện:** Đào Trọng Trí (Mã SV: PTIT062)

## 1. Phân Tích Các Lỗi Logic Và Điểm Yếu Của Code Gốc

| # | Lỗi | Nguyên nhân gốc | Hậu quả |
|---|---|---|---|
| 1 | **NullPointerException** | LLM truyền `null` cho `checkIn/checkOut/roomType` khi khách chưa cung cấp đủ thông tin → `LocalDate.parse(null)` và `equalsIgnoreCase(null)` đều nổ NPE | HTTP 500 — Crash toàn bộ request |
| 2 | **DateTimeParseException** | LLM truyền sai format `"15-07-2026"` thay vì `"2026-07-15"`, hoặc truyền chuỗi tương đối `"tomorrow"` → `LocalDate.parse()` thất bại | HTTP 500 — Crash toàn bộ request |
| 3 | **IllegalArgumentException phá luồng** | `throw new IllegalArgumentException(...)` khi `start.isAfter(end)` → Exception lan truyền lên tầng Spring AI Engine → Ngắt hoàn toàn cuộc hội thoại thay vì cho AI cơ hội hỏi lại user | AI bị "chết giữa chừng", client nhận HTTP 500 thay vì câu hỏi đính chính |
| 4 | **Tham số rời rạc (3 String)** | Không đóng gói thành Record → Spring AI không thể sinh JSON Schema chặt chẽ → LLM dễ truyền sai vị trí tham số | Gán nhầm `roomType` vào `checkIn` |

## 2. Giải Trình Giải Pháp Validate Phòng Thủ

Em áp dụng 4 tầng validation trước khi thực thi logic nghiệp vụ:

```
[Tham số từ LLM] → [Check null/blank] → [Check regex yyyy-MM-dd] → [Try-catch parse] → [Check logic start < end] → [Logic nghiệp vụ]
```

**Nguyên tắc cốt lõi: KHÔNG BAO GIỜ ném Exception ra ngoài.** Mọi lỗi đều được đóng gói thành `RoomCheckResponse(isSuccess=false, message="Lỗi: ...")`. AI đọc message này và tự động phản hồi yêu cầu khách hàng đính chính, giữ cho cuộc hội thoại liên tục, không bị gián đoạn.

## 3. Mã Nguồn Java Sau Khi Refactor

### `RoomCheckRequest.java` (Record đóng gói tham số đầu vào)
```java
public record RoomCheckRequest(
    String checkIn,    // yyyy-MM-dd
    String checkOut,   // yyyy-MM-dd
    String roomType    // Deluxe, Standard, Suite
) {}
```

### `RoomCheckResponse.java` (Record đóng gói kết quả đầu ra)
```java
public record RoomCheckResponse(
    boolean isSuccess,      // true = thành công, false = dữ liệu lỗi
    boolean isAvailable,    // true = còn phòng
    double pricePerNight,   // Giá VND/đêm
    String message          // Thông điệp cho AI đọc
) {}
```

### `BookingService.java` (Refactored — xem đầy đủ trong project)

Các điểm cải tiến chính:
- **Tham số đóng gói bằng Record** `RoomCheckRequest` thay cho 3 String rời.
- **4 tầng validation phòng thủ**: null → regex → try-catch parse → logic start < end.
- **Không throw Exception** — trả `RoomCheckResponse(isSuccess=false)` kèm message hướng dẫn AI hỏi lại user.
- **Kết quả đóng gói bằng Record** `RoomCheckResponse` thay cho String thô.

*(Xem mã nguồn đầy đủ tại `src/main/java/com/rhotels/booking/service/BookingService.java`)*
