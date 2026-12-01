ĐÃ ÁP DỤNG V58 VÀ KIỂM TRA CLIENT — 01/12/2026

28 món còn lại đã triển khai lên 103.116.52.124:14445: 11 cải trang, 11 linh thú, Hồn Ma Fide #1258, bốn icon và danh hiệu #1308. Nông dân chăm chỉ #1298 đã sửa ở V57.
Giữ ID/tên/chỉ số của vật phẩm. Hai món #1273 Nro Not Buff và #1849 Cải trang Test giữ nguyên theo yêu cầu.

11 cải trang dùng 33 part riêng. Mỗi bộ có 3/17/14 slot đầu/thân/chân, 31 mảnh ảnh mới và ba frame chuyển động dùng từ nguồn. Tổng 341 mảnh mới; DATA [Image ID, dx, dy] theo part 0/57/58 và CharInfo. Bản thử dồn cả người vào thân bị loại, chưa từng cài runtime.

V58 cài 1.560 file tài nguyên, 388 Image ID riêng. Xuất thử gồm thêm tám file danh hiệu #1298 đã áp dụng ở V57, nên manifest chuẩn bị có 1.568 file.

Kiểm tra sau triển khai:
- BE: 1.043 trường hợp / 3.129 lượt trang bị trên ba chủng tộc, không lỗi; không ghi trang bị thử vào DB.
- Client thật: 26 ngoại hình (24 món V58 cùng #1298/#2054), mỗi món đủ 33 tư thế ở cả hai hướng, không lỗi; trang bị thật của tài khoản test giữ nguyên.
- 421 PNG đối chiếu hash, 1.738 template inventory; toàn bộ 2.733 part client nhận khớp SQL.
- 24 ảnh chụp client ở hai trang, gồm đứng/chạy/đánh và hai hướng. Đã xem trực quan tư thế đứng và đánh.
- Catalog inventory không còn thiếu PNG; 28 món ngoài hai ngoại lệ đã áp dụng hết.

Nguồn gốc ảnh: sáu pet #2055/#2056/#2057/#2058/#2060/#2097 dùng bộ nguồn khớp chủ đề, chưa chứng minh là ảnh gốc đi kèm các ID hiện tại. Tổng 24 mẫu mới tự tạo đã được dùng (gồm hai icon nấu ăn V56). Đây là ảnh thay thế được duyệt; không khẳng định mọi hình là bản gốc 100%.

Bằng chứng: Server/target/asset-review-20261201/native-v58-verified, native-part-v58.json, be-equip-v58.json, full-plan-v58.json, catalog-after.json.
Migration chuẩn: db/migrations/V58__apply_reviewed_modular_visuals.sql. Không chạy lại SQL nháp.
