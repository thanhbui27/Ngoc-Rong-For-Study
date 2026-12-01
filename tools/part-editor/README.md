# Part Studio cho BE Ngọc Rồng

Trạng thái mới nhất: V58 đã áp dụng và kiểm tra client ngày 01/12/2026. Xem mục cuối và `artwork/asset-review-20261201/native-parts/README-review.txt`; các đoạn V48–V57 là lịch sử.

Các script chuẩn bị catalog Server 14, đồng bộ part/ảnh và báo cáo audit cũng nằm trong thư mục này. Chạy chúng từ gốc repo, ví dụ `python tools/part-editor/prepare_admin_catalog.py`.

Đây là trang cục bộ; nút **Kết nối server** dùng tài khoản có `is_admin=1`
để xác thực với action `-126` trong `Controller` của game server. Các thao tác
đọc/ghi SQL chạy **trên game server** với DB trong `server.properties` của BE.
Máy chạy editor chỉ cần địa chỉ IP và cổng game, không cần cổng MariaDB.
Phải build và triển khai BE có action này lên server trước; cổng game của bản
cũ sẽ không hiểu lệnh. Công cụ không xuất SQL. Mỗi lần bấm
**Lưu vào SQL**, API kiểm tra `item_template`, `cai_trang` hoặc `mini_pet`,
`part`, loại và số frame, giới hạn byte/short rồi ghi trong một transaction.
Part bị sửa được sao chép sang ID mới; part cũ và item khác giữ nguyên.

## Chạy trên Windows

Trên Windows bấm đúp `PartStudio.cmd` ở thư mục repo, nhập IP/cổng game (Enter
để dùng `103.116.52.124:14445`), rồi đăng nhập bằng **tài khoản admin** ngay
trên trang. Trang sẽ tự mở trong trình duyệt. Nếu muốn chạy từ PowerShell:

```powershell
& .\tools\part-editor\run.ps1
```

Chạy lại lệnh sẽ tự đóng phiên Part Studio cũ của cùng thư mục repo trước khi
mở phiên mới. Trang cũ và các thay đổi chưa lưu trong trang sẽ mất; đăng nhập
admin lại ở phiên mới.

Script dùng JDK và JAR phụ thuộc sẵn có trong `Server/target`. Build BE mới
trước khi triển khai và chạy editor. Nó in URL
`http://127.0.0.1:8182/?token=...`; nếu cổng 8182 đang được dùng, công cụ tự
chọn cổng cục bộ khác. Mở đúng URL được in ra. HTTP chỉ lắng nghe trên
loopback và mọi action cần token ngẫu nhiên của phiên chạy. Không nhập tài
khoản admin vào file cấu hình hay URL.
Khi tải lại trang trong lúc `PartStudio.cmd` vẫn chạy, editor tự dùng lại phiên
admin đã xác thực và nhớ tên tài khoản trong trình duyệt. Mật khẩu không được
lưu; nếu đóng rồi chạy lại công cụ thì đăng nhập lại.

Nếu ảnh bắt đầu báo `EOFException` sau khoảng 40 giây, BE đang chạy còn giữ
bộ đếm chờ đăng nhập của phiên Part Studio. Bản BE hiện tại đặt bộ đếm về 0
sau khi xác thực admin. Cần triển khai JAR BE mới và khởi động lại game server;
chỉ tải lại trang editor không thay được mã đang chạy trên game server.

1. Chọn **Cải trang** hoặc **Pet** để tải toàn bộ item tương ứng từ DB; chọn
   một item để xem mapping và từng part. Pet type 18/21 dùng ba part đầu/thân/chân
   trong `mini_pet`. Pet type 18 thiếu bộ part sẽ không dùng được cho tới khi
   cấu hình đủ; ảnh `pet_follow` cũ không còn được dùng cho type 18.
   Pet type 72 đi theo dùng icon item hoặc sprite riêng trong `pet_follow`;
   ba part đầu/thân/chân không áp dụng. Mục **Hình pet đi theo** cho chọn
   sprite trên server hoặc tải PNG, nhập số frame và xem từng frame trước khi
   lưu. Sprite là một PNG xếp các frame theo chiều dọc; rộng/cao là kích
   thước một frame ở mức x1. Nếu bỏ sprite riêng, game dùng icon item làm
   một frame tĩnh. Lưu item cập nhật `pet_follow` cùng transaction với item.
   Danh sách có bộ lọc riêng **Pet đi theo · 72** và tìm được bằng ID item.
   Nếu SQL trỏ tới icon/sprite chưa có PNG trong `resources/normal/image`,
   tool hiện dấu `?` và Image ID thiếu; có thể mở item để chọn hoặc tải ảnh mới.
