# Sửa và mô phỏng lại bot nhiệm vụ — 03/12/2026

## Rà soát toàn bộ nhiệm vụ

Lượt kiểm tra độc lập đủ **137 bước × 3 hệ = 411 lượt**: **408 tiến được, 3 dừng ở nhiệm vụ 32.0**. Seed của 32 chỉ có dòng “Nhiệm vụ đặc biệt”, không có mục tiêu để thực hiện. So với lần trước (207/411), thêm 201 lượt có tiến độ. Không gửi lệnh bỏ qua nhiệm vụ 126.

Lượt liên tục với nhân vật chưa có bang đi từ 0 qua hết 18 và dừng ở 19.1: bang mới chưa đủ 5 thành viên, tuổi thành viên 2 ngày và 2 đồng đội gần cổng. Điều kiện thật được giữ nguyên. Kịch bản có bang lâu năm/đồng đội được chạy riêng để kiểm tra chuỗi sau cổng.

## Mô phỏng liên tục theo luồng bot

Cả ba hệ đã chạy liên tục từ nhiệm vụ **0 đến hết 31.9**, dừng tại placeholder 32.0. Không khởi tạo lại tiến độ giữa các bước. Lượt này dùng actor header `-1` đúng server, PK/cờ và `SkillService.canAttackPlayer` thật; bao gồm rời doanh trại, rời siêu thị, đi tương lai, mười lượt hạ Mabư, thoát sự kiện và chuỗi hành tinh thực vật.

Kết quả: `D:/Code/game nro/.codex-backups/quest-audit/continued-cooperative-final2.json`. Log lượt cuối không có exception/error. Đây là kịch bản có điều kiện bang/sự kiện/tài nguyên như mô tả bên dưới, không phải chạy trên tài khoản thật.

## Những lỗi đã sửa

- Bot tạo bang bằng cờ mua vàng, hiểu giá ngọc `-1`, chờ xác nhận và nhận lời mời khi đang làm 12.0. Server ghi tiến độ sau khi tạo bang lưu thành công.
- Thách đấu đi qua mời, chọn mức cược thấp nhất, đối thủ đồng ý và PK bắt đầu; chỉ sau đó mới đánh. Đại hội đăng ký qua menu và server ghi nhiệm vụ khi thắng vòng đấu thứ hai, không tính lượt được miễn đấu.
- Sửa đọc gói hồi sinh: HP/KI của người khác không được ghi đè lên bot. Sửa byte `-1` trong actor header: đây không phải dấu hiệu pet. Đọc PK/cờ đúng giao thức để chọn đối thủ.
- Nhận diện boss/player actor theo ID và tên, tìm map/khu, áp sát và dùng cooldown skill hiện có. Server ghi tiến độ độc lập với nhánh rơi đồ, theo loại pha boss và chỉ một lần mỗi lượt hạ.
- Thêm đường Nappa, Ca Lích/tương lai và gói xác nhận kết thúc chuyến đi; không dùng các tuyến chưa mở ở nhiệm vụ đầu.
- Doanh trại: menu vào lại hoạt động; bot dọn quái bảo vệ, đánh các boss chặn đường rồi Trung Úy Trắng. Dùng lệnh về nhà hợp lệ khi rời phó bản để đi báo cáo/chặng kế.
- Mabư: lấy năng lượng, không xuống tầng trước khi xong mục tiêu tầng hiện tại, dùng chung kiểm tra xuống tầng cho menu NPC và menu tự động. Drabula tầng 5 rút lui dưới 50% cũng được tính hạ một lần. Bot tránh đồng minh ở tầng 5, chờ giải thôi miên, rời khu kết thúc và đi lại khi chưa đủ số Mabư.
- Bổ sung sức đánh gốc/Karin, Capsule nhiệm vụ 29 và chuỗi 31: nhẫn thời không, đi hành tinh thực vật, Tobi/Cabira, Bardock/Berry, rơi/nhặt thức ăn và nộp đúng 99 phần qua các stack.

## Kiểm tra khoảng cách NPC

Giữ sửa trước đó: mọi luồng NPC dùng bán kính tròn 55 pixel, nằm trong giới hạn Euclid 60 của server. Bot tiếp tục áp sát nếu vị trí bị server sửa, kể cả lúc đang chờ trả lời. Các kiểm thử lệch dọc/lệch chéo, shop và Nho xanh vẫn được chạy trong bộ test đầy đủ.

## Phạm vi mô phỏng

