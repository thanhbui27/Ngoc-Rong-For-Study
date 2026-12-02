# Sao pha lê và Ngọc Rồng: luật của server

Cập nhật ngày 02/12/2026. Chủ server yêu cầu triển khai toàn bộ và chốt ô 9
cùng luật ô 8; ô 8–10 đều nhận tất cả các loại viên bên dưới. Những thông số
chưa được nguồn xác nhận dưới đây là luật riêng của fork, không khẳng định
trùng Teamobi.

## Đục, cường hóa và khảm

| Ô | Đục mỗi lần | Tỷ lệ đục | Cường hóa mỗi lần | Tỷ lệ cường hóa | Viên khảm | Phí khảm |
| --- | --- | --- | --- | --- | --- | --- |
| 1–7 | Giữ công thức cũ | Giữ tỷ lệ cũ | Không cần | — | SPL thường, đen/trắng cũ, Ngọc Rồng thường | Giữ phí cũ |
| 8 | 200 triệu vàng + 80 ngọc xanh | 0,125% | 1 Hematite + 1 Dùi đục + 50 ngọc | 50% | SPL thường/cấp 2/lấp lánh (kể cả đen/trắng), Ngọc Rồng thường/Xanh, SPL Ánh Kim | 200 ngọc xanh |
| 9 | Như ô 8 | Như ô 8 | Như ô 8 | Như ô 8 | Như ô 8 | Như ô 8 |
| 10 | 500 triệu vàng + 50 ngọc bất kỳ | 0,125% | 1 Hematite + 1 Dùi đục + 100 ngọc | 50% | Như ô 8 | 200 ngọc xanh |

Đục tối đa 10 ô, có x1/x10/x100, dừng ngay khi thành công và chỉ trừ các lượt
đã dùng. Cần đủ tiền cho số lượt tối đa đã chọn trước khi bắt đầu. Cường hóa
lần lượt 8 → 9 → 10, trang bị phải có ô tương ứng, không cần khảm đủ các ô
trước để cường hóa. Khảm theo thứ tự, phải khảm đủ các ô trước.

**Luật server:** phí/tỷ lệ ô 8 giữ nguyên bản fork; ô 9 do chủ server chốt giống
ô 8; tỷ lệ ô 10 chọn bằng ô 8; tỷ lệ cường hóa ô 10 chọn 50%; phí khảm ô 10
chọn bằng ô 8. Phí đục ô 1–9 và phí khảm dùng ngọc xanh theo luồng cũ. Đục ô 10, phí chế tạo,
cường hóa và gỡ dùng ngọc hồng trước, thiếu mới dùng ngọc xanh.

## Chế tạo

| Chức năng | Nguyên liệu mỗi lượt | Phí | Thành công |
| --- | --- | --- | --- |
| Nâng cấp | 1 SPL thường thuộc 7 màu + 1 Hematite | 100 triệu vàng + 50 ngọc | 30%; thêm 1 Đá bảo vệ thành 50% |
| Đánh bóng | 2 SPL cấp 2 cùng màu và cùng option/chỉ số + 1 Đá mài | 100 triệu vàng | 30% |
| Tạo Hematite | 5 SPL cấp 2, được chọn nhiều stack và khác màu | 1 triệu vàng | 100% |

Đánh bóng nhận 1 SPL lấp lánh: phản sát thương tăng 3 điểm phần trăm, các chỉ số
khác tăng 1 điểm phần trăm. Có thể dùng 2 viên từ 2 ô túi; các option phải giống
nhau. Viên có hạn dùng phải cùng thời điểm tạo. Nâng cấp giữ chỉ số gốc.

Mỗi lần thất bại mất đủ nguyên liệu và phí. Cường hóa thất bại giữ nguyên đồ.
Đá bảo vệ chỉ tăng tỷ lệ, không giữ nguyên liệu. SPL chế tạo và Hematite chế tạo
khóa giao dịch, giữ hạn dùng của phôi. SPL cấp 2 và lấp lánh khảm ô 8–10;
SPL đen/trắng cũ vẫn dùng cả ô 1–7 để tương thích. Đồ cũ giữ nguyên các
chỉ số đã khảm, không sửa hàng loạt dữ liệu người chơi.