2. Chọn part BE theo ID, hoặc part S14 theo ID. Ô **Nạp nhiều part** nhận 2–3
   ID cùng lúc, tự xếp theo loại đầu/thân/chân và chỉ cập nhật preview sau
   khi mọi ID đều hợp lệ. Có thể tiếp tục nạp một ID riêng ở từng nhóm. Khi
   nạp part S14, server so từng ảnh x1–x4 với BE và tạo image ID mới cho ảnh bị trùng nhưng khác nội
   dung. Ảnh nguồn thiếu phải được nhập thủ công trước khi lưu part đó.
   Part S14 được đọc từ `Server/resources/reference/server14/part.bin` trên
   máy chạy editor; ảnh gốc cần ở thư mục ngang repo
   `NRO-server15-assets/image/zoomN/icon/`. Khi nạp part tham chiếu, editor
   gửi ảnh nguồn tới action để server so sánh và cấp ID mới nếu cần.
3. Trước khi nhập PNG, chọn **PNG đem nhập là ảnh x mấy?**. Ảnh lấy từ
   `Server/resources/normal/image/4/icon` phải chọn **x4**; ảnh lấy từ
   `1/icon` phải chọn **x1**. Server giữ nguyên PNG ở mức zoom nguồn và tạo
   các mức còn lại theo kích thước logic của Unity. Mức chọn được nhớ trên máy.
   Nếu ảnh đã có trên game server, bấm **Ảnh trên server** ở icon hoặc từng
   frame; modal tải thumbnail theo trang, tìm theo Image ID hoặc lọc khoảng
   **Từ ID → Đến ID** (bao gồm cả hai đầu). Bấm **Chọn nhiều
   ảnh server** để chọn theo thứ tự frame liên tiếp, rồi bấm **Gán ảnh đã chọn**.
   Ảnh part thiếu một mức zoom sẽ không cho chọn. Chức năng này cần BE đã
   triển khai action `image-list`; chỉ mở lại Part Studio trên máy không cập
   nhật được action của BE đang chạy.
   Với part chưa có, nhấn **Tạo frame** hoặc **Chọn nhiều PNG** trong nhóm
   đầu/thân/chân. Nhiều file được xếp theo số trong tên. Part đầu nhận 2 PNG
   ở frame 00–01 và tự dùng ảnh #20 ở frame 02; chọn 3 PNG để thay ảnh mặc định.
   Part thân nhận 16 PNG ở frame 00–15; frame 16 tự dùng ảnh mặc định #16.
   Ảnh #80 không tự được gắn vào body mới. Chọn đủ 17 PNG để thay cả frame 16.
   Part chân nhận tối đa 13 PNG ở frame 00–12 và
   tự dùng ảnh #34 ở frame 13; chọn đủ 14 PNG để thay ảnh mặc định. Các frame
   còn lại để trống. Có thể chọn nhiều lần: lần sau bắt đầu ở frame chưa có ảnh
   đầu tiên và giữ các frame, tọa độ đã nhập. Chọn **Từ frame 00** hoặc vị trí
   khác để thay một đoạn ảnh cũ mà vẫn giữ các frame bên ngoài đoạn đó. Nếu
   chọn nhiều hơn số frame còn
   lại, editor báo lỗi trước khi tải ảnh; không bỏ qua file âm thầm. Kiểm tra
   preview và bấm **Tự căn**
   nếu cần. Vẫn có thể tải một PNG vào từng hàng. Bảng xem trước lấy trực tiếp
   PNG **x4** và hiển thị
   **từng frame** của Đứng 1/2, Run, Jump, Fall và các dáng còn lại;
   mỗi ô ghép đủ nhân vật.
   Với part chân chỉ có 6 PNG, editor hiện 6 hàng ảnh đã chọn; frame 13 tự dùng
   #34 và 7 vị trí giữa vẫn trống. Bấm **Xem 8 frame còn lại** để xem dáng Unity nào dùng mỗi vị trí
   và gán ID từ một frame chân đã có. Preview mặc định để trống vị trí chưa gán;
   editor không tự lặp ảnh chân vì bảng body↔chân của Unity không suy ra được
   ảnh phù hợp cho các vị trí còn thiếu.
   Thanh tải ảnh cho biết tiến độ; ảnh x4 thiếu sẽ tạm dùng x1 và báo rõ,
   còn ảnh thiếu hoàn toàn được đánh dấu trong từng frame. Khung tự điều chỉnh
   để hiện trọn nhân vật ở các dáng rộng; cỡ ảnh thực tế có thể nhỏ hơn mức
   trên thanh trượt nếu cần tránh cắt hình. Thanh cỡ ảnh cho thu nhỏ tới 0,5×;
   ảnh nguồn vẫn là PNG x4 và mức hiển thị được nhớ trên máy. Kích thước logic
   được chia nguyên theo cách `Image.getWidth/getHeight` của Unity; phần pixel
   dư ở mép PNG x4 không được vẽ. Khung nhân vật
   lớn dùng để kéo chỉnh dáng đang chọn; ba ô ảnh dưới khung cho biết Image ID
   của đầu/thân/chân và cho chọn nhanh hình cần chỉnh. Các nút trước/phát/sau
   và thanh frame cho phép xem liên tiếp 33 dáng; nút phát chạy trong nhóm hành
   động đang chọn, hoặc toàn bộ 33 dáng khi chọn Tất cả. Lưới bên cạnh cho xem
   nhanh từng frame. Ảnh đã nhập từ thư mục x4 nhưng bị coi là x1 cần nạp lại
   với mức **x4**. Các Image ID cũ được giữ nguyên để tránh ảnh hưởng dữ liệu cũ;
   sau đó căn lại tọa độ trước khi lưu item.
   Có thể bật **Hiện part mẫu cho frame trống** để căn hình; part mẫu không
   được ghi vào item. Mở **Danh sách**
   khi cần chọn item. Có thể lọc
   nhóm, đổi hướng hoặc phóng to. Giữ chuột trên pixel có hình của
   đầu/thân/chân rồi kéo để di chuyển hình; vùng trong suốt không chọn nhầm
   hình. Có thể dùng nút mũi tên để dịch 1px. Thao tác chỉ áp dụng cho các
   frame dùng cùng **Image ID** (kể cả khi ID đó xuất hiện ở part khác).
   Bảng frame vẫn cho sửa riêng từng dáng. **Tự căn** dùng ảnh
   mẫu Unity.
   Unity dùng 3 frame đầu, 17 frame thân, 14 frame chân; dx/dy là byte có dấu
   trong khoảng −128…127.
   Nút **Xóa dòng** trong từng frame đặt đúng frame đó thành `[-1,-1,-1]`;
   bấm **Lưu vào SQL** để lưu. Các frame còn lại giữ nguyên.
