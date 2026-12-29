# 🍀 GoTat cho Android

Bàn phím tiếng Việt Telex — cùng lõi bỏ dấu với GoTat trên Mac.

- Telex đầy đủ (dod → đo, gõ nhầm rồi ⌫ vẫn bỏ dấu lại, ⌫ sau Space bỏ dấu tiếp)
- Gõ tắt chữ / emoji · Bung khi gõ đủ · Luôn giữ Tiếng Anh (test · ddc=đc)
- Nút **VI/EN** đổi Việt ↔ Anh · nút **🎤** gọi giọng nói Google
- Nhập / Xuất `GoTat.txt` (cùng định dạng bản Mac)
- Ô mật khẩu, email, địa chỉ web: tự gõ thường, không bỏ dấu

## Tải APK
GitHub tự build mỗi lần có code mới: **Releases → GoTat.apk** (hoặc `releases/latest/download/GoTat.apk`).

## Cài trên điện thoại
1. Tải `GoTat.apk` → mở → cho phép "cài app từ nguồn này".
2. Mở app GoTat → **1. Bật GoTat** → bật GoTat (Telex) → **2. Chọn GoTat**.
3. 🎤: bật thêm "Nhập liệu bằng giọng nói của Google" ở bước 1 để nói ngay trên bàn phím
   (chưa bật thì GoTat mở màn hình nói của Google, nói xong tự chèn chữ).

## Mã nguồn
| File | Việc |
|---|---|
| `TelexEngine.java` | lõi Telex — chép y GoTat Mac `TelexEngine.swift`, sửa bên này thì sửa bên kia |
| `BoGo.java` | xử lý phím: nhớ từ, gõ tắt, Luôn giữ, ⌫ |
| `DuLieu.java` | đọc / ghi GoTat.txt |
| `GoTatIME.java` | bàn phím (InputMethodService) + 🎤 |
| `BanPhimView.java` | vẽ phím |
| `CaiDatActivity.java` | màn hình cài đặt |
| `GiongNoiActivity.java` | màn hình nói của Google (khi chưa bật bàn phím giọng nói) |
| `Kho.java` | lưu GoTat.txt + tuỳ chọn trên máy |

Khoá ký `app/gotat.keystore` cố định để bản mới cài đè bản cũ (app dùng riêng).

### 15/12 · Sửa 5 mục VIEC_CHO (v1.0.9)
- **BanPhimView.java**: thêm hàng số 1–0 trên trang chữ (cao bằng hàng chữ; trang ?123 giữ nguyên, hàng tự giãn để bàn phím không đổi chiều cao). Phím cách ăn lúc nhấc tay; trượt ngang > 12dp = dời con trỏ, mỗi 10dp 1 chữ, rung nhẹ mỗi bước; gõ phím khác khi đang đè Space thì Space được gõ trước.
- **GoTatIME.java**: Enter lúc micro bật = chốt câu, gửi, micro vẫn nghe tiếp; ô nhiều dòng có hành động Gửi thì Enter gửi (giống Gboard); gửi xong rung nhẹ. Chống lặp câu nói (Google báo kết quả 2 lần). onUpdateSelection không quên từ khi chữ trước con trỏ vẫn đúng → hết gõ tắt lâu lâu không bung.
- **BoGo.java**: thêm `dangHien()`.
- Bản cũ: `NhatKy/truoc_5muc_15-12/`.

### 15/12 · Sửa #6 #7 #8 (v1.0.10)
- **BoGo.java / DuLieu.java**: tìm chữ tắt không phân biệt hoa thường ("Ss" → "Sửa file", giữ hoa chữ đầu). Space mà GoTat lỡ quên từ đang gõ → đọc từ cuối trong ô để bung (gõ tắt không còn "đứng").
- **GoTatIME.java**: Enter lúc micro bật → chốt câu, tắt micro, gửi. Ô chat đang có chữ bỗng trống (bấm nút gửi của app) → tắt micro. Hết câu mở lượt nghe mới ngay (bỏ chờ 250ms) + xin Google chờ 2 giây im lặng mới hết câu. Bỏ cơ chế "gửi xong nghe tiếp" của v1.0.9.
- Bản cũ: `NhatKy/truoc_4muc_15-12b/`.

### 15/12 · Hàng đệm trang ?123 (v1.0.11)
- **BanPhimView.java**: trang ?123 thêm hàng đệm xanh (không bấm) dưới cùng → đủ 5 hàng như trang chữ, mọi hàng cao 52dp, hàng số 1–0 đứng yên khi chuyển trang. Bản cũ: `NhatKy/truoc_hangdem_15-12/`.

### 15/12 · Dời hàng đệm lên trên hàng micro (v1.0.12)
- **BanPhimView.java**: hàng đệm xanh trang ?123 nằm giữa hàng ký hiệu và hàng micro → hàng số và hàng micro/Space/Enter đứng yên khi chuyển trang. Bản cũ: `NhatKy/truoc_doidem_15-12/`.

### 15/12 · 2 trang ký hiệu kiểu iPhone (v1.0.13)
- **BanPhimView.java**: trang 123 (`- / : ; ( ) ₫ & @ "`, `[ ] { } # % ^ * + =`, `#+= . , ? ! ' ⌫`) và trang #+= (`_ \ | ~ < > $ ¥ € •`, `£ ° × ÷ ± ≈ ≠ ≤ ≥ …`, `123 . , ? ! ' ⌫`); bỏ hàng đệm. Cả 3 trang 5 hàng → hàng số và hàng micro/Space/Enter đứng yên. Bản cũ: `NhatKy/truoc_kyhieu_15-12/`.

