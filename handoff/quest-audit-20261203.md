# Rà soát bot nhiệm vụ — 03/12/2026

## Rà soát toàn bộ nhiệm vụ

Đã chạy 33 nhiệm vụ chính, 137 bước × 3 hệ = **411 lượt kiểm tra độc lập**. Trước sửa: 177 lượt có tiến độ, 234 bị kẹt. Sau sửa: **207 có tiến độ, 204 bị kẹt**; không có lượt đã tiến được trước đó bị lùi thành kẹt. Đây là 69/137 bước trên mỗi hệ, không phải chứng nhận bot đã tự hoàn thành toàn bộ game.

Ba lượt chạy liên tục qua nhiệm vụ 0–11 và dừng đúng tại **12.0: cần được mời vào bang hội**. Không gửi lệnh bỏ qua 126. Các bước phía sau được khởi tạo thành kiểm tra độc lập với điều kiện tiền nhiệm được ghi rõ.

### Cách mô phỏng

- Chạy `BotRunner._tick()`, giữ nguyên `_quest`, di chuyển, chọn skill, chọn quái, nhặt đồ và `_packet`; chỉ thay kết nối `_send` bằng hàng đợi lệnh của thế giới mô phỏng.
- Java chạy `TaskService`, clone task từ seed, biến đổi map/NPC theo hệ, kiểm tra `Npc.canOpenNpc`, đếm kill, điều kiện bang hội, tiêu thụ đồ báo cáo và phát gói 40/41/43 thật. Luật rơi đồ và vật thể lạ dùng `MobService.dropItemTask` và `Zone.getItemMapsForPlayer`, không lấy mục tiêu từ bot để tự cho qua.
- Karin/Tàu dùng callback nhận thưởng/đụng độ của boss Java. Sát thương, hồi sinh quái, menu tàu/Karin và thao tác cây/rương là mô hình thế giới; chưa chạy toàn bộ Controller, socket hay máy chủ thật.
- Nhân vật được cấp sẵn 2 tỷ sức mạnh, 2 triệu sức đánh phía bot, 10.000 HP/KI, 100.000 tiềm năng, skill cơ bản, thể lực đầy. Không mô phỏng thời gian luyện sức mạnh, sát thương nhận vào, độ trễ hay chi phí kỹ năng. Vì vậy chưa thể kết luận tài khoản mới sẽ sống sót/đủ tài nguyên trên server thật.
- Kiểm tra độc lập sau nhiệm vụ 12 có bang hội để không gán lỗi thiếu điều kiện tiền nhiệm thành lỗi đánh quái. Lượt liên tục không tự tạo bang hoặc tự thắng PvP.
- `progressed` chỉ ghi khi trạng thái nhiệm vụ Java thực sự đổi. `blocked` là không có tiến độ trong giới hạn mô phỏng hoặc còn thiếu luật/thế giới/điều kiện. Nhiệm vụ 32 là bước placeholder cuối seed, không được coi là lỗi có thể tự hoàn thành.

### Lỗi đã sửa

1. Bước NPC của nhiệm vụ 9/10 và báo cáo 18/19 còn map 0 trong seed. Bot đi sai map; nếu sửa riêng bot, server vẫn từ chối báo cáo do kiểm tra map. TaskService hiện chuẩn hóa các giá trị legacy này trên bản sao nhiệm vụ, giữ nguyên template chung và vẫn kiểm tra vị trí.
2. Bot không có lối xuống Thần Điện/Tháp Karin 45→46→47. Lối này nằm trong `Zone.changeMapWaypoint`, không xuất hiện trong waypoint gửi cho client. Planner nay biết vùng x=35..685, y=550..560 và gửi lệnh đi xuống khi đến đúng vùng.
3. Gom các bước gặp/báo cáo NPC về `_quest_talk_to`, gồm báo cáo ở nhà, sư phụ, Bò Mộng và Bunma tương lai. Map/NPC được chọn trước khi xử lý các map placeholder cũ. Ca Lích được tìm vòng qua 27/28/29 vì NPC này di chuyển.
4. Chuẩn hóa `Tamborine`/`Tambourine` và khoảng trắng lặp trong tên Xên để tìm đúng quái.
5. Chuẩn hóa mọi bước của nhiệm vụ 7 ngay khi nhận gói 40, kể cả khi server chỉ gửi 41 cho bước kế tiếp; đặt lại count khi chuyển bước.
6. Bước chưa có luật rõ không còn âm thầm rơi xuống vòng farm quái không liên quan. Các bước cần tăng sức mạnh/tiềm năng vẫn đi qua farm.

