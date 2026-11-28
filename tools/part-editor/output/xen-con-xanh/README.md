# Frame Xên con xanh (PNG x4)

Bộ này ghép từ part xanh 234/235/236 và tọa độ dáng trong `char-info.json`. Ảnh gốc 2407–2437 được giữ nguyên.

| Ảnh xanh | Ảnh đỏ đối chiếu | Dáng |
| --- | ---: | --- |
| `00-dung.png` | 17125 | Đứng, đầu và thân (chân ở ảnh riêng) |
| `01-chan-dung.png` | 17126 | Chân đứng riêng |
| `02-chay.png`–`06-chay.png` | 17127–17131 | Năm dáng chạy |
| `07-nhay.png` | 17132 | Nhảy |
| `08-roi.png` | 17133 | Rơi |
| `09-dau.png` | 17134 | Ảnh đầu/icon |

Để tạo MiniPet theo cấu trúc của bộ đỏ: gán ảnh `00` vào thân frame 01; gán `01` vào chân frame 01; gán `02`–`06` vào chân frame 02–06; gán `07` và `08` vào chân frame 07–08. Chân frame 00 dùng `03-chay.png`, tương ứng ảnh đỏ 17128. Ảnh `09-dau.png` dùng làm icon; đầu MiniPet có thể dùng ảnh trống #2955 giống bộ đỏ.

Chưa cấp Image ID hay ghi SQL vì việc đó cần chọn item MiniPet đích trong Part Studio. Các PNG đầu ra đã có nền trong suốt và kích thước chia hết cho 4.