### 15/12 · Cỡ phím kiểu iPhone + hàng phép tính xanh (v1.0.14)
- **BanPhimView.java**: cỡ phím tính theo bề ngang máy với tỷ lệ đo từ iPhone: khe ngang 14% bước phím, phím cao 1,19 × bề rộng (giới hạn 38–54dp), khe dọc 1,85 × khe ngang, lề ½ khe; ⇧ ⌫ #+= 123 hẹp 1,165 phím, khe tới phím chữ rộng; hàng dưới 1,25·1·1·4·1·1,75; vùng chạm phủ cả khe (không chỗ chết). Hàng `£ ° × ÷ ± ≈ ≠ ≤ ≥ …` nền xanh nhạt, ký hiệu xanh Enter. Bản cũ: `NhatKy/truoc_cophim_15-12/`.

### 16/12 · Phím to hơn + thanh Cỡ phím (v1.0.15)
- **BanPhimView.java**: khe ngang 11% bước phím, phím cao 1,38 × bề rộng (40–58dp) × cỡ phím; chữ cái / số 25dp, phím đặc biệt 16dp đậm, phím cách 14 / 12,5dp, micro to hơn — tất cả nhân theo cỡ phím. Hàm `datCo()`.
- **GoTatIME.java**: đọc `coPhim` (%) mỗi lần mở bàn phím.
- **CaiDatActivity.java**: thanh trượt "Cỡ phím" 90–130% (bước 5%) ở mục Tuỳ chọn.
- Bản cũ: `NhatKy/truoc_tophim_16-12/`.

### 16/12 · Hàng dưới mới (v1.0.16)
- **BanPhimView.java**: hàng dưới `# 1,1 · 🎤 1 · Space 5,5 · . 0,9 (nhìn 0,7, nép phải) · ↵ 1,5`, giống nhau cả 3 trang (ABC thay #). Bỏ phím VI/EN: giữ lâu # = đổi Việt/Anh, đang EN có chữ "EN" nhỏ ở góc #. Phím hẹp chia đôi khe cho vùng chạm phím bên cạnh (Space ăn thêm nửa khe phía dấu chấm). Bản cũ: `NhatKy/truoc_hangduoi_16-12/`.

### 16/12 · Hàng dưới kiểu iPhone (v1.0.17)
- **BanPhimView.java**: hàng dưới cả 3 trang `# / ABC 1,25 · 🎤 1,25 · Space 5 · ↵ 2,5` (như iPhone 123 · 😀 · Space · Nhập); bỏ phím ".".
- **GoTatIME.java**: chạm Space 2 lần trong 0,5s sau chữ/số → ". " + viết hoa chữ sau (như iPhone).
- Bản cũ: `NhatKy/truoc_iphone_duoi_16-12/`.

### 16/12 · Ký hiệu đúng thứ tự iPhone (v1.0.18)
- **BanPhimView.java**: trang 123 = 1–0 · `- / : ; ( ) ₫ & @ "` · hàng phép tính xanh · `#+= . , ? ! ' ⌫`; trang #+= = 1–0 · `[ ] { } # % ^ * + =` · `_ \ | ~ < > $ ¥ € •` · `123 . , ? ! ' ⌫`. Bản cũ: `NhatKy/truoc_kyhieu2_16-12/`.

### 16/12 · Hàng xanh lên dưới hàng số + tiếng "tách" khi bật micro (v1.0.19)
- **BanPhimView.java**: trang 123 = 1–0 · hàng phép tính xanh · `- / : ; ( ) ₫ & @ "` · `#+= . , ? ! ' ⌫`.
- **GoTatIME.java**: chạm 🎤 → rung + tiếng "tách" 2 nốt (880→1320Hz, 90ms, 30%, AudioTrack tự tạo, bỏ qua khi máy im lặng/rung); 120ms sau mới câm loa + nghe.
- Bản cũ: `NhatKy/truoc_amthanh_16-12/`.

### 16/12 · Bàn phím số cho ô OTP / PIN / SĐT (v1.0.20)
- **BanPhimView.java**: trang `trangPhim` 4 hàng phím to (1–9, ABC · 0 · ./+ · ↵ cao 2 hàng, ⌫, ␣), cao bằng bàn phím thường; `datBanPhimSo(phimThem)`; hàng tự giãn khi trang ít hàng.
- **GoTatIME.java**: ô SĐT → số + "+", ô số → số (+ "." nếu thập phân), ô chữ có gợi ý/nhãn OTP, mã xác nhận/thực/minh, verification, PIN, passcode, one-time → số. `laOMa()`.
- Bản cũ: `NhatKy/truoc_banphimso_16-12/`.

### 30/12 · Chép sửa lỗi xoá của GoTat Mac (27/12) (v1.0.21)
- **BoGo.java**: nhớ tới 50 từ chốt bằng 1 dấu cách (`tuTruoc`), xoá lùi qua nhiều từ vẫn bỏ dấu tiếp; Enter / 2 dấu cách → quên; sau mỗi ⌫ `khopLai()` đặt lại phím theo chữ còn trên màn hình (hết khoá cả từ); xoá dấu câu/số → chữ trước nó thành từ đang gõ (`anh,` ⌫ `s` → `ánh`).
- **TelexEngine.java**: `rawTheoChu` + `tachThanh` (chữ → phím, chấp nhận lệch chỗ dấu thanh, uơ = ươ, phím dấu gõ đúp).
- Thử lõi: `thu/Thu.java` (javac BoGo/TelexEngine/DuLieu + Thu) 29/29. Bản cũ: `NhatKy/truoc_xoa_mac2712_30-12/`.
