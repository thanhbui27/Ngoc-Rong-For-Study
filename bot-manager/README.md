# NRO Bot Manager

Ứng dụng Python riêng để tạo và quan sát bot kiểm thử game server. Giao diện chỉ chạy trên `127.0.0.1`; mỗi bot kết nối với server bằng giao thức socket của client, không cần mở Unity hay Docker. Mã nằm trong `Folder Server` để đưa lên Git cùng server.

## Chạy

Yêu cầu Python 3.10 trở lên. Khởi động Login và Game server như hướng dẫn ở [`../README.md`](../README.md), rồi chạy:

```powershell
cd 'D:\Code\game nro\Folder Server\bot-manager'
python app.py
```

Trên Windows có thể chạy `bot-run.cmd` thay cho lệnh Python. Trình duyệt sẽ mở `http://127.0.0.1:8765/`. Có thể dùng `python app.py --port 8766 --no-browser` nếu muốn chọn cổng hoặc không tự mở trình duyệt. Dừng bằng `Ctrl+C` trong cửa sổ CMD để đóng tất cả socket bot.

### Chạy trên Linux/VPS

Kéo toàn bộ repo để có cả tài nguyên map, sprite và bảng động tác, rồi chạy bằng Python 3.10 trở lên:

```bash
cd /opt/apps/Ngoc-Rong-For-Study
git pull --ff-only
cd bot-manager
python3 app.py --no-browser
```

Dashboard vẫn chỉ nghe ở `127.0.0.1:8765`. Từ máy cá nhân, mở SSH tunnel ở một terminal khác rồi truy cập `http://127.0.0.1:8765/` trên trình duyệt:

```bash
ssh -N -L 8765:127.0.0.1:8765 deploy@103.116.52.124
```

Nếu Bot Manager trên máy cá nhân đang dùng cổng 8765, đổi đầu cổng tunnel thành `8766:127.0.0.1:8765` và mở `http://127.0.0.1:8766/`. Dùng tùy chọn SSH/key đã thiết lập cho VPS của bạn. Cấu hình tài khoản bot và log không nằm trong Git; file `bots.dat` mã hóa trên Windows không đọc trực tiếp được trên Linux. Tạo cấu hình bot trên VPS qua dashboard; dừng các bot cùng tài khoản ở máy cũ trước khi chạy chúng trên VPS.

Service mẫu [`../ops/nro-bot-manager.service`](../ops/nro-bot-manager.service) chạy bằng user `deploy`, tự khởi động lại khi lỗi, giới hạn RAM mềm 128 MB/cứng 256 MB và CPU 20% của một lõi. Cờ `--start-all` bật chạy bot đã lưu khi service khởi động; chạy thủ công không có cờ này vẫn giữ các bot ở trạng thái dừng. `SIGTERM` đóng socket bot trước khi thoát.

Sau khi deploy và kiểm tra Login/Game server thành công, `deploy.sh` tự restart `nro-bot-manager` nếu service đang chạy. Service đang tắt hoặc chưa cài sẽ được bỏ qua. Service khởi động lại với `--start-all` để chạy các bot đã lưu. User CI/CD `deploy` cần thêm hai quyền sau trong `/etc/sudoers.d/nro-deploy-checks` (kiểm tra bằng `visudo -c`):

```sudoers
deploy ALL=(root) NOPASSWD: /usr/bin/systemctl is-active --quiet nro-bot-manager, /usr/bin/systemctl restart nro-bot-manager
```

Để truy cập bằng IP công khai, mẫu [`../ops/Caddyfile.bot-manager`](../ops/Caddyfile.bot-manager) dùng Caddy 2.11 trở lên làm HTTPS reverse proxy tới `127.0.0.1:8765`, có đăng nhập Basic Auth. Cấp chứng chỉ IP qua Let's Encrypt profile `shortlived`, tự gia hạn; cổng 80/443 phải truy cập được từ Internet. Khi cài, thay `{$NRO_BOT_PUBLIC_IP}` bằng IP VPS và `{$NRO_BOT_PASSWORD_HASH}` bằng mật khẩu đã băm bằng `caddy hash-password`. Không đưa mật khẩu thật vào Git. Giữ port 8765 ở loopback. Log proxy quay vòng ở 5 MiB với hai bản cũ.

