# Sao pha lê: cơ chế của server

Quy tắc chốt ngày 29/11/2026 sau khi chủ server cho phép tự chọn phần chưa xác
minh được. Đây là luật của fork này; không khẳng định mọi thông số trùng bản
Teamobi hiện tại. Giữ giới hạn trang bị 8 ô đang có của source.

| Chức năng | Nguyên liệu mỗi lượt | Phí | Thành công |
| --- | --- | --- | --- |
| Nâng cấp | 1 SPL thường thuộc 7 màu + 1 Hematite | 100 triệu vàng + 50 ngọc | 30%; thêm 1 Đá bảo vệ thành 50% |
| Đánh bóng | 2 SPL cấp 2 cùng một stack + 1 Đá mài | 100 triệu vàng | 30% |
| Cường hóa ô 8 | Trang bị đã đục đủ 8 ô, chưa cường hóa + 1 Hematite + 1 Dùi đục | 50 ngọc | 50% |
| Tạo Hematite | 5 SPL cấp 2, được chọn nhiều stack và khác màu | 1 triệu vàng | 100% |

Mỗi lượt thất bại trừ **đủ số lượng nguyên liệu nêu trên và toàn bộ phí**. Cường
hóa thất bại giữ nguyên trang bị, kể cả cấp nâng cấp, chỉ số, số sao đã khảm và
trạng thái khóa. Đá bảo vệ của công thức nâng SPL tăng xác suất, không giữ lại
nguyên liệu khi thất bại. Số lượng dư trong mỗi stack được giữ lại.

Ngọc hồng được dùng trước, phần thiếu mới dùng ngọc xanh. Phí được tính lại khi
xác nhận; không tin phí/tỷ lệ đã lưu từ màn hình xem trước. Xác nhận có hiệu lực
một lần, nguyên liệu phải còn thuộc túi và không thay đổi. Kiểm tra đủ chỗ cho
kết quả thành công trước khi bốc tỷ lệ hoặc trừ bất kỳ tài nguyên nào.

Nâng cấp giữ chỉ số của SPL thường. Đánh bóng cộng 3 điểm phần trăm cho phản
sát thương (option 97), cộng 1 điểm phần trăm cho chỉ số SPL khác. Các tinh thể
chế tạo mới và Hematite chế tạo đều không giao dịch. Nâng cấp/đánh bóng giữ thời
điểm tạo và các option hạn dùng/khóa của tinh thể gốc. Hai SPL đen/trắng có sẵn
(legacy 964/965) được dùng làm nguyên liệu cấp 2, không thêm bản sao cấp 2 mới.

Ô thứ 8 cần cường hóa trước khi khảm và nhận SPL lấp lánh hoặc Ngọc Rồng. SPL
cấp 2 mới chưa đánh bóng không khảm trực tiếp; SPL lấp lánh dành cho ô thứ 8.
SPL đen/trắng cũ vẫn dùng ở ô 1–7 để tương thích đồ đang có. Phí khảm ô thứ 8
giữ mức 200 ngọc đang có của fork. Đồ cũ đã khảm đủ 8 sao giữ nguyên chỉ số.

## Nguồn và phần tự chọn

- [Thông báo chính thức 14/12/2023](https://forum.ngocrongonline.com/post/bcap-nhat-chuc-nang-moi-sao-pha-le-update-b-19485231): công thức 4 mục, phí nâng SPL và tạo Hematite; cập nhật bỏ yêu cầu màu đen/trắng khi tạo Hematite.
- [Hankin TV, khoảng 14:50](https://www.youtube.com/watch?v=NV3guNkFwa4&t=890s): hộp thoại đánh bóng hiện 30%, 100 triệu vàng, 2 SPL cấp 2 và 1 Đá mài. Video có lượt thành công; không chứng minh được nhánh thất bại.
- [Mabu6sao TV, khoảng 2:08–2:20](https://www.youtube.com/watch?v=OeHPR6pqcOY&t=128s): cường hóa ô 8 hiện 50%, 50 ngọc; một lần thất bại làm Hematite và Dùi đục từ 5 xuống 4, trang bị được giữ lại.
- Catalog client đã quan sát ở server 14 cung cấp tên/icon nguyên liệu và SPL; dùng lại toàn bộ PNG sẵn có ở cả 4 mức zoom.
- **Tự chọn:** tỷ lệ nâng SPL và mức tăng từ Đá bảo vệ; tạo Hematite luôn thành công; tiêu hao khi nâng/đánh bóng thất bại; quy tắc chỉ số và khóa sản phẩm; giá bán nguyên liệu. Chủ server đã cho phép suy ra các phần này.

## Dữ liệu và cách nhận nguyên liệu

Migration V45 thêm 19 template liên tiếp tại ID 3095–3113, không dùng các ID
chính thức đang trùng danh mục của fork. Hematite/Dùi đục/Đá mài lần lượt là
3095/3096/3097. Các ID 3093/3094 của thú cưỡi/đeo lưng cũ không bị thay đổi.

Santa, shop chính: tab **Nguyên liệu Sao pha lê** bán Hematite 100 triệu vàng,
Dùi đục và Đá mài 50 triệu vàng/món. Đây là giá tự chọn để có nguyên liệu khởi
đầu; không thêm boss/drop hoặc cơ sở hạ tầng mới.

Option cường hóa dùng ID **270** vì 228 trong fork đã dùng làm tooltip khác.
V45 tăng phiên bản dữ liệu/item để client tải lại catalog. Migration dừng nếu
ID mới đã bị chiếm, không ghi đè vật phẩm hoặc option hiện hữu. Migration sẽ
được runner hiện có áp dụng khi triển khai; test local không sửa DB đang chạy.