- Chạy `BotRunner._tick`, `_quest`, di chuyển, chọn skill và `_packet` thật; thay đường mạng bằng hàng đợi giao thức tới Java bridge.
- Quest template, map, NPC và mob lấy từ seed. Java chạy TaskService, rơi đồ nhiệm vụ, nhận nhiệm vụ, tiêu hao vật phẩm, ClanService, PvP và lịch/ghép cặp/giải quyết vòng đại hội thật.
- Java dùng H2 trong RAM, một session loopback và các đối thủ giả lập đồng ý thách đấu; không có tài khoản/game data thật. Đối thủ đại hội dùng đồng hồ ảo. Không truy cập VPS.
- Thế giới có nhân vật giàu tài nguyên, trang bị/skill cơ bản, không chết, không lag; sát thương và HP boss được mô hình hóa. Mob ngoài doanh trại hồi ngay, boss thông thường hồi nhanh. Boss sẵn có theo kịch bản; giờ sự kiện được đặt đang mở. Việc kích hoạt trứng Mabư theo thời gian thực có các test Java riêng, không được coi là bằng chứng đã chờ đúng giờ ngoài game.
- Lượt độc lập cấp điều kiện tiền nhiệm; doanh trại cấp bang 5 người đã gia nhập lâu và đồng đội. `--cooperative` cấp các điều kiện bang ngay từ đầu cho lượt liên tục. Các điều kiện này không được gỡ trong code sản phẩm.
- Bridge kiểm tra khoảng cách trước khi nhận đòn và các lượt nghiêm ngặt dùng `SkillService.canAttackPlayer` thật. Hình học/di chuyển và độ khó chiến đấu vẫn là mô hình; kết quả không phải xác nhận đã tự chơi toàn bộ trên server thật.

## Ma trận kiểm tra độc lập

Mỗi hệ có cùng kết quả dưới đây.

| Nhiệm vụ | Bước tiến được/tổng | Bước dừng |
|---|---:|---|
| 0 | 6/6 | — |
| 1 | 2/2 | — |
| 2 | 2/2 | — |
| 3 | 3/3 | — |
| 4 | 4/4 | — |
| 5 | 1/1 | — |
| 6 | 1/1 | — |
| 7 | 4/4 | — |
| 8 | 4/4 | — |
| 9 | 4/4 | — |
| 10 | 4/4 | — |
| 11 | 2/2 | — |
| 12 | 2/2 | — |
| 13 | 4/4 | — |
| 14 | 3/3 | — |
| 15 | 5/5 | — |
| 16 | 2/2 | — |
| 17 | 5/5 | — |
| 18 | 3/3 | — |
| 19 | 3/3 | — |
| 20 | 7/7 | — |
| 21 | 4/4 | — |
| 22 | 5/5 | — |
| 23 | 4/4 | — |
| 24 | 6/6 | — |
| 25 | 5/5 | — |
| 26 | 5/5 | — |
| 27 | 6/6 | — |
| 28 | 6/6 | — |
| 29 | 6/6 | — |
| 30 | 8/8 | — |
| 31 | 10/10 | — |
| 32 | 0/1 | 0 |

## Kiểm chứng và chạy lại

- Python: 158 ca, 0 lỗi, 1 bỏ qua theo nền tảng.
- Java: 705 ca, 0 lỗi/thất bại, 4 bỏ qua; gồm tiến độ boss không nhân đôi, Drabula rút lui, vào lại doanh trại, vòng đấu thứ hai, điểm xuống tầng và chuỗi nhiệm vụ 31.
- JSON kiểm tra độc lập: `D:/Code/game nro/.codex-backups/quest-audit/continued-all-final.json`.
- JSON/log nằm ngoài Maven output để không mất khi `mvn clean`.

Từ repo, sau khi có Maven trong PATH:

```powershell
Push-Location Server
mvn -q -DskipTests test-compile dependency:build-classpath "-Dmdep.outputFile=target/quest-simulation-classpath.txt"
$taskClasspath = "$((Get-Location).Path)/target/test-classes;$((Get-Location).Path)/target/classes;" + (Get-Content target/quest-simulation-classpath.txt -Raw).Trim()
Pop-Location
python -X utf8 bot-manager/tests/quest_simulation.py --classpath $taskClasspath --output ../.codex-backups/quest-audit/replay.json
python -X utf8 bot-manager/tests/quest_simulation.py --classpath $taskClasspath --cooperative --continuous-only --output ../.codex-backups/quest-audit/cooperative.json
```

`--tasks 19,30` giới hạn kiểm tra độc lập. Lượt liên tục vẫn chạy từ nhiệm vụ 0; `--continuous-only` bỏ phần độc lập. Bridge/driver lỗi trả exit code lỗi; bước không tiến được vẫn ghi `blocked`, không tự coi là thành công.