Trong giao diện, nhập tên bot, tài khoản thử nghiệm, mật khẩu, địa chỉ và cổng game server, rồi bấm **Tạo và chạy bot**. Các nút **Chạy tất cả**, **Dừng tất cả** và **Xóa tất cả** nằm trên đầu danh sách. Xóa tất cả cần xác nhận, dừng các bot và xóa cấu hình đã lưu; log cũ được giữ lại. Chọn **Tạo hàng loạt** để nhập tiền tố tên, tiền tố tài khoản, số bắt đầu và số lượng. Ví dụ `bot` + `abc` + số bắt đầu `123`, số lượng `3` tạo `bot 123`/`abc123`, `bot 124`/`abc124`, `bot 125`/`abc125`. Chọn hệ **Ngẫu nhiên cho từng bot** để chia ngẫu nhiên Trái Đất, Namếc và Xayda cho từng tài khoản. Các bot được khởi chạy cách nhau 0,3 giây để giảm tải đăng nhập. Tối đa 50 bot trong ứng dụng.

Bot tự xử lý di chuyển, đánh quái, nhặt đồ và hồi phục. Chế độ nhiệm vụ làm các bước bot hiểu; chế độ chỉ đánh quái và AI có mục tiêu riêng như mô tả bên dưới. Mỗi bot hiển thị hành động hiện tại, HP/KI, map, số quái chết quan sát được, số vật phẩm nhặt, số lần gửi lệnh mua và log. Có thể bật lại, dừng hoặc xóa từng bot ở cùng trang. Nút **Tự cuộn** áp dụng cho log; nếu kéo lên xem dòng cũ, vị trí cuộn được giữ khi log mới tới.

**Chế độ bot:** `Làm nhiệm vụ và đánh quái` là mặc định. `Chỉ đánh quái phù hợp sức mạnh` bỏ qua luật nhiệm vụ, chọn bãi quái theo sức mạnh và vẫn nhặt đồ rơi. Khi chọn chế độ này trong form tạo bot (kể cả tạo hàng loạt) hoặc tab **Cấu hình**, mục **Map up** cho phép chọn map có quái theo tên/ID. Mặc định **Tự chọn theo sức mạnh** giữ cách chọn bãi tự động. Nếu chọn map cụ thể, bot dùng tuyến cổng/tàu sẵn có để tới đó, đánh quái phù hợp sức mạnh, nhặt đồ và chờ hồi sinh tại map đã chọn; sau khi hồi phục bot quay lại map này. Bot không tự đổi sang bãi khác khi tăng sức mạnh. Map bị khóa hoặc không có tuyến hợp lệ sẽ được báo trong hành động hiện tại. Lựa chọn map được lưu và chỉ áp dụng trong chế độ **Chỉ đánh quái**. `AI` dùng kết nối ChatGPT trong [`ai/README.md`](ai/README.md) để chọn trang bị, sách kỹ năng, shop và skill. Bot đã biết thách đấu Thần Mèo trên Tháp Karin; ở bước tiêu diệt Tàu Pảy Pảy, bot luyện sức mạnh trước nếu HP hoặc sức đánh còn quá thấp. Trong tab **Nhiệm vụ**, nút **Bỏ qua nhiệm vụ** đưa bot về nhà, yêu cầu server chuyển sang nhiệm vụ chính kế tiếp mà không nhận thưởng nhiệm vụ cũ, rồi tiếp tục tự động. Tính năng bỏ qua cần build và chạy bản server có lệnh 126 mới.

Tùy chọn **Tự tạo tài khoản và nhân vật nếu chưa có** được bật mặc định. Bot gửi lệnh đăng ký `42` trước khi đăng nhập, tránh tính một lần đăng nhập sai cho mỗi tài khoản mới theo giới hạn của server. Nếu tài khoản đã tồn tại, bot đăng nhập bằng mật khẩu đã nhập; nếu mật khẩu sai, bot dừng và báo lỗi. Khi tài khoản chưa có nhân vật, bot tạo nhân vật tên `b` cộng 9 ký tự từ mã băm tài khoản, theo hệ đã chọn: Trái Đất, Namếc hoặc Xayda. Cả lô bot dùng hệ đã chọn trong form; có thể sửa hệ tạo nhân vật của từng bot trong tab **Cấu hình** trước khi tài khoản được tạo nhân vật. Hệ của nhân vật đã tồn tại được đọc từ server và không đổi khi sửa cấu hình. Server yêu cầu tên tài khoản dài 4–18 ký tự và mật khẩu dài 5–18 ký tự để đăng ký.

