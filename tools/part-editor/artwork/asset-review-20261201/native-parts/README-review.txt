BẢN TÁCH PART THEO SOURCE — CHƯA ÁP DỤNG RUNTIME

11 bộ, mỗi bộ 3/17/14 slot đầu/thân/chân, ảnh mảnh và DATA riêng.
2 frame đầu + 16 thân + 13 chân mới; ba slot cuối giữ đúng frame chuyển động của nguồn.
Tham chiếu tư thế và thứ tự từ part 0/57/58, CharInfo. Không dùng lại bản dồn người vào thân.

Xem review-costumes.png để thấy các dáng ghép; data-part-costumes.json chứa 33 record part đầy đủ. part-rig-ID.json ghi ảnh, kích thước và dx/dy của từng frame để đối chiếu.
Ảnh được tạo bằng công cụ image_gen; toàn bộ prompt và atlas tham chiếu nằm cùng thư mục.

Kiểm tra bản mới: 1.568 hash tài nguyên, 726 dáng ghép hai hướng không cắt khung, 72 lượt equip BE không lỗi/không ghi DB; hai lần chạy SQL bằng bảng tạm. Chưa chạy client thật với các cải trang mới.

Chưa đưa các mẫu mới lên server vì người dùng yêu cầu xem/duyệt hình trước. Giữ nguyên Nro Not Buff #1273 và Cải trang Test #1849.