4. **Lưu vào SQL** tạo hoặc cập nhật item và mapping. Nếu part đang dùng có
   toạ độ hoặc hình thay đổi, API cấp part ID mới. **Xóa mapping** bỏ ngoại
   hình nhưng giữ item; **Xóa item cuối** chỉ cho phép nếu ID là cuối bảng và
   không còn tham chiếu trong shop, sổ sưu tập hoặc túi nhân vật.
   Pet type 18/21 cần đủ ba part trong `mini_pet`; API kiểm tra PNG của mọi
   Image ID được gắn vào frame trước khi lưu. Frame để `-1` là vị trí cố ý để trống.
   SQL lưu `part.DATA` thành các dòng `[imageId, dx, dy]`: loại 0 có 3 dòng,
   loại 1 có 17 dòng, loại 2 có 14 dòng. `cai_trang` hoặc `mini_pet` trỏ tới
   ba Part ID; 33 dáng Unity chỉ chọn lại các dòng này. Khi sửa item cũ,
   `item_template.part` được giữ nguyên, trừ item chỉ có đầu vốn trỏ tới
   Part ID đầu và đầu đó vừa được cấp ID mới. Item mới chỉ có đầu tự gán
   `item_template.part` bằng ID đầu; item mới đủ bộ giữ `-1` như mẫu SQL.