Server khởi tạo nhân vật mới ở nhiệm vụ chính 0. Bot xử lý các bước mở đầu gồm đi tới mũi tên trong nhà, nói chuyện NPC, mở rương và lấy vật phẩm, thu hoạch đậu rồi báo cáo NPC. Nhân vật đã tồn tại giữ nguyên tiến độ nhiệm vụ đã lưu trong database; thay đổi điểm bắt đầu không tự đặt lại tiến độ cũ.

Khi socket mất kết nối hoặc server tạm ngừng, bot tự kết nối lại sau 2, 4, 8, 16 rồi tối đa 30 giây giữa các lần thử. Dashboard hiển thị **RECONNECTING** và ghi lý do trong log. Bấm **Dừng** sẽ hủy cả thời gian chờ retry. Lỗi xác thực tài khoản/mật khẩu dừng bot để tránh đăng nhập sai lặp lại. Khi mở lại chính ứng dụng Bot Manager, bot đã lưu vẫn ở trạng thái **Đã dừng** và cần bấm **Chạy**.

Bot chọn bãi quái theo sức mạnh, sức đánh và cấp quái, chuyển map khi đã đủ sức đánh quái cao hơn, đánh từng mục tiêu đến khi chết rồi chọn quái khác. Bot đọc gói tin vật phẩm rơi và nhặt vật phẩm thuộc về mình, về làng khi chết và cộng tiềm năng theo lựa chọn cộng chỉ số. Khi HP hoặc KI còn tối đa 20%, bot dừng đánh và ăn đậu thần có sẵn trong túi; nếu hết đậu thì về nhà, kiểm tra cây đậu, thu hoạch khi có hạt rồi ăn đậu. Bot tiếp tục khi chỉ số đang hồi đạt ít nhất 60%. Khi thể lực về 0, bot về làng hành tinh của mình (map 0/7/14), chọn NPC shop theo hệ nhân vật, mua Nho xanh ID 212 bằng vàng rồi dùng đến khi thể lực hồi qua 50%; server chỉ cho ăn Nho xanh khi thể lực không quá 50%, mỗi quả hồi 20%. Bot quay về map làm việc trước đó và hiển thị thể lực trong dashboard. Để thêm Nho xanh vào database đang chạy, chạy [`Server/add-nho-xanh-planet-shops.sql`](../Server/add-nho-xanh-planet-shops.sql) một lần; dump mới đã có sẵn mặt hàng này trong shop của cả ba hành tinh. Trong bước nhiệm vụ yêu cầu sử dụng tiềm năng, bot vẫn cộng một điểm kể cả khi cấu hình cộng chỉ số đang tắt. Hành động hiện tại, sức mạnh và tiềm năng đều hiện trên giao diện và trong log. Nếu map có quái nhưng tất cả đã chết, trạng thái ghi rõ đang đứng yên chờ hồi sinh. Bot đọc bước nhiệm vụ từ server, đi tới map được chỉ định bằng `MovementUtility`, đánh quái ở bước chiến đấu và nói chuyện với NPC khi cần báo cáo. Planner kết hợp waypoint với trạm tàu giữa ba hành tinh; nếu một cổng không phản hồi hoặc không có trên map trực tiếp, bot tạm tránh cạnh đó và tìm tuyến khác. Map instance, map sự kiện hoặc lối bị khóa cần điều kiện riêng; bot sẽ báo khi không có tuyến công khai hợp lệ thay vì giả định có thể đi xuyên tới đó. Các nhiệm vụ có thao tác đặc biệt hoặc menu khác cần được bổ sung luật riêng. Bot chỉ mua item thường khác bằng vàng khi cấu hình map/NPC/menu/item và số lượng; việc mua chỉ thực hiện khi shop trả về đúng item. Giao dịch mặc định là giao dịch trống với player ID đã cấu hình.

Luồng đánh quái mô phỏng **Tự động luyện tập** trong client: giữ mục tiêu còn sống, chọn quái phù hợp gần nhất, gửi tọa độ áp sát rồi đánh ngay trong cùng lượt xử lý. Bot kiểm tra chiến đấu/di chuyển mỗi 120 ms, chỉ gửi đòn khi skill đã hồi chiêu và đủ KI; ưu tiên Liên hoàn khi đã học, dùng đòn cơ bản khi cần. Đồ thường ở xa chờ đánh xong, đồ nhiệm vụ vẫn được ưu tiên. Lệnh nhặt đang chờ server không chặn bot tiếp tục đánh; nếu quái không mất HP sau 2 giây, bot áp sát lại và thử đòn cơ bản.