### Các chỗ còn chặn việc tự đi hết game

- 12.0: bot chờ lời mời bang, chưa tự tạo/tìm/gia nhập bang.
- 16.0: chưa điều khiển thách đấu và thắng PvP.
- 18.1: thiếu luồng đăng ký, lịch thi đấu và thắng vòng đại hội; tìm source không thấy callback tiến độ `TASK_18_1` ngoài kiểm tra menu.
- 19.1: thiếu vào doanh trại và đánh boss Trung Úy Trắng dưới dạng player actor.
- 20.1–20.5: thiếu tuyến NPC đặc biệt để tới khu quái Nappa/Soldier/Appule/Raspberry/Thằn lằn xanh.
- 21–23, 25–30: nhiều mục tiêu là boss/player actor, còn bot đang tìm chúng trong catalog quái thường. Thiếu săn boss, nhận diện pha, điều kiện/vận chuyển vào khu tương ứng.
- 24.3 trở đi: chưa có tuyến NPC đi tương lai; biết tọa độ đích không đủ để đi vào map 102/93/97/100/103.
- 29.0/29.1: thiếu luồng cộng sức đánh gốc và gặp Karin, thu Capsule; 30.7 thiếu luật báo cáo Ôsin.
- 31: thiếu luật bot cho nhẫn/Black Goku/Bardock/Berry/thức ăn. Ngoài khai báo/ánh xạ trong TaskService, tìm toàn bộ source không thấy callback `TASK_31_*` hoàn thành những mục tiêu này; cần bổ sung phía server và bot.
- 32: nội dung seed là nhiệm vụ đặc biệt placeholder.

### Ma trận đủ 33 nhiệm vụ

Các hệ có cùng kết quả đạt/kẹt. Cột tiến được là số bước riêng lẻ trong mô hình; không chứng minh đi liên tục qua các bước kẹt.

| ID | Nhiệm vụ | Bước tiến được / tổng | Bước kẹt |
|---|---|---:|---|
| 0 | Nhiệm vụ đầu tiên | 6/6 | — |
| 1 | Nhiệm vụ tập luyện | 2/2 | — |
| 2 | Nhiệm vụ tìm thức ăn | 2/2 | — |
| 3 | Nhiệm vụ sao băng | 3/3 | — |
| 4 | Nhiệm vụ thử thách | 4/4 | — |
| 5 | Nhiệm vụ Mộc Nhân lần 1 | 1/1 | — |
| 6 | Nhiệm vụ Mộc Nhân lần 2 | 1/1 | — |
| 7 | Nhiệm vụ giải cứu | 4/4 | — |
| 8 | Nhiệm vụ tìm ngọc | 4/4 | — |
| 9 | Nhiệm vụ Thần Mèo (bỏ qua ở nhà) | 4/4 | — |
| 10 | Nhiệm vụ Thần Mèo | 4/4 | — |
| 11 | Nhiệm vụ bái sư | 2/2 | — |
| 12 | Nhiệm vụ gia nhập bang hội | 1/2 | 0 |
| 13 | Nhiệm vụ bang hội đầu tiên | 4/4 | — |
| 14 | Nhiệm vụ bái sư | 3/3 | — |
| 15 | Nhiệm vụ bang hội thứ 2 | 5/5 | — |
| 16 | Nhiệm vụ thách đấu | 1/2 | 0 |
| 17 | Nhiệm vụ tiêu diệt Boss Trùm | 5/5 | — |
| 18 | Nhiệm vụ thử thách (bỏ qua ở nhà) | 2/3 | 1 |
| 19 | Nhiệm vụ cam go (Bỏ qua ở nhà) | 2/3 | 1 |
| 20 | Nhiệm vụ bất khả thi | 2/7 | 1, 2, 3, 4, 5 |
| 21 | Nhiệm vụ tìm diệt đệ tử | 1/4 | 0, 1, 2 |
| 22 | Tiểu đội sát thủ | 1/5 | 0, 1, 2, 3 |
| 23 | Fide đại ca | 1/4 | 0, 1, 2 |
| 24 | Chú bé đến từ tương lai | 3/6 | 3, 4, 5 |
| 25 | Chạm trán Rôbốt Sát Thủ lần 1 | 0/5 | 0, 1, 2, 3, 4 |
| 26 | Chạm trán Rôbốt Sát Thủ lần 2 | 1/5 | 1, 2, 3, 4 |
| 27 | Chạm trán Rôbốt Sát Thủ lần 3 | 0/6 | 0, 1, 2, 3, 4, 5 |
| 28 | Chạm trán Xên bọ hung | 0/6 | 0, 1, 2, 3, 4, 5 |
| 29 | Cuộc dạo chơi của Xên | 0/6 | 0, 1, 2, 3, 4, 5 |
| 30 | Cuộc đối đầu không cân sức | 0/8 | 0, 1, 2, 3, 4, 5, 6, 7 |
| 31 | Chạm trán người ngoài hành tinh | 0/10 | 0, 1, 2, 3, 4, 5, 6, 7, 8, 9 |
| 32 | -----Nhiệm vụ đặc biệt----- | 0/1 | 0 |

