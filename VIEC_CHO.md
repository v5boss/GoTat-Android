# GoTat Android — Việc chờ

Chế độ GHI (từ 15/12 20:47): Boss hỏi / yêu cầu gì chỉ ghi vào đây. Chỉ khi Boss nhắn **"sửa file"** mới sửa code, đẩy lên GitHub và build.

## 1. Biết khi nào Boss bấm gửi (15/12 20:44) — ✅ ĐÃ SỬA 15/12 21:05 (v1.0.9)
- Bấm phím **Gửi** của GoTat → biết chắc (performEditorAction).
- Bấm nút gửi của app (Zalo, Messenger…) → không biết trực tiếp; đoán được khi ô chat đang có chữ bỗng trống.
- Câu hỏi 1: biết lúc gửi để làm gì?
  - a. rung nhẹ
  - b. tự tắt micro
  - c. tự thêm chữ ký "Tài Chính Xanh – 0961.390.340" trước khi gửi
- 20:48 Boss: nói xong 1 câu sẽ gửi bằng phím Enter (của GoTat).
- Hiện trạng: đang bật micro mà bấm Enter → tắt micro, giữ chữ đã nói, rồi Gửi. Ô chat nhiều dòng (Messenger, Zalo…) thì Enter đang xuống dòng, không gửi, dù app có nút Gửi.
- Câu hỏi 2: bấm Enter lúc micro đang bật thì sao?
  - a. gửi xong micro vẫn bật, nói câu tiếp → Enter → gửi tiếp (nói chat liên tục)
  - b. gửi xong tắt micro (như hiện tại)
- Câu hỏi 3: ô chat nhiều dòng mà app có hành động Gửi thì phím Enter làm gì?
  - a. hiện "Gửi" và gửi luôn (giống Gboard)
  - b. giữ xuống dòng như hiện tại

## 2. Tin nhắn bị hiện 2 lần — xoá chữ lặp (15/12 20:48) — ✅ ĐÃ SỬA 15/12 21:05 (v1.0.9)
- Nghi nguyên nhân (giọng nói): bộ nhận giọng của Google trên một số máy gọi `onResults` 2 lần cho cùng 1 câu → GoTat chèn câu đó 2 lần. Code hiện không chặn lần thứ 2.
- Hướng sửa: mỗi lượt nghe chỉ nhận kết quả 1 lần (bỏ lần trùng); thêm chặn: câu mới giống hệt câu vừa chèn ngay trước con trỏ thì bỏ.
- Câu hỏi 4: lặp lúc nào?
  - a. lúc nói bằng micro
  - b. lúc gõ phím bình thường
  - c. lúc bấm Enter / Gửi
- 20:50 Boss trả lời: 4a (lặp lúc nói bằng micro).

## 3. Thêm hàng số (15/12 20:52) — ✅ ĐÃ SỬA 15/12 21:05 (v1.0.9)
- Hiện trạng: trang chữ có 4 hàng (QWERTY 3 hàng + hàng dưới); số chỉ có ở trang ?123.
- Hướng sửa: thêm hàng `1 2 3 4 5 6 7 8 9 0` trên cùng trang chữ (BanPhimView: trangChu + onMeasure tính 5 hàng).
- Câu hỏi 5: chiều cao hàng số?
  - a. thấp hơn hàng chữ (~40dp) → bàn phím chỉ cao thêm chút
  - b. cao bằng hàng chữ (52dp)
- Câu hỏi 6: trang ?123 (đã có hàng số) thì sao?
  - a. giữ nguyên
  - b. bỏ hàng số trùng ở trang ?123, thay bằng ký hiệu khác
- 20:53 Boss trả lời: 5b (cao bằng hàng chữ), 6a (giữ trang ?123).

