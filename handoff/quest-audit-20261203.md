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

## Bot tự hợp tác

Bot Manager có bộ điều phối chung cho các bot đang chạy trên cùng host/cổng.
Bot mới và bot cũ tự mời vào bang, tập hợp đánh quái cùng bang, thay phiên thắng
thách đấu, đăng ký đại hội và hỗ trợ doanh trại. Bot chế độ chỉ đánh quái cũng
có thể hỗ trợ rồi quay về map/chế độ cũ. Bot dừng không tự chạy; bang đã có được
giữ nguyên, không tự rời hoặc gộp bang. Cặp thách đấu đang trả tiền không bị đổi
khi có bot mới vào. Khi đại hội chưa mở, đồng đội được trả về công việc khác.

Server bổ sung ghi nhận Trung Úy Trắng cho đồng đội còn sống cùng bang/cùng khu,
qua callback hạ boss hiện có và chỉ một lần mỗi lượt hạ. Những nhiệm vụ boss khác
giữ quy tắc hiện tại.

Lượt `--team` chạy **13/13 kịch bản thành công** qua nhiều `BotRunner` độc lập:

| Kịch bản | Kết quả |
|---|---|
| Bot mới + bot cũ, thêm bot mới vào sau | Cùng bang, cả hai bot mới qua 12.0 |
| Bang 13.0, 13.1, 13.2, 15.1, 15.2, 15.3, 24.4 | Cùng map/khu, tiến độ qua từng bước |
| Hai bot cùng cần bang 13.0 | Cả hai qua bước nhờ đánh cùng nhau |
| Hai bot cùng cần thách đấu | Mỗi bot thắng đủ 10 trận rồi qua 16.0 |
| Đại hội bốn bot | Tự đăng ký, bot chính thắng hai vòng có đối thủ và qua 18.1 |
| Doanh trại năm bot | Tự lập bang; chặn khi tuổi chưa đủ; qua 19.1 sau khi cấp điều kiện tuổi trong fixture |
| Hai bot cùng cần Trung Úy Trắng | Cả hai qua 19.1 trong cùng lượt doanh trại |

Kết quả: `D:/Code/game nro/.codex-backups/quest-audit/team-final.json`.
Log `.server.log` tương ứng không có exception/error. Lượt này dùng ClanService,
PvP, ghép cặp/vòng đại hội và điều kiện vào doanh trại thật trong Java; lời mời,
đăng ký, di chuyển và tấn công đến từ chính các bot, không được đối thủ fixture
tự nhận hộ. H2 chạy trong RAM; thế giới/sát thương/hồi quái và đồng hồ vẫn được
mô phỏng. Có mô hình chết/hồi sinh trong thách đấu; tài nguyên vẫn được cấp rộng.
Tuổi bang được cấp riêng sau khi kiểm tra chặn cửa. Không dùng tài khoản thật và
không truy cập VPS. Đây là kiểm chứng luồng phối hợp, chưa phải chạy ngoài game.

Kiểm thử cuối bản phối hợp: **Python 176 ca, 0 lỗi, 1 bỏ qua**;
**Java 708 ca, 0 lỗi/thất bại, 4 bỏ qua**. Con số phía trên ghi nhận lượt sửa
nhiệm vụ trước đó. Chạy lại sau bước build/classpath ở trên:

```powershell
python -X utf8 bot-manager/tests/quest_simulation.py --classpath $taskClasspath --team --output ../.codex-backups/quest-audit/team-replay.json
```

## Thách đấu với bot hỗ trợ chưa tới nhiệm vụ 10

Sau phản ánh `superkame` ở nhiệm vụ thắng thách đấu 10 người, phát hiện bộ chọn
đồng đội đang dùng chung điều kiện nhiệm vụ >= 10 cho cả thách đấu. Điều này loại
những bot chỉ up nhưng vẫn còn ở nhiệm vụ đầu, dù server cho phép chúng đấu.
Bỏ giới hạn tiến độ riêng ở nhánh thách đấu; các điều kiện vàng/online/server và
quy tắc chọn đồng đội của nhiệm vụ khác giữ nguyên. Chưa có log live để xác nhận
đây là nguyên nhân duy nhất của tài khoản được báo.

Thêm hai kiểm thử chọn/nhận đấu và kiếm tiền cược với bot farm ở nhiệm vụ 0.
Python **178 ca, 0 lỗi, 1 bỏ qua**. Chạy lại toàn bộ mô phỏng đội **14/14 ca qua**,
gồm ca mới `pvp_early_quest_helper`: bot chính từ 16.0 qua 16.1 sau 10 trận thắng,
bot hỗ trợ vẫn ở 0.0, tự nhận 10 lời mời và hồi sinh giữa các trận. Đây là luồng
bot/gói tin và PvP/TaskService Java thật trong thế giới mô phỏng đã mô tả phía trên.
Kết quả: `D:/Code/game nro/.codex-backups/quest-audit/team-early-helper.json`;
log tương ứng không có exception/error. Không thay code Java trong lượt sửa này.

## Đối chiếu superkame qua API dashboard

API chỉ đọc lúc 13:55 ngày 03/12 xác nhận `superkame` vẫn 16.0, count 0, ghép với
`bot108`/`ngoc967`; hai bot map 7/khu 0, đủ vàng, nhưng dừng ở mời thách đấu. Sửa
lọc nhiệm vụ trước đó chưa giải quyết ca live này. Bằng chứng local:
`D:/Code/game nro/.codex-backups/quest-audit/superkame-live-api-20261203.json`.

Bot bổ sung log các bước yêu cầu menu/chọn cược/nhận lời mời, đọc cả thông báo
quản trị -70 (server dùng cho lỗi yêu cầu kích hoạt tài khoản). Fixture thách đấu
đi qua `MenuController.doSelectMenu` và NPC Con Mèo thật thay vì gọi tắt hàm gửi
lời mời. Lượt này Python 179 ca, không lỗi, 1 bỏ qua; mô phỏng đội 14/14 qua,
JSON `D:/Code/game nro/.codex-backups/quest-audit/team-pvp-menu-controller.json`.
Những bổ sung này phục vụ tìm chính xác điểm chặn live, chưa xác nhận bot đã đủ
10 trận trên tài khoản thật.

Sau deploy `022b6d936`, API lúc 14:02:48 xác nhận menu cược được nhận và chọn đúng,
nhưng server trả thông báo -70: “VUI LÒNG KÍCH HOẠT TÀI KHOẢN ... ĐỂ MỞ KHÓA
TÍNH NĂNG THÁCH ĐẤU”. `superkame` vẫn 0/10. Đây là nguyên nhân chặn live đã xác
nhận; điều kiện >= 10 của bot hỗ trợ không phải điểm chặn của cặp này (bot108 ở
nhiệm vụ 15). Bằng chứng các lần đọc API:
`D:/Code/game nro/.codex-backups/quest-audit/superkame-pvp-watch.jsonl`.

Khi nhận lỗi kích hoạt trong lời mời/nhận đấu, bot hiển thị rõ tài khoản chưa
kích hoạt, trả bot hỗ trợ về làm việc và chờ 60 giây trước khi thử lại. Dùng lại
cơ chế nhường đồng đội lúc đại hội chưa mở; chưa thay đổi luật kích hoạt server.