### Chi tiết mọi bước còn kẹt

Vị trí dưới đây là cuối lượt kiểm tra độc lập của hệ Trái Đất; file JSON ghi riêng cả ba hệ và 25 lệnh gần nhất.

| Bước | Mục tiêu | Trạng thái cuối |
|---|---|---|
| 12.0 | Vào 1 bang hội | Chờ được mời vào bang hội để tiếp tục nhiệm vụ |
| 16.0 | Thách đấu thắng 10 người | Nhiệm vụ cần thắng thách đấu PvP với người chơi khác |
| 18.1 | Thắng vòng 2 đại hội võ thuật | Chưa có luật tự động cho bước nhiệm vụ: Thắng vòng 2 đại hội võ thuật |
| 19.1 | Diệt Trung Úy Trắng  | Chưa nhận diện được loại quái trong nhiệm vụ: diệt trung úy trắng  |
| 20.1 | Tiêu diệt Nappa | Chưa tìm được tuyến tới map có quái nhiệm vụ: tiêu diệt nappa |
| 20.2 | Tiêu diệt Soldier | Chưa tìm được tuyến tới map có quái nhiệm vụ: tiêu diệt soldier |
| 20.3 | Tiêu diệt Appule | Chưa tìm được tuyến tới map có quái nhiệm vụ: tiêu diệt appule |
| 20.4 | Tiêu diệt Raspberry | Chưa tìm được tuyến tới map có quái nhiệm vụ: tiêu diệt raspberry |
| 20.5 | Tiêu diệt Thằn lằn xanh | Chưa tìm được tuyến tới map có quái nhiệm vụ: tiêu diệt thằn lằn xanh |
| 21.0 | Tiêu diệt Kuku | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt kuku |
| 21.1 | Tiêu diệt Mập Đầu Đinh | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt mập đầu đinh |
| 21.2 | Tiêu diệt Rambo | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt rambo |
| 22.0 | Tiêu diệt Số 4 | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt số 4 |
| 22.1 | Tiêu diệt Số 3 | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt số 3 |
| 22.2 | Tiêu diệt Số 1 | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt số 1 |
| 22.3 | Tiêu diệt Tiểu Đội Trưởng | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt tiểu đội trưởng |
| 23.0 | Tiêu diệt Fide cấp 1 | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt fide cấp 1 |
| 23.1 | Tiêu diệt Fide cấp 2 | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt fide cấp 2 |
| 23.2 | Tiêu diệt Fide cấp 3 | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt fide cấp 3 |
| 24.3 | Đến tương lai gặp Bunma | Chưa có tuyến hợp lệ từ Nhà Gôhan (ID: 21) tới Nhà Bunma (ID: 102); đang chờ thử lại |
| 24.4 | Diệt Xên con cấp 1 | Chưa tìm được tuyến tới map có quái nhiệm vụ: diệt xên con cấp 1 |
| 24.5 | Báo với Bunma tương lai | Chưa có tuyến hợp lệ từ Nhà Gôhan (ID: 21) tới Nhà Bunma (ID: 102); đang chờ thử lại |
| 25.0 | Đến điểm hẹn tìm Rôbốt Sát Thủ | Chưa có tuyến hợp lệ từ Nhà Gôhan (ID: 21) tới Thành phố phía nam (ID: 93); đang chờ thử lại |
| 25.1 | Tiêu diệt số 2 (Android 19) | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt số 2 (android 19) |
| 25.2 | Tiêu diệt số 1 (Android 20) | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt số 1 (android 20) |
| 25.3 | Diệt Xên con cấp 3 | Chưa tìm được tuyến tới map có quái nhiệm vụ: diệt xên con cấp 3 |
| 25.4 | Báo với Bunma tương lai | Chưa có tuyến hợp lệ từ Nhà Gôhan (ID: 21) tới Nhà Bunma (ID: 102); đang chờ thử lại |
| 26.1 | Tiêu diệt Android 15 | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt android 15 |
| 26.2 | Tiêu diệt Android 14 | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt android 14 |
| 26.3 | Tiêu diệt Android 13 | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt android 13 |
| 26.4 | Báo với Bunma tương lai | Chưa có tuyến hợp lệ từ Nhà Gôhan (ID: 21) tới Nhà Bunma (ID: 102); đang chờ thử lại |
| 27.0 | Đi tìm Píc Póc | Chưa có tuyến hợp lệ từ Nhà Gôhan (ID: 21) tới Thành phố phía bắc (ID: 97); đang chờ thử lại |
| 27.1 | Tiêu diệt Píc | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt píc |
| 27.2 | Tiêu diệt Póc | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt póc |
| 27.3 | Tiêu diệt King Kong | Chưa tìm được tuyến tới map có quái nhiệm vụ: tiêu diệt king kong |
| 27.4 | Diệt Xên con cấp 5 | Chưa tìm được tuyến tới map có quái nhiệm vụ: diệt xên con cấp 5 |
| 27.5 | Báo với Bunma tương lai | Chưa có tuyến hợp lệ từ Nhà Gôhan (ID: 21) tới Nhà Bunma (ID: 102); đang chờ thử lại |
| 28.0 | Đến thị trấn Ginder | Chưa có tuyến hợp lệ từ Nhà Gôhan (ID: 21) tới Thị trấn Ginder (ID: 100); đang chờ thử lại |
| 28.1 | Tiêu diệt Xên Bọ Hung cấp 1 | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt xên bọ hung cấp 1 |
| 28.2 | Tiêu diệt Xên Bọ Hung cấp 2 | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt xên bọ hung cấp 2 |
| 28.3 | Tiêu diệt Xên Bọ Hung hoàn thiện | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt xên bọ hung hoàn thiện |
| 28.4 | Diệt Xên con cấp 8 | Chưa tìm được tuyến tới map có quái nhiệm vụ: diệt xên con cấp 8 |
| 28.5 | Báo với Bunma tương lai | Chưa có tuyến hợp lệ từ Nhà Gôhan (ID: 21) tới Nhà Bunma (ID: 102); đang chờ thử lại |
| 29.0 | Nâng sức đánh gốc lên 10K | Chưa có luật tự động cho bước nhiệm vụ: Nâng sức đánh gốc lên 10K |
| 29.1 | Thu thập Capsule kì bí | Nhiệm vụ tìm kiếm chưa có luật tự động: thu thập capsule kì bí |
| 29.2 | Đến võ đài Xên Bọ Hung | Chưa có tuyến hợp lệ từ Nhà Gôhan (ID: 21) tới Võ đài Xên bọ hung (ID: 103); đang chờ thử lại |
| 29.3 | Tiêu diệt 7 đứa con của Xên | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt 7 đứa con của xên |
| 29.4 | Tiêu diệt Siêu Bọ Hung | Chưa nhận diện được loại quái trong nhiệm vụ: tiêu diệt siêu bọ hung |
| 29.5 | Báo với Bunma tương lai | Chưa có tuyến hợp lệ từ Nhà Gôhan (ID: 21) tới Nhà Bunma (ID: 102); đang chờ thử lại |
| 30.0 | Đi theo Ôsin | Chưa có tuyến hợp lệ từ Nhà Gôhan (ID: 21) tới Cổng phi thuyền (ID: 114); đang chờ thử lại |
| 30.1 | Hạ vua địa ngục Drabura | Chưa nhận diện được loại quái trong nhiệm vụ: hạ vua địa ngục drabura |
| 30.2 | Hạ Pui Pui | Chưa nhận diện được loại quái trong nhiệm vụ: hạ pui pui |
| 30.3 | Hạ Pui Pui lần 2 | Chưa nhận diện được loại quái trong nhiệm vụ: hạ pui pui lần 2 |
| 30.4 | Hạ Yacôn | Chưa nhận diện được loại quái trong nhiệm vụ: hạ yacôn |
| 30.5 | Hạ Drabura lần 2 | Chưa nhận diện được loại quái trong nhiệm vụ: hạ drabura lần 2 |
| 30.6 | Hạ Mabư | Chưa nhận diện được loại quái trong nhiệm vụ: hạ mabư |
| 30.7 | Báo cáo với Ôsin | Chưa có luật tự động cho bước nhiệm vụ: Báo cáo với Ôsin |
| 31.0 | Tìm nhẫn thời không từ Black Goku | Nhiệm vụ tìm kiếm chưa có luật tự động: tìm nhẫn thời không từ black goku |
| 31.1 | Sử dụng nhẫn thời không | Chưa có luật tự động cho bước nhiệm vụ: Sử dụng nhẫn thời không |
| 31.2 | Tìm người xayda đang bị thương | Nhiệm vụ tìm kiếm chưa có luật tự động: tìm người xayda đang bị thương |
| 31.3 | Hạ 5.000 Tobi và Cabira | Chưa tìm được tuyến tới map có quái nhiệm vụ: hạ 5.000 tobi và cabira |
| 31.4 | Nói chuyện với Bardock | Chưa có luật tự động cho bước nhiệm vụ: Nói chuyện với Bardock |
| 31.5 | Tìm kiếm Berry đi lạc | Nhiệm vụ tìm kiếm chưa có luật tự động: tìm kiếm berry đi lạc |
| 31.6 | Mang Berry về hang cho Bardock | Chưa có luật tự động cho bước nhiệm vụ: Mang Berry về hang cho Bardock |
| 31.7 | Tìm 99 thức ăn cho Bardock tại bìa rừng | Nhiệm vụ tìm kiếm chưa có luật tự động: tìm 99 thức ăn cho bardock tại bìa rừng |
| 31.8 | Hạ 10.000 Tobi và Cabira | Chưa tìm được tuyến tới map có quái nhiệm vụ: hạ 10.000 tobi và cabira |
| 31.9 | Nói chuyện với Bardock | Chưa có luật tự động cho bước nhiệm vụ: Nói chuyện với Bardock |
| 32.0 | -----Nhiệm vụ đặc biệt----- | Chưa có luật tự động cho bước nhiệm vụ: -----Nhiệm vụ đặc biệt----- |