5. **Cấp ID mới cho part trùng** sao chép các part tham chiếu khác BE sang
   ID mới trong bảng `part` và ghi quan hệ nguồn ở `admin_part_alias`.
   Thao tác này không tự gắn bộ head/body/leg vào item; cần kiểm tra trong
   editor trước khi gắn.

Với item đã nhập từ server 14, editor hiện `S14 #...` và nút **Nạp part
nguồn** nếu item template có `part_id` đã biết. Những item có `part_id=-1`
không thể suy ra trọn bộ head/body/leg chỉ từ icon; cần nhập các frame PNG
và kiểm tra preview bằng mắt.

Sau khi lưu, **khởi động lại BE**. BE nạp `part` và `item_template` vào RAM
khi khởi động; phiên bản data/item được tăng trong `admin_editor_state` để
client tải lại cache. Nếu DB trên game server không chạy, trang mở được nhưng
action báo lỗi và không có thay đổi nào được ghi.

Nguồn part S14 có 2.097 bản ghi; các ảnh tải từ server 15 có cùng `part.bin`
trong lần capture, nhưng tên vật phẩm server 15 chưa được xác minh riêng.
## Audit resource BE và sửa effect theo zoom

Chạy từ gốc repo để đối chiếu file hiện có với SQL seed (không đọc DB đang chạy):

```powershell
python tools/part-editor/audit_be_assets.py --out "$env:TEMP\be-asset-audit.json"
```

`be-asset-repair-report.json` lưu kết quả lần rà 28/11/2026 và các nguồn còn thiếu. Các mapping SQL được sửa có điều kiện trong migration V25; cần chạy migration trên DB đích và restart BE để nạp lại. V25 giữ tên item hiện tại.

`EffectAssetResolver` xử lý các bộ effect thiếu zoom khi BE trả gói `-66`: chỉ chọn atlas của cùng Effect ID, khớp toàn bộ data; sửa data lệch khi có đa số nguồn rõ ràng. Pixel được nhân bằng nearest-neighbor theo zoom của client, không ghi đè PNG gốc. Công cụ `ProbeEffectAssets.java` kiểm tra khả năng resolve mà không sửa file nguồn. Nếu thiếu atlas ở mọi zoom, report vẫn ghi thiếu; không thay bằng ảnh khác.

Đối chiếu `clone test/assets/zoom1..4/reference` ngày 30/11/2026: khôi phục
data và atlas x4 của effect 59 từ bộ cùng ID đã xác minh. Các aura 2, 6, 7,
8, 31 có sẵn ảnh động lớp sau; hoàn thiện lớp trước trong suốt và khai báo
một frame qua migration `V48__complete_reference_aura_layers.sql`. Lớp rỗng
giúp client nhận đủ hai lớp và vượt kiểm tra `VisualEquipment.namedPair`;
không thêm hình vẽ hay gắn aura vào item khác. Các aura biến hình 6, 7, 31
đã được `ConstPlayer.AURABIENHINH` tham chiếu sẵn. Chạy migration và restart
BE khi triển khai để nạp khai báo mới. Aura 11/12 vẫn thiếu ảnh nguồn.
Các effect 60, 62, 63, 65, 70 dùng tọa độ short (type 2); gói `-66` lấy
type từ định nghĩa JSON khi toàn bộ dữ liệu frame khớp file runtime,
thay cho type 0 cố định. Client trước 220 dùng serializer cũ sẵn có.

Rà cả capture và sáu file `.bin` bằng decoder của Clone Studio:

```powershell
python tools/part-editor/audit_reference_bundle.py --out Server/target/reference-bundle-after.json
```

