package com.rhotels.booking.dto;

/**
 * Record đóng gói kết quả trả về từ Tool kiểm tra phòng trống.
 * Khi validation lỗi, isSuccess = false và message chứa mô tả chi tiết
 * để AI đọc và yêu cầu người dùng đính chính thay vì crash hệ thống.
 */
public record RoomCheckResponse(
    boolean isSuccess,      // true = xử lý thành công, false = dữ liệu lỗi
    boolean isAvailable,    // true = còn phòng, false = hết phòng (chỉ có ý nghĩa khi isSuccess=true)
    double pricePerNight,   // Giá mỗi đêm (VND), 0 nếu hết phòng hoặc lỗi
    String message          // Thông điệp chi tiết cho AI đọc
) {}