Bot đã tạo được lưu trong `state/bots.dat`; khi mở lại ứng dụng, bot trở về trạng thái **Đã dừng** và có thể bấm **Chạy** mà không nhập lại. Trên Windows, file lưu được mã hóa bằng DPAPI gắn với tài khoản Windows hiện tại nên không giải mã được dưới tài khoản Windows khác. Trên Linux/macOS, file lưu ở dạng JSON với quyền `0600`; cần bảo vệ tài khoản hệ điều hành và thư mục này. `state/` được bỏ qua bởi Git. Mật khẩu không xuất hiện trong API trả về hoặc file log.

Túi, rương và trang bị hiển thị riêng từng ô, kể cả nhiều món cùng ID nhưng khác set hoặc chỉ số. Nút Mặc/Dùng/Bỏ chọn đúng ô và kiểm tra chỉ số của món đó; danh sách cũ có ô đã đổi sẽ yêu cầu tải lại. Bot tạm chờ khi thao tác vật phẩm cần phản hồi từ server; khi chuyển từ rương, thao tác tiếp theo chỉ áp dụng lên món vừa nhận. Log thao tác ghi tên, ID, ô và thông tin set/chỉ số để đối chiếu.

Bot tự lọc trang bị vừa nhặt (áo, quần, găng, giày, rada): giữ món có set kích hoạt **hoặc** có sao pha lê lớn hơn 0; bỏ món không có cả hai. Bot chờ cả túi cập nhật và xác nhận nhặt rồi mới xét đúng ô mới nhận, không quét đồ cũ. Chỉ số chưa nhận diện hoặc ô chưa xác định chắc chắn được giữ lại. Đồ đang mặc, rương, đậu, sách, nguyên liệu và vật phẩm nhiệm vụ không nằm trong bộ lọc tự động.

Trong tab **Nhân vật**, nút **Lọc đồ** cho phép áp dụng cùng quy tắc lên trang bị đang có trong túi sau khi xác nhận. Bot bỏ từng món, chờ server cập nhật túi rồi tìm lại ô tiếp theo để xử lý đúng cả khi server sắp xếp túi. Nếu hết thời gian phản hồi, lượt lọc dừng. Bot cần đứng ngoài nhà (map 21/22/23) vì server không cho vứt đồ trong nhà.

Khi hành trang đầy, bot tự lọc đồ thường trước. Nếu túi vẫn đầy và còn trang bị cần giữ (set kích hoạt, có sao hoặc chỉ số chưa nhận diện), bot về nhà, đến rương và cất lần lượt các trang bị này. Bot chờ cả túi và rương được server cập nhật trước khi cất món tiếp theo, rồi quay lại map đang làm. Đậu, sách, nguyên liệu, vật phẩm nhiệm vụ và đồ đang mặc được giữ nguyên. Nếu cả túi lẫn rương đều đầy, bot chờ ở nhà và kiểm tra lại rương mỗi 30 giây; nếu đã giải phóng được ô túi thì quay lại hoạt động.

Log của từng bot được lưu trong `logs/bot-<id>.log`, quay vòng ở mức 2 MB với hai bản cũ. Khi mở lại ứng dụng, tối đa 400 dòng gần nhất của file log hiện trong giao diện. Thư mục `logs/` không được đưa lên Git.

`MovementUtility` dùng waypoint trong `ngocrong-clean.sql` và các lựa chọn tàu từ NPC Dr. Brief, Cargo, Cui. Nếu thêm map hoặc đổi đường cổng trên server, cần cập nhật dữ liệu seed; tuyến tới khu riêng tư vẫn phụ thuộc điều kiện vào map của server. Hiện ứng dụng dùng định dạng gói của server trong repo này. Nếu thay giao thức hoặc dữ liệu map trên server, cần cập nhật bộ giải mã và dữ liệu đường đi. Giới hạn 50 bot mỗi ứng dụng để tránh chiếm tài nguyên máy chủ kiểm thử.

## Cộng chỉ số tự động