Thêm `--apply` để bổ sung các record dart/effect đã xác minh; bản cũ được giữ
ở thư mục `.codex-backups/reference-game-data-20261130` ngang repo. Tool giữ
nguyên record khác nội dung, chỉ điền dart 63 trống/effect 173 dùng ảnh tạm và
nối các record còn thiếu. Kết quả đã áp dụng: dart 63–66, effect 173/174 và
19 slot effect 175–193 trống theo nguồn. Cả 21 Image ID dùng trong các bộ
này khớp byte với ảnh x1–x4 hiện có. Arrow, skill, image đã khớp capture.
`part.bin` khớp nguyên bản trong `resources/reference/server14/part.bin`;
BE đang gửi part từ SQL qua `PartManager`, không dùng file update_data/part cũ.

`reference-bundle-audit.json` lưu kết quả rà 68.956 PNG (gồm icon/resource và
2.248 ảnh reference), danh sách đủ 102 bộ flag/321 frame ở x4 và liên kết
item. Lần kiểm tra triển khai 30/11/2026 dùng export chỉ đọc từ DB trên server
103.116.52.124:14445 sau V49, giữ ID item hiện tại. 149 Image ID được part tham chiếu không có
PNG trong capture, BE và các bộ server 14/15/Unity đã tìm cục bộ; report ghi
rõ từng ID theo zoom.

