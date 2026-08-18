package com.rhotels.booking.service;

import com.rhotels.booking.dto.RoomCheckRequest;
import com.rhotels.booking.dto.RoomCheckResponse;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@Service
public class BookingService {

    // Regex kiểm tra định dạng yyyy-MM-dd trước khi parse
    private static final String DATE_REGEX = "^\\d{4}-\\d{2}-\\d{2}$";

    @Tool(description = "Kiểm tra tình trạng phòng trống khách sạn. "
            + "Tham số: checkIn (ngày nhận phòng, yyyy-MM-dd), checkOut (ngày trả phòng, yyyy-MM-dd), "
            + "roomType (loại phòng: Deluxe, Standard, Suite). "
            + "Nếu dữ liệu không hợp lệ, sẽ trả về isSuccess=false kèm message hướng dẫn sửa.")
    public RoomCheckResponse getRoomAvailability(RoomCheckRequest request) {

        // ===== VALIDATION 1: Kiểm tra null =====
        if (request.checkIn() == null || request.checkIn().isBlank()) {
            return new RoomCheckResponse(false, false, 0,
                    "Lỗi: Thiếu ngày nhận phòng (checkIn). Vui lòng hỏi lại khách hàng ngày check-in.");
        }
        if (request.checkOut() == null || request.checkOut().isBlank()) {
            return new RoomCheckResponse(false, false, 0,
                    "Lỗi: Thiếu ngày trả phòng (checkOut). Vui lòng hỏi lại khách hàng ngày check-out.");
        }
        if (request.roomType() == null || request.roomType().isBlank()) {
            return new RoomCheckResponse(false, false, 0,
                    "Lỗi: Thiếu loại phòng (roomType). Vui lòng hỏi lại khách hàng muốn loại phòng nào (Deluxe, Standard, Suite).");
        }

        // ===== VALIDATION 2: Kiểm tra định dạng ngày bằng Regex trước khi parse =====
        if (!request.checkIn().matches(DATE_REGEX)) {
            return new RoomCheckResponse(false, false, 0,
                    "Lỗi: Ngày nhận phòng '%s' không đúng định dạng yyyy-MM-dd. Hãy yêu cầu khách hàng cung cấp lại.".formatted(request.checkIn()));
        }
        if (!request.checkOut().matches(DATE_REGEX)) {
            return new RoomCheckResponse(false, false, 0,
                    "Lỗi: Ngày trả phòng '%s' không đúng định dạng yyyy-MM-dd. Hãy yêu cầu khách hàng cung cấp lại.".formatted(request.checkOut()));
        }

        // ===== VALIDATION 3: Parse ngày an toàn (dù regex đúng, vẫn try-catch phòng edge case) =====
        LocalDate startDate;
        LocalDate endDate;
        try {
            startDate = LocalDate.parse(request.checkIn());
            endDate = LocalDate.parse(request.checkOut());
        } catch (DateTimeParseException e) {
            return new RoomCheckResponse(false, false, 0,
                    "Lỗi: Ngày tháng không hợp lệ. Hãy kiểm tra lại giá trị checkIn và checkOut.");
        }

        // ===== VALIDATION 4: Logic nghiệp vụ - ngày nhận phòng phải trước ngày trả phòng =====
        if (startDate.isAfter(endDate)) {
            return new RoomCheckResponse(false, false, 0,
                    "Lỗi: Ngày nhận phòng (%s) không thể sau ngày trả phòng (%s). Vui lòng hỏi lại khách hàng.".formatted(request.checkIn(), request.checkOut()));
        }
        if (startDate.isEqual(endDate)) {
            return new RoomCheckResponse(false, false, 0,
                    "Lỗi: Ngày nhận phòng và trả phòng không thể trùng nhau. Khách hàng cần ở tối thiểu 1 đêm.");
        }

        // ===== LOGIC NGHIỆP VỤ: Tra cứu phòng trống (giả lập) =====
        boolean isAvailable = "Deluxe".equalsIgnoreCase(request.roomType())
                || "Suite".equalsIgnoreCase(request.roomType());
        double pricePerNight = switch (request.roomType().toLowerCase()) {
            case "deluxe" -> 2500000;
            case "suite" -> 5000000;
            case "standard" -> 1200000;
            default -> 0;
        };

        if (!isAvailable) {
            return new RoomCheckResponse(true, false, 0,
                    "Phòng %s đã hết trong khoảng %s đến %s.".formatted(request.roomType(), request.checkIn(), request.checkOut()));
        }

        return new RoomCheckResponse(true, true, pricePerNight,
                "Phòng %s CÒN TRỐNG từ %s đến %s. Giá: %.0f VND/đêm.".formatted(
                        request.roomType(), request.checkIn(), request.checkOut(), pricePerNight));
    }
}