## 4. Gõ tắt lâu lâu bị đứng, không bung (15/12 20:54) — ✅ ĐÃ SỬA 15/12 21:05 (v1.0.9)
- Nguyên nhân đọc được (GoTatIME.onUpdateSelection): app báo vị trí con trỏ **trễ** (gõ nhanh). Báo cũ tới sau khi đã gõ chữ mới → GoTat tưởng Boss chạm chỗ khác → quên từ đang gõ (bo.reset) → Space không bung. Dễ dính nhất với chữ tắt có dấu câu (";ok"), vì sau dấu ";" luôn có 1 báo "không có chữ tạm".
- Thêm: một số app (Zalo, Messenger, ô web) không báo vùng chữ tạm → GoTat reset sau mỗi phím.
- Hướng sửa: trước khi quên từ, đọc lại chữ ngay trước con trỏ; nếu vẫn đúng là từ đang gõ (prefixScreen + out) thì bỏ qua báo trễ, không reset. Chỉ reset khi con trỏ thật sự đã chạy chỗ khác.
- Câu hỏi 7: chữ tắt nào hay bị?
  - a. cả loại thường (ss, tks) lẫn loại có dấu (;ok)
  - b. chủ yếu loại có dấu câu (;ok)
  - c. không để ý
- Câu hỏi 8: hay bị ở app nào?
  - a. Zalo
  - b. Messenger
  - c. app khác / mọi app

## 5. Đè phím Space kéo để di chuyển con trỏ (15/12 20:56) — ✅ ĐÃ SỬA 15/12 21:05 (v1.0.9)
- Hiện trạng: mọi phím (kể cả Space) ăn ngay lúc chạm xuống, không có kéo.
- Hướng sửa (BanPhimView): Space đổi sang ăn lúc nhấc tay; nếu tay trượt ngang trên Space → không gõ cách, mà dời con trỏ trái/phải theo khoảng trượt (GoTatIME: chốt từ đang gõ, setSelection). Rung nhẹ mỗi bước dời. Trượt trên Space thì phím cách sáng lên báo đang dời.
- Câu hỏi 9: bắt đầu dời thế nào?
  - a. chạm Space rồi trượt ngang là dời luôn (giống Gboard)
  - b. phải giữ Space ~0,4 giây rồi mới trượt
- Câu hỏi 10: độ nhạy?
  - a. trượt ~1 bề ngang ngón tay nhỏ (~10dp) = 1 chữ
  - b. chậm hơn (~16dp = 1 chữ), dễ dời chính xác

- 20:57 Boss: "sửa file" → làm theo 1a 2a 3a 4a 5b 6a 7a 8c 9a 10a.

## 6. Ghi âm cảm giác không còn nhạy (15/12 21:07) — ✅ ĐÃ SỬA 15/12 21:25 (v1.0.10)
- Đã đổi phần micro gần đây: v1.0.5 câm loa khi micro bật; v1.0.9 chặn câu lặp (bỏ kết quả lần 2; bỏ câu nếu y hệt chữ ngay trước con trỏ mà chưa hiện chữ tạm), bỏ qua lỗi báo sau khi đã có kết quả.
- Có sẵn từ v1.0.3: hết 1 câu, Google tắt nghe, GoTat chờ 250ms rồi mở lượt mới (Google cần thêm ~0,5s khởi động) → nói tiếp ngay thì mất mấy chữ đầu câu; im 3 lượt tự tắt.
- Hướng sửa tuỳ triệu chứng:
  - mất chữ đầu: mở lượt mới ngay (0ms), Android 13+ dùng chế độ nghe liền mạch (EXTRA_SEGMENTED_SESSION) không ngắt giữa câu.
  - bị bỏ câu: nới chặn lặp (chỉ bỏ kết quả lần 2 của cùng lượt).
  - tự tắt sớm: tăng số lượt im lên 5 hoặc chỉ tắt khi Boss chạm 🎤.
- Câu hỏi 11: cảm giác "không nhạy" là gì?
  - a. nói câu tiếp bị mất mấy chữ đầu
  - b. có câu nói xong mà không hiện chữ
  - c. micro hay tự tắt
  - d. chữ hiện chậm hơn trước
- 21:08 Boss trả lời: 11a (nói câu tiếp bị mất mấy chữ đầu).