V49 bổ sung template Con tím #3114, Thổ Thần Lasuna #3115, Nguyện thần #3116,
Danh Hiệu Bất Bại #3117 khi chưa có template tương ứng. Flag 77/78/79/83 chứa
mảnh Urôn thuộc part 1583/1584/1585 (bộ cải trang nguồn #1698), không phải các
frame nguyên người. Effect 220 ráp tám dáng từ các part đó theo `char-info.json`,
dùng ảnh gốc ở từng zoom. V49 chuyển phụ kiện Hinatu/Kamatsu trỏ vào các mảnh
sang effect hoàn chỉnh, giữ nguyên ID/tên item và mọi cải trang hiện có.
Effect 219 ghép sáu frame Bất Bại từ Image ID 30502–30507; cắt phần đệm trong
suốt, không bỏ pixel hình. Hai effect mới dùng namespace riêng với flag 210
và không thay dynamic effect 210 đang có. Chạy V48/V49, đưa kèm resource và
restart BE để nạp template/version mới.

Effect 220 dùng nhóm action có dấu kết thúc cho client type 5; effect 219
dùng chuỗi frame phẳng cho danh hiệu type 4. Dữ liệu danh hiệu 84 và 215 cũng
đã bỏ dấu kết thúc action khỏi chuỗi phẳng ở cả bốn zoom: dấu này khiến client
bỏ vẽ một nhịp mỗi vòng. File PNG và nhịp của sáu frame gốc được giữ nguyên.
BE đọc lại file effect ở mỗi request, nên bản sửa hai danh hiệu chỉ cần client
kết nối lại để nạp effect, không cần sửa DB hay restart server.

Bản sửa đã triển khai lên server, V48/V49 đã áp dụng; bản cũ được giữ trong
`target/reference-live-audit-20261130/backup` trên server. Kiểm tra tài nguyên
giải mã 54.099 PNG và resolve 256 trường hợp effect/zoom đều đạt. Các file
dart/arrow/effect/image/skill nhận trong cache Unity khớp byte với bản server
đã chuẩn bị; toàn bộ 2.687 part nhận trong client khớp export SQL hiện tại.
99 bộ flag có item hoặc bộ ghép hợp lệ; ba bộ 28/30/31 dùng riêng cho nhiệm vụ
và ngọc rồng. Catalog tổng vẫn có 39 mẫu thiếu tài nguyên/mapping (38 mẫu
ngoại hình và một mẫu trang bị thường) và 19 icon
không có ảnh nguồn; các mẫu này được ghi blocked, không tính là đã khôi phục.

Harness `ExhaustiveVisualCatalogCheck` chỉ vẽ nhân vật preview, không gửi lệnh
đổi trang bị. Khi chạy nền, harness giữ FixedUpdate hoạt động để quá trình
chuyển map không khóa hàng đợi gói tin. Bằng chứng triển khai, export trước/sau,
kết quả equip trong JVM và ảnh native nằm trong `Server/target/reference-live-audit`.

Rà danh tính icon ngày 01/12/2026, sau V50–V53: sửa 42 món, giữ nguyên toàn bộ
2.257 ID/tên/loại vật phẩm. Khôi phục 166 Image ID riêng ở cả bốn zoom, 13 part
và bốn bộ phụ kiện; sửa 1.140 PNG sai tỉ lệ thuộc 718 Image ID. Các ảnh bị trùng
ID giữa những bộ nguồn được đưa vào namespace riêng, không chép đè frame của
nhân vật khác. Ảnh sửa zoom thay đổi cả version theo `length % 127`, tránh giữ
ảnh cũ trong cache client. Mọi file đã triển khai giữ quyền sở hữu `deploy`.

Nguồn, SHA-256 và thay đổi từng món nằm trong `item-icon-identity-repairs.json`,
`item-asset-identity-followups.json`, `icon-zoom-identity-repairs.json`.
`asset-identity-audit.json` ghi kết quả và danh sách chưa hoàn tất: 28 mẫu chưa đủ
cấu hình/tài nguyên, 12 Image ID thiếu PNG dùng bởi 13 template, cùng các món
còn hình chưa khớp tên. Kiểm tra kỹ thuật không đồng nghĩa mọi danh tính đã đúng.

Kiểm tra sau triển khai gồm 152 preview native (hai lượt, cả hai hướng), 3.571
lượt đối chiếu hash PNG, 1.738 template và toàn bộ 2.700 part nhận trong client.
Trang bị thật của tài khoản test không đổi. Bộ thử BE chạy 3.129 lần trang bị
trên cả ba chủng tộc, không lỗi và không ghi DB. Bằng chứng hiện tại nằm trong
`Server/target/admin-other-icon-audit`; các trang ảnh dùng để xác nhận nằm riêng
trong `native-v52-verified` và `native-v53-verified`.

V54/V55 khôi phục thêm hai danh tính từ dữ liệu nguồn đi kèm ảnh: Tử Thần 2
#2054 có icon và atlas đủ tám frame 75×75; Hồn Linh Thú #2096 dùng đúng icon
quả cầu linh hồn. Ba Image ID riêng 32371/32372/32385 có đủ bốn zoom, không
thay ảnh dùng chung. Tổng sau V55: 44 món đã sửa, 169 Image ID đã khôi phục;
giữ nguyên toàn bộ ID, loại và chỉ số vật phẩm. Hai migration đã chạy trên
server sau khi diễn tập hai lượt bằng bảng tạm. Sáu bài kiểm tra danh tính đạt;
3.129 lượt equip của catalog sau V54 không lỗi và không ghi DB. Kiểm tra native
152 mẫu ở trên thuộc V52/V53, chưa tính là kiểm tra native cho hai món mới.

Catalog sau V57 còn 26 mẫu thiếu cấu hình/tài nguyên (gồm hai món được bỏ qua), 12 template dùng 11 mã icon
thiếu PNG và năm danh tính icon chưa xác minh. Loại trừ Cải trang Test #1849
và Nro Not Buff #1273 theo yêu cầu, sau V57 còn 28 vật phẩm riêng biệt chờ duyệt và tích hợp. `asset-identity-audit.json`
giữ trạng thái chưa xác minh toàn bộ. Sáu bộ pet tải từ nguồn khớp chủ đề nhưng
chưa chứng minh là bộ gốc của item hiện tại, nên mới đưa vào bảng xem trước.
V57 đã sửa Nông Dân Chăm Chỉ #1298 từ loại đeo lưng 11 sang danh hiệu 39, dùng
đúng ảnh nguồn effect 223 và vị trí danh hiệu. Đây là một sửa phân loại có chủ
đích để tránh chữ bị lật khi đổi hướng; ID, icon, tên và chỉ số món đó giữ nguyên.

Các bản xem trước tự tạo bằng công cụ image_gen nằm trong
`artwork/asset-review-20261201`, kèm prompt đầy đủ. Thú Băng được duyệt làm
phương án dự phòng khi thiếu ảnh gốc. Gia Vị Tổng Hợp #2031 và Phụ Gia Tạo Màu
#2032 đã được duyệt và áp dụng qua V56 bằng hai Image ID riêng 32386/32387.
Hai ảnh mới xuất 24×24 pixel logic ở đủ bốn zoom, giữ nền trong suốt. Đây là
thiết kế mới được duyệt, không phải ảnh gốc khôi phục. Tổng sau V56: 46 món đã
sửa, 171 Image ID mới; ID, loại và chỉ số vật phẩm vẫn giữ nguyên. V56 đã diễn
tập hai lượt trên bảng tạm và xác minh chỉ hai icon đổi trên DB thật. Danh sách
còn lại nằm trong `artwork/asset-review-20261201/remaining-items-after-v56.txt`.

Tổng sau V57 là 47 món đã sửa; 171 Image ID mới và effect 223 được khôi phục.
Catalog hiện tại qua 3.129 lượt equip BE không lỗi, không ghi DB. Hai món
Nro Not Buff #1273 và Cải trang Test #1849 được giữ nguyên theo yêu cầu.

Toàn bộ 28 đề xuất còn lại đã có ảnh và cấu hình thử, chưa áp dụng lên runtime:
11 cải trang mới, 11 linh thú (sáu bộ ảnh nguồn cùng chủ đề, năm bộ mới), một
Hồn Ma Fide, bốn icon và một danh hiệu. `artwork/asset-review-20261201/remaining`
chứa ảnh gốc tạo bằng công cụ image_gen, prompt đầy đủ, ba bảng xem trước,
`review-plan.json` và bản mapping SQL nháp. Fide chai là cách dựng mới theo tên,
không khẳng định là ngoại hình gốc. Mẫu Heles đã bỏ đuôi sai; Dragon Rider đã
được làm sạch nền trước khi xuất. Mẫu áo #1273 có lưu bản thử nhưng đã bỏ khỏi
toàn bộ kế hoạch tích hợp theo yêu cầu mới nhất.

Người dùng yêu cầu tách đúng part và tư thế nguồn. Bản thử đặt toàn bộ người
vào body đã bị loại, chưa từng áp dụng lên runtime. SQL nháp cũ được đánh dấu
SUPERSEDED; không dùng lại. Bản hiện tại nằm trong
`artwork/asset-review-20261201/native-parts`, gồm atlas tham chiếu tư thế nguồn,
prompt tạo ảnh, 11 atlas mảnh riêng và `data-part-costumes.json`.

`PrepareReviewedVisuals.java` chỉ xuất sang thư mục thử được chỉ định, không
sửa SQL hay resource runtime. Cải trang bắt buộc cung cấp atlas tách mảnh;
exporter từ chối kiểu dồn cả người vào thân. Mỗi bộ có 3/17/14 slot đầu/thân/chân:
2 đầu, 16 thân và 13 chân có ảnh riêng; ba slot cuối giữ đúng frame chuyển động
của nguồn. 341 mảnh mới được vẽ theo thứ tự/tư thế part 0/57/58 và CharInfo.
Body/leg dùng kích thước logic zoom 1 cùng điểm gắn nguồn; head được tính lại
kích thước và dx/dy để giữ điểm nối cổ khi đổi tóc/mũ. Mọi frame có dữ liệu
[Image ID, dx, dy], không để head/leg trống để thay bằng ảnh nguyên người.

Bộ thử hiện tại có 33 part, 388 Image ID dự kiến và 1.568 file tài nguyên.
726 bản ghép dùng CharInfo và hai hướng không bị cắt khung; đây là kiểm tra
ghép theo dữ liệu native, chưa phải chạy client thật. Bản dữ liệu tách part
đã qua lại 72 lượt equip BE trên ba chủng tộc, không lỗi/không ghi DB; SQL nháp
đã chạy hai lần bằng bảng tạm trên MySQL. Bước áp dụng và chạy client còn chờ
duyệt hình theo yêu cầu xem trước của người dùng. ID #1273/#1849 vẫn bị loại.

## Kết quả mới nhất: V58 — 01/12/2026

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

Các mô tả “chưa áp dụng/chờ duyệt” ở phần V57 phía trên là lịch sử trước V58. Trạng thái hiện tại nằm trong `asset-identity-audit.json` và `artwork/asset-review-20261201/native-parts/status.json`.