Bot cộng chỉ số theo lô tối đa **1.000 điểm mỗi 3 giây**, tự tính chi phí tăng dần theo chỉ số gốc và lượng tiềm năng hiện có. Chế độ cân bằng luân phiên HP/KI/sức đánh/giáp và dành tiềm năng cho các chỉ số còn lại. Nếu lô vượt giới hạn server, bot giảm dần số điểm; khi server xác nhận ngay cả 1 điểm cũng vượt mức tối đa, bot ngưng cộng chỉ số đó. Khi mở giới hạn sức mạnh, kết nối lại hoặc chạy lại bot, bot sẽ kiểm tra giới hạn lại.

## Bot tự hợp tác làm nhiệm vụ

Các bot **đang chạy trong cùng Bot Manager, cùng host/cổng game server** tự hỗ trợ
nhau khi có nhiệm vụ cần người. Bot ở chế độ nhiệm vụ hoặc AI làm nhiệm vụ yêu cầu
đồng đội; bot cũ đã qua nhiệm vụ, kể cả bot đang chỉ đánh quái, có thể tạm đi hỗ trợ.
Bot đang dừng không bị tự bật. Không cần thiết lập cặp bot bằng tay.

- **Bang hội:** ưu tiên mời bot chưa có bang vào bang do bot cùng quản lý làm bang
  chủ/phó; nếu chưa có thì chọn một bot đủ điều kiện tạo bang. Bot mới vào sau cũng
  được mời. Các bước đánh quái cùng bang tự tập hợp đúng map/khu và cùng đánh.
  Bot giữ các bang đã có, không tự rời bang hoặc gộp những bang khác nhau.
- **Thách đấu:** tự chọn đồng đội, tới cùng map/khu, mời và nhận đấu với mức cược
  thấp nhất. Bot hỗ trợ nhường thắng; khi bot kia xong thì đổi vai nếu còn bot cần
  nhiệm vụ. Bot đang up vẫn hỗ trợ được kể cả chưa tới nhiệm vụ 10; tiến độ nhiệm
  vụ của bot hỗ trợ không phải điều kiện thách đấu. Nếu chưa đủ vàng thì luyện
  kiếm vàng trước; trận đang diễn ra giữ nguyên
  cặp dù có bot mới xuất hiện.
- **Đại hội:** tập hợp bốn bot và đăng ký qua NPC, ưu tiên cùng hạng sức mạnh. Các
  bot phối hợp vòng đấu để bot cần nhiệm vụ thắng hai vòng có đối thủ. Khi chưa mở
  đăng ký, bot hỗ trợ được trả về làm việc khác và thử lại sau.
- **Doanh trại:** mời đủ người vào bang, chờ điều kiện thành viên và tập hợp ít nhất
  ba bot hợp lệ trước cổng. Đồng đội hỗ trợ dọn quái/boss chặn đường; các bot cùng
  cần Trung Úy Trắng tập hợp trước khi hạ boss. Server ghi nhận cho đồng đội còn
  sống, cùng bang và cùng khu khi boss bị hạ, mỗi lượt hạ chỉ một lần.

Bot hỗ trợ giữ cấu hình/chế độ ban đầu và quay về map cũ khi hết việc. Hành động
hiện tại hiển thị đang hỗ trợ, tập hợp hay chờ điều kiện. Điều kiện server về
vàng, sức mạnh, giờ đại hội, bang tối thiểu 5 thành viên và tuổi thành viên doanh
trại 2 ngày vẫn áp dụng; bang vừa tạo không thể vào doanh trại ngay.

## Lọc set kích hoạt mạnh nhất

Chọn bot → **Nhân vật** → **Auto item** → **Lọc set kích hoạt**. Danh sách gom
từng set theo hành tinh và chọn tối đa 5 món tốt nhất từ đồ đang mặc, hành trang
cùng dữ liệu rương đã tải. Chọn một bộ trong **Bộ kích hoạt** để xem riêng; mỗi món có tên,
chỉ số chính và vị trí ô, món còn thiếu hiện **Chưa có**. Ví dụ hai găng Songoku
có sức đánh 8 và 100 thì danh sách chọn găng 100.

