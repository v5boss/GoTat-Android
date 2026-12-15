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