## Kiểm tra khoảng cách NPC

`Npc.canOpenNpc` của server yêu cầu khoảng cách Euclid ≤60. Luồng shop trước đây chỉ kiểm tra trục X; luồng Nho xanh dùng hình vuông ±55, có thể cách chéo gần 78 pixel rồi vẫn mở NPC và chờ. Nay các luồng NPC dùng chung bán kính 55 để có biên an toàn.

Đã chạy các test qua vòng tick cho 5 bước NPC × 3 hệ với độ lệch dọc 180 pixel; shop và Nho xanh ở vị trí lệch dọc/lệch chéo; và gói 46 sửa vị trí trong thời gian chờ trả lời. Bot phải gửi lệnh di chuyển tới trong bán kính server trước khi mở NPC. Khoảng cách được kiểm tra trước cooldown trả lời, nên vị trí bị sửa sẽ được tiếp tục áp sát.

## Kiểm chứng và chạy lại

- Python: 145 test, 144 đạt, 1 bỏ qua do khác nền tảng Windows/Linux.
- Java TaskRegressionTest: 49 test đạt, gồm map legacy cho 3 hệ và báo cáo Bò Mộng→về nhà bằng TaskService thật.
- Toàn bộ bộ test Java server: 696 test, không lỗi/thất bại, 4 bỏ qua.
- Báo cáo raw tại `D:/Code/game nro/.codex-backups/quest-audit/verified.json`; baseline tại cùng thư mục `baseline.json`. Logs fixture chỉ nằm trong thư mục audit, không phải dữ liệu nhân vật thật.

Từ thư mục repo, sau khi có Maven trong PATH:

```powershell
Push-Location Server
mvn -q -DskipTests test-compile dependency:build-classpath "-Dmdep.outputFile=target/quest-simulation-classpath.txt"
$taskClasspath = "$((Get-Location).Path)/target/test-classes;$((Get-Location).Path)/target/classes;" + (Get-Content target/quest-simulation-classpath.txt -Raw).Trim()
Pop-Location
python -X utf8 bot-manager/tests/quest_simulation.py --classpath $taskClasspath --output ../.codex-backups/quest-audit/replay.json
```

Tùy chọn `--tasks 9,10` giới hạn phần kiểm tra độc lập; lượt liên tục từ nhiệm vụ 0 vẫn chạy. Script trả exit code lỗi nếu bridge/driver hỏng; kết quả bị kẹt là dữ liệu audit được ghi rõ, không tự biến thành test xanh.