So sánh áo theo giáp, quần theo HP, găng theo sức đánh, giày theo KI, rada theo
chí mạng. HP/KI dạng nghìn được quy đổi trước khi so; không cộng chỉ số phụ hoặc
phần trăm tăng thêm. Khi bằng nhau, ưu tiên đồ đang mặc, hành trang, rồi rương
và ô nhỏ hơn. Rada dùng chung được xét cho các bộ cùng set; đồ khác hành tinh
được tách bộ. Món tốt nhất đang mặc hiện vị trí **Đang mặc** trong danh sách.
Xem danh sách không thay đổi vật phẩm.

Nút **Bỏ N món kích hoạt yếu hơn** liệt kê các món sẽ bỏ và cần xác nhận. Nếu
đang xem riêng một bộ thì chỉ chọn đồ yếu của bộ đó; **Tất cả set** xét tất cả
các bộ. Chỉ số phải thấp hơn hẳn món tốt nhất, không bỏ đồ bằng chỉ số hay món
được giữ cho bộ khác. Đồ có sao vẫn được xét theo chỉ số chính. Đồ trong túi/rương
yếu hơn món đang mặc cũng được xét bỏ; đồ đang mặc không bao giờ được chọn bỏ.

Bot tải lại rương trước khi xử lý, bỏ đồ yếu trong túi trước, rồi lần lượt về nhà
lấy đồ yếu từ rương, ra làng bỏ và quay lại map ban đầu. Cần ít nhất một ô túi
trống để lấy đồ từ rương. Khi bot đang chờ vì rương đầy, nút bỏ đồ yếu vẫn chạy
và ưu tiên bỏ đồ yếu đã chọn trong túi để giải phóng ô; nếu đang chờ xác nhận
chuyển đồ vào rương thì cần chờ xong trước. Nếu server tự mặc món vừa lấy vào ô trống, bot tháo
đúng món đó ra túi trước; trang bị đã mặc từ trước được giữ nguyên. Mỗi thao tác
chờ server cập nhật và kiểm tra lại món tốt hơn; nếu đồ đổi, nhân vật chết, mất
kết nối hoặc hết thời gian phản hồi thì dừng lượt bỏ đồ.

Nếu chưa có dữ liệu rương, danh sách báo rõ mới xét đồ đang mặc và hành trang. Cho bot đứng gần
rương trong nhà rồi bấm **Tải lại rương** để lấy dữ liệu bằng chức năng có sẵn.

## Kiểm tra

```powershell
python -m unittest discover -s tests -v
```

Bộ kiểm tra giả lập server để xác nhận bắt tay phiên, đăng nhập, đăng ký tài khoản, tạo nhân vật, tải map và gửi lệnh đánh quái. Không cần chạy database hay game server thật để chạy kiểm tra này.

Mô phỏng toàn chuỗi nhiệm vụ dùng vòng tick/gói tin bot và `TaskService` Java thật:
xem [báo cáo 03/12/2026 và cách chạy lại](../handoff/quest-audit-20261203.md).
Đã rà đủ 137 bước cho 3 hệ. Bot xử lý tạo/nhận lời mời bang, thách đấu có xác nhận,
đăng ký đại hội, doanh trại, săn boss, tàu Nappa/tương lai, năng lượng và các tầng
Mabư, nhẫn thời không và nhiệm vụ hành tinh thực vật. Luồng NPC dùng khoảng cách
tròn như server và tiếp tục áp sát khi vị trí bị sửa. Bot về nhà sau phó bản để
đi tiếp chặng sau. Bang/đồng đội, tuổi thành viên, giờ sự kiện, đối thủ và boss
vẫn phải đủ điều kiện của server. Mô phỏng có thế giới/chiến đấu được dựng riêng;
kết quả không đồng nghĩa đã xác nhận bot tự chơi hết game trên server đang chạy.

## Giao diện NRO