## 7. Gửi (Enter) xong thì tắt ghi âm luôn (15/12 21:08) — ✅ ĐÃ SỬA 15/12 21:25 (v1.0.10)
- Đổi lại câu 2 → **2b**: bấm Enter lúc micro bật → chốt câu đang nói, gửi, rồi tắt micro (rung báo tắt). Bỏ phần "nghe tiếp sau khi gửi" của v1.0.9.
- Câu hỏi 12: bấm nút gửi của app (mũi tên Zalo/Messenger, không phải phím Enter GoTat) thì sao?
  - a. cũng tắt micro (GoTat đoán đã gửi khi ô chat đang có chữ bỗng trống)
  - b. chỉ tắt khi bấm Enter của GoTat

## 8. Không gõ tắt được nữa (15/12 21:09, sau khi cài v1.0.9) — ✅ ĐÃ SỬA 15/12 21:25 (v1.0.10)
- Đã đọc lại code v1.0.9: đường phím cách → bo.cach → tìm chữ tắt vẫn nguyên; bộ thử lõi 27/27 (ss →sửa file, ;ok, tks…) vẫn đúng. Thay đổi đụng gần: Space ăn lúc nhấc tay; onUpdateSelection giữ từ khi chữ trước con trỏ còn đúng. Chưa thấy chỗ nào làm hỏng hẳn → cần Boss thử để khoanh vùng.
- Nghi thêm: danh sách chữ tắt bị mất (nếu đã gỡ app trước khi cài lại → GoTat.txt về mặc định) hoặc công tắc "Bật gõ tắt" bị tắt.
- Câu hỏi 13: thử gõ `ss` rồi Space trong ô thử của app GoTat:
  - a. `ss` cũng không bung → lỗi code, mình sửa
  - b. `ss` bung được, chỉ chữ tắt của Boss không bung → danh sách bị mất, nhập lại GoTat.txt
  - c. lúc được lúc không
- 21:10 Boss trả lời: 13a (ss cũng không bung → lỗi code).
- 21:12 Mình đã chạy giả lập cả bàn phím (GoTatIME + ô nhập giả, báo con trỏ ngay và báo trễ): `ss␣ → sửa file`, `tks␣ → Cảm ơn nhiều 🙏` đều đúng ở v1.0.9. Chưa tái hiện được lỗi.
- Phát hiện phụ: ô có tự viết hoa đầu câu (Zalo, Messenger…) → gõ `ss` thành `Ss` → không khớp chữ tắt (so khớp phân biệt hoa thường). Đầu tin nhắn luôn bị. Hướng sửa: không phân biệt hoa thường khi tìm chữ tắt (Ss → Sửa file, giữ hoa chữ đầu).
- Câu hỏi 14: gõ `ss` + Space trong ô thử của app GoTat thì ô hiện gì?
  - a. `ss ` (có dấu cách, không bung)
  - b. `Ss ` (chữ S tự hoa)
  - c. không ra dấu cách luôn
- Câu hỏi 15: trong app GoTat, công tắc **Bật gõ tắt** đang bật và danh sách còn dòng `ss`?
  - a. bật, còn `ss`
  - b. tắt
  - c. danh sách không có `ss`
- 21:18 Boss: "sửa file" → 11a, 2b, 12a, 14a, 15a. Không dùng nghe liền mạch Android 13 (chưa thử được trên máy thật, dễ lỗi) — thay bằng mở lượt mới ngay + xin Google chờ lâu hơn.

## 9. Trang ?123: hàng đệm xanh cho khỏi giật (15/12 21:28) — ✅ ĐÃ SỬA 15/12 21:32 (v1.0.11)
- Hiện trạng: trang chữ 5 hàng (có hàng số), trang ?123 chỉ 4 hàng → v1.0.9 cho các hàng ?123 tự giãn cao hơn để bàn phím không đổi chiều cao → chuyển qua lại thấy phím phình/co, cảm giác giật.
- Hướng sửa (BanPhimView): mọi hàng luôn cao 52dp như nhau; trang ?123 thêm 1 hàng đệm (không bấm được) nền xanh, cao bằng 1 hàng phím.
- Câu hỏi 16: hàng đệm nằm đâu?
  - a. dưới cùng, dưới hàng ABC / Space (như Boss nói)
  - b. trên cùng → hàng ABC / Space đứng yên đúng chỗ như trang chữ, ngón cái khỏi tìm lại
