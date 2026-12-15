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