## SPL đen/trắng và Ngọc Rồng thường

Dùng lại legacy 964/965, sửa tên/icon catalog, không thêm bản sao:

- Đen: chí mạng +2%, option 14.
- Trắng: né chí mạng +2%, option 272 mới, tách khỏi né đòn option 108.
- Đen/trắng lấp lánh: +3% chỉ số tương ứng, ID 3112/3113.

Nguồn: [GH NRO, 05/05/2022](https://www.youtube.com/watch?v=CAMAX0MVau8).
Ở 6:15 thấy viên trắng né chí mạng +2%; ở 1:38 thấy đồ có chí mạng +2% và né
chí mạng +2%. Mức đen +2% được chốt theo video (chưa thấy tooltip viên đen riêng).

**Luật server:** né chí mạng bốc tỷ lệ độc lập, tối đa 100%, bỏ phần thưởng chí
mạng nhưng giữ đòn thường; áp dụng cả đòn đảm bảo chí mạng và chiêu diện rộng.
Không trừ trực tiếp tỷ lệ chí mạng của người đánh. Xuyên giáp 98/99 giảm phần
giáp bị trừ theo chưởng/cận chiến, tối đa 100%, không giảm giáp xuống âm.

| Ngọc Rồng thường | Chỉ số khảm (giữ nguyên) |
| --- | --- |
| 1 sao, legacy 14 | Né đòn +2% |
| 2 sao, legacy 15 | Giảm sát thương +2% (tooltip Giáp +2%) |
| 3 sao, legacy 16 | Sức đánh +3% |
| 4 sao, legacy 17 | Hồi 5% KI/30 giây |
| 5 sao, legacy 18 | Hồi 5% HP/30 giây |
| 6 sao, legacy 19 | KI +5% |
| 7 sao, legacy 20 | HP +5% |

## Ngọc Rồng Xanh và SPL Ánh Kim

| ID trong fork | Viên | Chỉ số khi tạo |
| --- | --- | --- |
| 3120 | Xanh 1 | Sát thương cuối 1–3% |
| 3121 | Xanh 2 | Sức đánh 3–10% |
| 3122 | Xanh 3 | HP 5–20% |
| 3123 | Xanh 4 | KI 5–20% |
| 3124 | Xanh 5 | Chí mạng 1–5% |
| 3125 | Xanh 6 | Giảm sát thương 3–10% |
| 3126 | Xanh 7 | Hút HP và KI cùng giá trị 5–10% |
| 3127 | SPL Ánh Kim | Vàng rơi 10–25% |

Chọn số nguyên ngẫu nhiên đều trong khoảng (luật server). Ngọc Rồng Xanh và
SPL Ánh Kim được tạo khóa giao dịch, không có hạn dùng; khảm giữ nguyên chỉ số
đã bốc. Sát thương cuối cộng
sau giảm giáp/giảm sát thương, có chặn tràn số, giữ giới hạn đòn của quái/boss
và khiên. Fu/Broly khởi nguyên nhận sát thương cuối trước khi chặn ở mức
200.000/20.000.000 sát thương. Giảm sát thương dùng cơ chế/cap 60% sẵn có.

Gỡ tại Bà Hạt Mít: chọn 1 trang bị đã khảm đủ 10 viên. **Luật server:** phí
100 ngọc, thành công 100%. Trả lại đúng loại viên và chỉ số, khóa giao dịch;
chỉ trừ phần chỉ số của viên thứ 10, giữ 9 viên trước, số lỗ và cường hóa.
Ô 10 nhận toàn bộ 40 loại viên vĩnh viễn, chỉ số chuẩn, để lưu và trả nguyên
loại/chỉ số; không nhận viên có hạn dùng hoặc option ngoài định nghĩa. Ô 8–9
vẫn nhận SPL có hạn dùng như trước. Xanh 7 cộng cả hút HP và KI ở cả ba ô.
Metadata riêng theo dõi phần ô 10 và chí mạng khảm, không hiển thị trên tooltip,
được lưu như option thông thường nên không cần thay schema đồ người chơi.
Chuyển hóa trang bị giữ metadata và chí mạng khảm, kể cả rada có chí mạng gốc.

Nguồn: [Cập nhật SPL 10](https://forum.ngocrongonline.com/post/cap-nhat-chuc-nang-sao-pha-le-10-19526591)
và [cập nhật tháng 8](https://forum.ngocrongonline.com/post/thong-bao-cap-nhat-thang-8-19526603).
Tên/icon lấy từ catalog server 14 đã lưu local: official 2064–2070, 2074;
dùng PNG sẵn có ở cả 4 mức zoom, không thay ID đang có trong fork.

## Nguồn nhận và kiểm soát tài nguyên

- Điều ước Ngọc Rồng thường bộ 1 sao: 1 viên đen hoặc trắng (50/50) + 1 SPL
  thường bảy màu ngẫu nhiên. Số lượng theo kết quả video; xác suất là luật server.
- Rồng Siêu Cấp có hai điều ước mới: Rương Sao pha lê, hoặc 1 viên ngẫu nhiên
  thuộc 7 Ngọc Rồng Xanh/SPL Ánh Kim. Các điều ước cũ được giữ.
- Rương SPL (3128): chọn đều một trong 5 nhóm: Hematite, Dùi đục, Đá mài,
  SPL cấp 2, SPL lấp lánh. Trong nhóm SPL chọn đều 9 màu. Đây là tỷ lệ server.
- Cumber: 20% rơi Dùi đục. Super Cumber: 10% rơi 1 viên ô 10, 20% rơi Rương
  SPL, hai lần bốc độc lập. Đây là tỷ lệ server, giữ nguyên các drop cũ.
- Santa: Hematite 100 triệu vàng; Dùi đục và Đá mài 50 triệu vàng/món, giữ giá cũ.

Mọi công thức xác nhận một lần, tính lại phí, kiểm tra vật phẩm còn thuộc túi,
chống xác nhận đồng thời/lặp và kiểm tra đủ chỗ trước khi trừ tiền. Điều ước và
mở rương trao toàn bộ phần thưởng theo một giao dịch túi; đầy túi không mất
rương hoặc kết thúc điều ước. Chỉ chủ gọi rồng được chọn/xác nhận điều ước,
menu phải khớp loại rồng; kiểm tra lại đủ bộ kể cả viên mở menu. Không cho
các loại rồng gọi chồng nhau và ghi đè chủ sở hữu. Gỡ đầy túi không mất phí
hay chỉ số.

V45 đã thêm nguyên liệu/SPL cấp 2/lấp lánh. V63 thêm 9 template, option 272–276,
sửa tên/icon hai SPL cũ và tăng phiên bản catalog. V64 cập nhật mô tả ô 8–10
cho toàn bộ loại viên liên quan và tăng phiên bản để client nhận mô tả mới.
Collision ID làm migration thất bại, không ghi đè. Migration chạy qua pipeline hiện có, không sửa DB live
trong lần kiểm thử local.

## Phạm vi kiểm tra ngày 02/12/2026

Đã rà luồng tạo/nhận/rơi, chế tạo, đục/cường hóa/khảm/gỡ, xác nhận NPC,
lưu option/chuyển hóa đồ và tác dụng chiến đấu. Kiểm thử 40 loại viên ở cả
ba ô 8–10, gỡ đúng loại/chỉ số và giữ phần có trước; tương thích metadata ô 10
đã lưu. Kiểm tra gọi rồng thiếu viên, gọi đồng thời, người khác xác nhận,
menu sai loại rồng, nhận thưởng đầy túi và xác nhận lặp.

Bộ kiểm thử local: 677 ca, 673 đạt, 4 bỏ qua theo cấu hình; không lỗi.
Kiểm thử deploy script: 14 ca đạt. Migration chạy trên H2 tạm trong bộ test;
chưa kiểm thử thao tác trực tiếp bằng client hoặc đọc DB live.
