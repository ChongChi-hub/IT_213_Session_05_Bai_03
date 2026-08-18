package com.rhotels.booking.dto;

/**
 * Record đóng gói tham số đầu vào cho Tool kiểm tra phòng trống.
 * Thay thế cho 3 biến String rời rạc để Spring AI sinh JSON Schema chặt chẽ hơn.
 */
public record RoomCheckRequest(
    String checkIn,    // Định dạng yyyy-MM-dd
    String checkOut,   // Định dạng yyyy-MM-dd
    String roomType    // Deluxe, Standard, Suite
) {}
