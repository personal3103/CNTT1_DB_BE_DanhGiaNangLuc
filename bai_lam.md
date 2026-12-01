# Bài làm CinemaBox – Database + Backend

Họ tên: Trần Đức Anh
Mã sinh viên: N24DTCN003
Lớp: CNTT1

## Pha 1 (không dùng AI)

Tự đánh dấu phần đã xong trước mốc 1 (chỉ để GV tham khảo, không thay cho kết quả chấm):

- [x] I1  - [x] I2  - [x] I3  - [x] Endpoint GET /api/rooms/{id}
- [x] F1  - [x] F2  - [x] F3  - [x] API khách hàng (tạo, xem, danh sách, validate, lỗi)

Ghi chú (nếu có):
Đã hoàn thành toàn bộ Phase 1: 3 câu SQL intern, 3 câu SQL fresher, endpoint room, API customer.

## Pha 2 (được dùng AI)

### Cách chống bán vượt số ghế khi nhiều người đặt cùng lúc
Sử dụng pessimistic write lock trên dòng showtime (`ShowtimeRepository.findByIdForUpdate`) trong transaction. Mỗi request phải lấy lock trước khi kiểm tra và trừ ghế, nên các request cùng suất chiếu được tuần tự hoá. Chỉ trừ ghế sau khi thanh toán thành công; nếu thanh toán lỗi, exception làm rollback toàn bộ transaction, ghế giữ nguyên. Đã kiểm chứng bằng test đồng thời 10 luồng trong `BookingApiTest.nhieuLuongCungDat_traVeDungSoGhe`.

### Cách hoàn tác khi thanh toán lỗi
`BookingService.create` là `@Transactional`. Ghế chỉ được trừ và booking chỉ được lưu sau khi `PaymentGateway.charge` thành công. Nếu charge ném `PaymentFailedException`, Spring rollback transaction, không còn booking CONFIRMED và available_seats không đổi. Đã kiểm chứng bằng test `thanhToanBiTuChoi_traVe402VaHoanTac`.

### Test đã viết (tên lớp, tên test, mỗi test kiểm tra điều gì)
Lớp `BookingApiTest`:
- `datVeHopLe_traVe201VaTruGhe`: đặt vé hợp lệ trả 201, tổng tiền đúng, trừ ghế.
- `khachGoldGiam20PhanTram`: khách GOLD được giảm 20%.
- `duLieuSai_traVe400`: quantity ngoài 1-6 và thiếu trường trả 400 VALIDATION_FAILED.
- `khachHoacSuatChieuKhongTonTai_traVe404`: khách/suất chiếu không tồn tại trả 404.
- `khongDuGhe_traVe409`: không đủ ghế trả 409 NOT_ENOUGH_SEATS.
- `thanhToanBiTuChoi_traVe402VaHoanTac`: thanh toán bị từ chối trả 402 và dữ liệu hoàn tác.
- `huyVe_traVeGhe`: huỷ vé CONFIRMED trả ghế và chuyển CANCELLED.
- `nhieuLuongCungDat_traVeDungSoGhe`: 10 luồng cùng đặt, bán đúng số ghế, không vượt.

### Nhật ký dùng AI
| # | hỏi AI điều gì | AI gợi ý gì | giữ / sửa / bỏ, vì sao |
|---|---|---|---|
| 1 | Sinh khung Spring Boot cho room/customer/booking API | Controller-service-repository, DTO, validation | Giữ, vì khớp mẫu movie và yêu cầu đề |
| 2 | Cách tránh bán vượt ghế khi đồng thời | Pessimistic lock hoặc atomic update | Giữ pessimistic lock, vì đơn giản và an toàn; kiểm chứng bằng test đồng thời |
| 3 | Test hoàn tác thanh toán lỗi | MockMvc + kiểm tra available_seats không đổi | Giữ, sửa id showtime theo dữ liệu mẫu |

Không dùng AI trong Phase 1. Phase 2 có dùng AI và đã kiểm chứng bằng `./gradlew test`.