Tab **Preview** hiển thị vị trí bot, địa hình map, quái và thanh HP, mục tiêu có vòng vàng, NPC và đồ rơi. Mặc định camera theo bot; bỏ chọn **Theo bot** để xem toàn map. **Tạm dừng hình** chỉ dừng preview, bot vẫn hoạt động. Dữ liệu cập nhật khoảng 3 lần/giây khi mở tab; chuyển tab hoặc ẩn cửa sổ sẽ ngừng lấy dữ liệu preview. Hình nhân vật, quái và tile dùng tài nguyên sẵn có của server trong repo; map thiếu địa hình dùng sơ đồ tọa độ. HP lấy từ gói server; vệt đánh biểu diễn lệnh đánh bot gửi, số sát thương nổi là chênh lệch HP quan sát giữa hai lần cập nhật. Preview dùng bảng 33 tư thế và hiệu ứng skill của client cho đứng, chạy, bay và ra đòn, làm mượt di chuyển/camera giữa các gói cập nhật. Hiển thị NPC, người chơi/boss dạng nhân vật, đệ tử và mini pet từ các gói xuất hiện/di chuyển/rời map; pet bay đọc gói 31, đồ sau lưng đọc -64/-63, áo quần/cải trang lấy part hiện tại. Thú cưỡi hiện khi bay ngoài động tác đánh; số frame của thú cưỡi và hiệu ứng lấy từ server bằng gói 66. Thanh HP/KI nằm trên cảnh; có nút toàn màn hình và tùy chọn bật tên tất cả quái. Hình vẽ khoảng 25 FPS, dữ liệu socket vẫn là nguồn trạng thái; đây là preview quan sát, không có điều khiển nhân vật.

Giao diện dùng nền kem và khung nâu theo game. Trong tab **Nhân vật**, trang bị bao quanh hình nhân vật ở bên trái; **Hành trang / Rương đồ / Auto item** ở bên phải. Túi và rương hiển thị lưới 5 cột, giữ đúng vị trí và tổng số ô server gửi, kể cả ô trống. Bấm một món để mở popup ngay cạnh ô, xem mô tả, chỉ số và thao tác Mặc/Dùng/Bỏ hoặc chuyển rương; ô được chọn có nền vàng. Popup tự đổi phía để vừa màn hình, đóng khi bấm ra ngoài, nhấn Escape hoặc bấm nút ×. Tab **Auto item** chứa nút Lọc đồ hiện có. Hình nhân vật ghép từ sprite có sẵn, dùng cùng tư thế đứng với Part Studio. Dữ liệu part và ngoại hình được tải từ server, seed chỉ là nguồn dự phòng trước khi tải xong.

Tên, icon, loại và chỉ số vật phẩm được lấy từ gói cập nhật catalog của game server sau khi vào map; seed SQL chỉ là dữ liệu dự phòng. Các bot cùng host/cổng dùng chung catalog trong bộ nhớ, còn server khác được tách riêng. Phụ kiện, cải trang, thú cưỡi và pet trong túi có nút Mặc nếu thuộc nhóm server cho trang bị; server vẫn kiểm tra điều kiện sử dụng. Nếu chưa có ảnh, ô hiển thị ID vật phẩm thay vì để trống.

Tên vật phẩm nằm dưới icon trong túi, rương và các ô đang mặc. Trang bị có option tên bắt đầu bằng Set được tô nền/viền riêng theo ID set và ghi tên set bên dưới; cùng một set giữ cùng màu ở mọi vị trí. Tên dài rút gọn trong ô; bấm vật phẩm để xem đầy đủ trong popup.

Trong **Nhân vật → Hành trang**, bấm **Chọn nhiều**, đánh dấu các ô rồi bấm **Bỏ đã chọn**. Có nút **Chọn tất cả**, **Bỏ chọn** và **Xong chọn**. Xác nhận liệt kê tên/số lượng; thao tác bỏ toàn bộ stack trong mỗi ô và áp dụng cả đồ có set/sao nếu đã chọn. Bot kiểm tra ô, ID, chỉ số và số lượng trước khi xếp hàng; gửi từng lệnh, chờ xác nhận và cập nhật túi rồi mới xử lý món kế tiếp. Dừng lượt bỏ nếu túi thay đổi không xác định được món, server không phản hồi, nhân vật ở nhà/chết hoặc mất kết nối. Đồ đang mặc và rương không nằm trong lựa chọn này.

Khi tất cả ô hành trang đã có vật phẩm (theo số ô server gửi), bot tự chạy cùng bộ **Lọc đồ**: chỉ bỏ áo/quần/găng/giày/rada thường có số lượng 1, giữ đồ set/sao, chỉ số chưa biết, đồ đang mặc, rương và các vật phẩm khác. Bot chờ thao tác hiện tại xong và chỉ lọc khi còn sống, ngoài nhà và không giao dịch. Túi không có món lọc được sẽ báo trạng thái; cùng nội dung túi không bị quét lặp lại. Sau lỗi chờ phản hồi, bot dừng lượt lọc và không lập tức gửi lại.