- Câu hỏi 17: trong hàng đệm có gì?
  - a. trống trơn, nền xanh (màu phím Enter)
  - b. nền xanh + chữ trắng "Tài Chính Xanh · 0961.390.340"
- 21:29 Boss: hàng số phải đứng yên khi chuyển trang → chốt 16a (đệm dưới cùng): hàng 1–0 nằm trên cùng, cao 52dp ở cả 2 trang → đúng chỗ, không xê dịch. Đổi lại: hàng ABC/Space ở ?123 cao hơn 1 hàng so với trang chữ.
- 21:30 Boss: "sửa file" → 16a, 17a.

## 10. Dời hàng đệm lên ngay trên hàng micro (15/12 21:33) — ✅ ĐÃ SỬA 15/12 21:35 (v1.0.12)
- Hiện trạng v1.0.11: trang ?123 = số · ký hiệu · ký hiệu · hàng micro (ABC , 🎤 ␣ . ↵) · **đệm** (dưới cùng).
- Hướng sửa (BanPhimView): chèn hàng đệm vào giữa hàng ký hiệu thứ 3 và hàng micro → hàng số (trên cùng) và hàng micro / Space / Enter (dưới cùng) đều đứng yên đúng chỗ như trang chữ.

## 11. Trang ?123 thiếu 1 hàng ký tự (15/12 21:38) — ✅ ĐÃ SỬA 15/12 21:45 (v1.0.13)
- Hiện trạng v1.0.12: trang ?123 = `1–0` · `@ # $ _ & - + ( ) /` · `= * " ' : ; ! ? ⌫` · đệm xanh · hàng micro. Chưa có: % ^ ~ ` | \ < > [ ] { } ₫ € …
- Hướng sửa: thay hàng đệm bằng 1 hàng ký tự thật → vẫn đủ 5 hàng, không giật, hàng số và hàng micro vẫn đứng yên.
- Câu hỏi 18: hàng ký tự thêm gồm gì?
  - a. `% ^ ~ | \ < > [ ] ₫`
  - b. `% ~ < > [ ] { } ₫ €`
  - c. giữ hàng đệm xanh, không thêm
- 21:39 Boss: trình bày hàng ký tự giống iPhone. iPhone: trang 123 = `1–0` · `- / : ; ( ) $ & @ "` · `#+= . , ? ! ' ⌫`; trang #+= = `[ ] { } # % ^ * + =` · `_ \ | ~ < > € £ ¥ •` · `123 . , ? ! ' ⌫`.
- Câu hỏi 19 (thay câu 18): kiểu nào?
  - a. gộp 1 trang theo thứ tự iPhone, khỏi bấm #+= (5 hàng, bỏ đệm):
    `1–0` · `- / : ; ( ) $ & @ "` · `[ ] { } # % ^ * + =` · `_ \ | ~ . , ? ! ' ⌫` · hàng micro
  - b. đúng iPhone 2 trang (123 và #+=, phím #+= để chuyển), giữ hàng đệm xanh
- 21:40 Boss gửi ảnh bàn phím iPhone (123 có ₫ thay $; #+=), giao mình tự thiết kế, không hỏi nữa. **Chốt thiết kế (bỏ câu 18, 19):**
  - Trang chữ giữ nguyên. Hai trang ký hiệu theo đúng iPhone (Boss quen tay), mỗi trang đủ 5 hàng → **bỏ hàng đệm**, hàng số trên cùng và hàng micro dưới cùng đứng yên ở cả 3 trang.
  - Trang 123: `1–0` · `- / : ; ( ) ₫ & @ "` · `[ ] { } # % ^ * + =` · `#+= . , ? ! ' ⌫` · `ABC , 🎤 ␣ . ↵`
  - Trang #+=: `1–0` · `_ \ | ~ < > $ ¥ € •` · `£ ° × ÷ ± ≈ ≠ ≤ ≥ …` · `123 . , ? ! ' ⌫` · `ABC , 🎤 ␣ . ↵`
  - Lý do: ký tự hay dùng (₫ % + = # @ ( ) - /) dồn hết vào trang 123 → hiếm khi phải sang #+=; trang #+= thêm hàng ký hiệu tính toán (× ÷ ± ≈ ≠ ≤ ≥ °) và tiền tệ, hợp việc tài chính. Dùng " ' thẳng (không ″ ′ cong) để dán vào web/Excel không lỗi.
- 21:42 Boss: "sửa file" → làm đúng thiết kế đã chốt.

## 12. Kích cỡ / khoảng cách phím theo iPhone (15/12 21:46) — ✅ ĐÃ SỬA 15/12 22:00 (v1.0.14)
- Đo trên ảnh Boss gửi (bề ngang bàn phím 1424px; quy ra pt iPhone ≈ 1424/393):
  - phím chữ: rộng 123px, cao ~146px → **cao ≈ 1,19 × rộng** (phím dọc, không vuông)
  - khe ngang giữa 2 phím: 20px = **14% bước phím** (bước 142px); khe dọc: ~37px ≈ **2 × khe ngang**
  - lề trái/phải: 10px (½ khe); hàng ASDF thụt vào ½ phím (71px)
  - ⇧ / ⌫: 166px (≈1,35 phím), cách Z / M 49px (khe rộng hơn hẳn → khó bấm nhầm)
  - hàng 4 trang ký hiệu: #+= / 123 / ⌫ 165px, 5 phím . , ? ! ' mỗi phím 180px, cách phím đặc biệt 49px
  - hàng dưới: 123 158 · 😀 159 · Space 691 (≈ 48%) · Nhập 335 (≈ 23%)
  - trên phím hàng đầu ~28px, dưới hàng cuối ~69px (chừa vạch Home)
- GoTat hiện tại: phím cao 52dp, khe ngang = khe dọc = 5dp, ⇧/⌫ 1,5 phím sát Z/M, hàng dưới chia 1,5·1·1·4·1·1,5.
- Hướng sửa (BanPhimView.tinhViTri / hằng số): tính theo tỷ lệ iPhone từ bề ngang màn hình: bước phím = (rộng − lề)/10, khe ngang 14% bước, phím cao 1,19 × bề rộng phím, khe dọc 2 × khe ngang; ⇧/⌫ 1,35 phím + khe 49/142 bước; hàng 4 ký hiệu như iPhone; hàng dưới giữ 6 phím của GoTat (?123 · VI · 🎤 · Space · . · ↵) nhưng Space ≈ 48%, Enter ≈ 23%. Bàn phím 5 hàng (có hàng số) nên cao hơn iPhone 1 hàng.

## 13. Hàng phép tính (chế riêng cho Tài Chính Xanh) có chút màu xanh (15/12 21:47) — ✅ ĐÃ SỬA 15/12 22:00 (v1.0.14)
- 21:51 Boss đính chính: là hàng `£ ° × ÷ ± ≈ ≠ ≤ ≥ …` ở trang #+= (không phải hàng số).
- Thiết kế chốt: 10 phím hàng này nền xanh rất nhạt `#E8F5EC`, ký hiệu màu xanh Enter `#2E9E57`; bấm xuống nền `#C9E8D3`. Hàng khác giữ trắng → nhìn vào biết ngay hàng riêng của Tài Chính Xanh.
- 21:55 Boss: "sửa file" → #12 + #13. Hàng dưới chia 1,25·1·1·4·1·1,75 (giữ VI, 🎤, "." nên Space 40%, Enter 17,5% — không đạt 48%/23% của iPhone vì iPhone ít phím hơn).

## 14. Phím hơi nhỏ, khó nhìn — cho to hơn chút (16/12 01:43) — ✅ ĐÃ SỬA 16/12 01:50 (v1.0.15)
- Hiện trạng v1.0.14: phím cao ~40dp (máy phổ thông; v1.0.13 là 52dp), chữ cái 22dp, phím đặc biệt 15dp, khe ngang 14% bước phím.
- Thiết kế chốt (Boss dặn không hỏi):
  - phím cao hơn ~15%: tỷ lệ cao/rộng 1,19 → 1,38 (≈ 46dp), giới hạn 40–58dp
  - phím rộng hơn chút: khe ngang 14% → 11% bước phím (mặt phím rộng thêm ~3%), khe dọc giữ cảm giác thoáng
  - chữ to hơn: chữ cái 22 → 25dp, ?123 / ABC / VI / #+= 15 → 16dp đậm, số và ký hiệu 25dp
  - thêm trong app GoTat mục **Cỡ phím** (thanh trượt 90% – 130%, mặc định 100%) → Boss tự chỉnh to nhỏ tức thì, khỏi chờ build.
- 01:44 Boss: "sửa file" → làm đúng thiết kế đã chốt (phím ~48dp trên máy phổ thông).

## 15. Hàng dưới: bỏ VI/EN, thu ?123 và Enter, Space rộng (16/12 06:46) — ✅ ĐÃ SỬA 16/12 06:58 (v1.0.16)
- Boss: hay bấm lộn vào dấu chấm (sát Space).
- Hiện trạng v1.0.15: `?123 1,25 · VI 1 · 🎤 1 · Space 4 · . 1 · ↵ 1,75` (đơn vị = 1/10 ngang).
- Thiết kế chốt:
  - Trang chữ: `?123 1,1 · 🎤 1 · Space 5,5 · . 0,9 · ↵ 1,5` → Space rộng thêm ~37%, ?123 và Enter nhỏ lại.
  - Phím "." nhìn hẹp, nép sát bên phải (khe rộng giữa Space và "." như khe ⇧–Z) + vùng chạm của Space lấn sang nửa khe đó → chạm lệch về phía chấm vẫn ra dấu cách.
  - Trang 123 / #+=: `ABC 1,1 · 🎤 1 · Space 5,5 · . 0,9 · ↵ 1,5` (bỏ "," ở hàng dưới vì hàng 4 đã có) → 🎤, Space, ".", Enter đứng đúng chỗ ở cả 3 trang.
  - Đổi VI/EN khi không còn phím: **giữ lâu phím ?123** (rung nhẹ) hoặc công tắc "Gõ tiếng Việt" trong app GoTat. Đang EN thì góc phím ?123 có chữ nhỏ "EN" màu xám để biết.
- 06:51 Boss: phím "?123" đổi nhãn thành "#" (gọn). Giữ lâu "#" = đổi VI/EN; đang EN thì góc phím "#" có chữ nhỏ "EN". Phím ở trang ký hiệu vẫn "ABC" / "123" / "#+=".
- 06:51 Boss: "sửa file".

## 16. Hàng dưới mất cân đối chỗ dấu chấm — trình bày lại cho đều (16/12 06:55) — ✅ ĐÃ SỬA 16/12 07:05 (v1.0.17, bản kiểu iPhone)
- Lỗi v1.0.16: "." nhìn hẹp 0,7 nép phải → khe trái to, khe phải nhỏ, lệch so với các hàng trên.
- Thiết kế chốt: hàng dưới **thẳng cột với hàng ⇧ z…m ⌫** ngay trên:
  - `# 1,5 (dưới ⇧) · 🎤 1 (dưới z) · Space 5 (dưới x…n) · . 1 (dưới m) · ↵ 1,5 (dưới ⌫)`
  - # và ↵ nhìn đúng cỡ ⇧ / ⌫ (hẹp 1,165, sát mép ngoài) → hai mép trái phải đối xứng; 🎤 và "." cỡ y phím chữ; mọi khe khác đều nhau.
  - Chống bấm lộn dấu chấm bằng vùng chạm vô hình: ranh giới Space | "." dời vào trong phím chấm 1/3 → chạm mép trái dấu chấm vẫn ra dấu cách.
  - Áp y hệt cho trang 123 / #+= (ABC thay #).
- 06:58 Boss: khúc dưới trình bày giống iPhone (rất dễ bấm). **Thiết kế chốt thay bản trên:**
  - hàng dưới cả 3 trang = iPhone: `# (ABC) 1,25 · 🎤 1,25 (chỗ 😀) · Space 5 · ↵ 2,5`, khe đều.
  - **bỏ phím "."** (iPhone không có) → hết bấm lộn; thêm như iPhone: **chạm Space 2 lần nhanh (< 0,5s) sau chữ = ". "** + viết hoa chữ sau; "." vẫn có ở trang # (hàng 4).
  - giữ lâu # = đổi Việt/Anh (như #15).
- 06:59 Boss: "sửa file" → làm bản kiểu iPhone.

## 17. Phân bổ toàn bộ ký hiệu lại như iPhone (16/12 15:13) — ✅ ĐÃ SỬA 16/12 15:17 (v1.0.18)
- Hiện trạng v1.0.17: trang 123 = 1–0 · `- / : ; ( ) ₫ & @ "` · `[ ] { } # % ^ * + =` · `#+= . , ? ! ' ⌫`; trang #+= = 1–0 · `_ \ | ~ < > $ ¥ € •` · `£ ° × ÷ ± ≈ ≠ ≤ ≥ …` (xanh) · `123 . , ? ! ' ⌫`. → `[ ] { } # % ^ * + =` đang nằm sai trang so với iPhone.
- Thiết kế chốt (đúng thứ tự iPhone, giữ 5 hàng để khỏi giật, hàng số trên cùng đứng yên):
  - Trang 123: `1–0` · `- / : ; ( ) ₫ & @ "` · **`£ ° × ÷ ± ≈ ≠ ≤ ≥ …` (xanh, riêng TCX)** · `#+= . , ? ! ' ⌫` · `ABC 🎤 Space ↵`
  - Trang #+=: `1–0` · `[ ] { } # % ^ * + =` · `_ \ | ~ < > $ ¥ € •` · `123 . , ? ! ' ⌫` · `ABC 🎤 Space ↵`
  - Trang #+= giống hệt iPhone (thêm hàng số trên cùng); trang 123 giống iPhone + chen hàng phép tính xanh vào chỗ trống.
  - Giữ dấu nháy thẳng `" '` (iPhone cong ″ ′) cho dán web/Excel không lỗi.
- 15:15 Boss: "sửa file".

## 18. Hàng xanh đôn lên ngay dưới hàng số (16/12 15:19) — ✅ ĐÃ SỬA 16/12 15:25 (v1.0.19)
- Trang 123 mới: `1–0` · **`£ ° × ÷ ± ≈ ≠ ≤ ≥ …` (xanh)** · `- / : ; ( ) ₫ & @ "` · `#+= . , ? ! ' ⌫` · `ABC 🎤 Space ↵`. Trang #+= giữ nguyên.

## 19. Âm thanh nhỏ khi bắt đầu micro (16/12 15:20) — ✅ ĐÃ SỬA 16/12 15:25 (v1.0.19)
- Lưu ý hiện trạng: lúc bật micro GoTat câm loa (nhạc, hệ thống, thông báo) để giấu tiếng bíp của Google (#v1.0.5) → âm của GoTat phải phát **trước** khi câm.
- Thiết kế chốt: tiếng "tách" nhẹ 2 nốt đi lên (~90ms, êm, âm lượng ~30%, tự tạo trong app, không lấy âm Google) phát ngay khi chạm 🎤, cùng lúc rung; ~120ms sau mới câm loa + bắt đầu nghe → không lẫn bíp Google, không thu nhầm tiếng của chính nó.
- Máy đang để chế độ im lặng / rung → không phát (chỉ rung).
- Chỉ lúc bắt đầu; lúc tắt micro giữ rung như cũ.
- 15:20 Boss: "sửa file" → #18 + #19.

## 20. Ô nhập mã OTP → bàn phím số kiểu điện thoại (16/12 21:38) — ✅ ĐÃ SỬA 16/12 21:45 (v1.0.20)
- Hiện trạng: ô số / điện thoại (TYPE_CLASS_NUMBER, TYPE_CLASS_PHONE) mở trang 123 (có cả ký hiệu, số nhỏ). Ô OTP dạng chữ (web, vài app) vẫn mở bàn phím chữ.
- Thiết kế chốt: trang mới **bàn phím số**, cao bằng bàn phím thường (khỏi giật), 4 hàng phím to:
  ```
  [  1  ][  2  ][  3  ][ ⌫ ]
  [  4  ][  5  ][  6  ][ ␣ ]
  [  7  ][  8  ][  9  ][   ]
  [ ABC ][  0  ][ ./+ ][ ↵ ]   (↵ cao 2 hàng)
  ```
  - cột số rộng 2,6 · cột phải 2,2; số to 28dp; ⌫ giữ = xoá liên tục; ↵ xanh (Xong / Tiếp / Gửi theo ô).
  - phím thứ 3 hàng cuối: ô điện thoại = `+`, ô số thập phân = `.`, ô OTP / PIN = để trống (không bấm).
  - ABC → bàn phím chữ (khi cần gõ chữ); bàn phím đóng / ô mới → tự chọn lại.
- Tự bật khi: ô số, ô điện thoại, ô PIN số (NUMBER_PASSWORD), **và** ô chữ mà gợi ý / nhãn ô có "OTP", "mã xác nhận", "mã xác thực", "mã OTP", "code", "PIN", "verification". Ô mật khẩu chữ thường giữ bàn phím chữ.
- Ô OTP trên web không ghi rõ gì thì chưa nhận ra được → bấm # vẫn ra trang 123 như cũ.
- 21:38 Boss: "sửa file". Bỏ từ khoá "code" chung chung (dính "mã khuyến mãi / promo code" có chữ) — chỉ nhận OTP, mã xác nhận/thực/minh, verification, PIN, passcode, one-time.

## 21. Đem các sửa lỗi gõ của GoTat Mac (27/12) sang Android (30/12 02:58) — ✅ ĐÃ SỬA 30/12 03:10 (v1.0.21)
- Dò trên Mac (~/GoTat/GoTat_MaNguon, README 27/12 + so với ~/GoTat/truoc_2712, truoc_2712_2): chỉ KeyMonitor.swift + TelexEngine.swift đổi phần gõ; Log/AppDelegate (20/12, ghi app chặn nhập bảo mật) là riêng macOS, không cần cho Android.
- 5 thay đổi Mac, Android (BoGo.java / TelexEngine.java) còn thiếu cả 5:
  1. **Nhớ tới 50 từ** đã chốt bằng 1 dấu cách (Android hiện chỉ nhớ 1 từ `tuCu`) → xoá lùi qua nhiều từ, tới từ nào bỏ dấu tiếp từ đó.
  2. **Quên từ cũ** sau Enter, Tab hoặc 2 dấu cách liền (Android: chạm Space 2 lần = ". " cũng quên).
  3. **Sau mỗi ⌫, khopLai()**: đặt lại phím/khoá theo đúng chữ còn trên màn hình, không giữ khoá cũ (Android hiện: thử 2 cách, không khớp là khoá luôn cả từ → xoá rồi gõ lại không bỏ dấu được).
  4. **Xoá dấu câu / số** → chữ đứng ngay trước nó lại thành từ đang gõ (`anh,` ⌫ `s` → `ánh`).
  5. **TelexEngine.rawTheoChu** (chữ → phím cần gõ, chấp nhận lệch chỗ dấu thanh kiểu `goỉ`, `mié`, coi `uơ` = `ươ`, chữ có phím dấu để nguyên như `tes`, `boo`, `thuw` → gõ đúp phím đó) + `tachThanh`.
- Luật Telex khi gõ thẳng không đổi. Kiểm tra: chạy lại 27 ca cũ + thêm ca xoá: `vieejt nam ⌫⌫⌫⌫ ⌫ s` (lùi về từ trước), `anh, ⌫ s → ánh`, `goir ⌫ … `, `tes ⌫`, 2 dấu cách rồi ⌫ không lấy lại từ.
- 03:00 Boss: "sửa file". Thử lõi 29/29 (thu/Thu.java: 19 ca cũ + 10 ca xoá mới). Riêng Android: lấy lại từ cũ chỉ khi chữ ngay trước con trỏ vẫn đúng là từ đó + dấu cách (con trỏ đã chạy chỗ khác thì quên).
