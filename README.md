# VODKA-ANDROID

Nghiên cứu Xbox Runtime native cho Android (ARM64). Nhánh Android độc lập, dựa trên mã nguồn [VODKA](https://github.com/skuza-oss/vodka) của skuza.

**Trạng thái hiện tại:** Giai đoạn 1 (audit) làm một phần. Giai đoạn 2–3 (nền tảng Android và dò phần cứng) đã viết mã và **build thành công trên GitHub Actions** (biên dịch, unit test, APK debug), nhưng **chưa được chạy trên máy thật**: xem [mục 5](#5-build-và-kiểm-chứng). Ứng dụng hiện chỉ đo và báo cáo phần cứng. Nó **không chạy được game nào** và không có bất kỳ tuyên bố tương thích game nào, vì chưa có kiểm thử thực tế.

## Mục lục

1. [Tính năng của VODKA (bản Windows gốc)](#1-tính-năng-của-vodka-bản-windows-gốc)
2. [Tính năng của VODKA-ANDROID](#2-tính-năng-của-vodka-android-dự-kiến-và-hiện-trạng)
3. [Kết quả audit giai đoạn 1](#3-kết-quả-audit-giai-đoạn-1)
4. [Lộ trình](#4-lộ-trình)
5. [Build và kiểm chứng](#5-build-và-kiểm-chứng)
6. [Bản quyền và an toàn](#6-bản-quyền-và-an-toàn)
7. [Nguồn tham khảo](#7-nguồn-tham-khảo)

---

## 1. Tính năng của VODKA (bản Windows gốc)

Danh sách này được dịch sang tiếng Việt từ ảnh chụp giao diện launcher (v0.5.5 và v0.7.0) và CHANGELOG công khai của VODKA (đến v0.7.6). Đây là tính năng của **bản Windows gốc**, không phải của bản Android. Bản dịch là sơ bộ, từng tính năng chưa được kiểm chứng lại.

VODKA là lớp tương thích D3D12 cho Xbox Series trên Windows, kèm launcher desktop. Nó không mô phỏng phần cứng console: game chạy native trên CPU x86-64, các lời gọi hệ thống được HLE, lệnh GPU và shader của console được dịch sang Direct3D 12.

### 1.1 Thanh điều hướng launcher

| Tên gốc | Tiếng Việt | Chức năng |
| --- | --- | --- |
| Play | Chơi | Màn hình chính, cài đặt nhanh, nút chạy game |
| PC Setup | Thiết lập PC | Kiểm tra máy, thư mục game, pagefile, gói shader |
| Settings | Cài đặt | Toàn bộ cài đặt đồ họa, điều khiển, đường dẫn |
| Mods | Mod | Quản lý mod native, plugin và script |
| Runtimes | Thư viện chạy | Tải và xác minh runtime (DLSS, FSR, XeSS...) |
| Console | Bảng điều khiển | Xem log chạy |
| Join Fluxer | Tham gia Fluxer | Liên kết cộng đồng VODKA |
| Support VODKA | Ủng hộ VODKA | Liên kết Ko-fi |
| Check updates | Kiểm tra cập nhật | Cập nhật launcher và runtime |

Thanh dưới cùng hiện trạng thái ("Sẵn sàng chơi"), nút **Chuẩn bị Shader** (Prepare Shaders) và nút **Chơi** (Play). Mọi thay đổi trong cài đặt nhanh được **lưu tự động**.

Bản launcher cũ (v0.5.5) có các mục: Trang chủ, Đồ họa & DLSS 5, Điều khiển & FOV, Mods & Save, Hệ thống & GPU. Trang chủ có các nút **Dựng Shader** và **Tự nhận cấu hình**, cùng bốn ô bấm nhanh: card đồ họa, Auto FG / MFG một chạm, DLSS 5 Neural, Mods & Cache.

### 1.2 Cài đặt nhanh (Quick Settings)

| Tên gốc | Tiếng Việt | Lựa chọn / mô tả |
| --- | --- | --- |
| Console profile | Cấu hình console | **Series S**: dùng ít VRAM hơn. **Series X**: nhiều chi tiết hơn |
| Resolution | Độ phân giải | Kích thước cửa sổ game. Mặc định 1920×1080 (Series S) |
| Upscaler | Nâng độ phân giải | Auto, Game Default (TAAU), DLSS, FSR, XeSS. Chế độ Quality (ví dụ 1280×720 nội bộ) |
| Frame generation | Tạo khung hình | Tắt, 2×, 3×, 4×. Bộ tạo: Auto, DLSS, FSR, XeSS |
| FPS cap | Giới hạn FPS | Auto, 20, 30, 40, 60 |
| MFG-Unlocker | Mở khóa MFG | Mở khóa DLSS Frame Generation cho RTX 20/30/40 |
| All settings | Tất cả cài đặt | Mở trang cài đặt đầy đủ |

Dòng trạng thái cho biết GPU và VRAM, thư mục game đang dùng, và số runtime đã xác minh (ví dụ "5/5 runtime đã xác minh").

### 1.3 Đồ họa và hiệu năng

- **Nâng độ phân giải:** DLSS (Super Resolution, Ray Reconstruction, DLAA), FSR, XeSS 3.0.2, hoặc bộ TAAU mặc định của game. Có các mức như Quality và Performance.
- **Tạo khung hình 2×/3×/4×:** DLSS, FSR, XeSS. XeSS Frame Generation chỉ đến 2× trên card NVIDIA/AMD, 3×/4× cần Intel Arc.
- **Reflex 2 Frame Warp** (thử nghiệm, tắt mặc định): dự đoán camera, ghép với DLSS Frame Generation, chỉnh được tầm warp (1.0°–4.0°).
- **DLSS 5 Neural Rendering** (thử nghiệm, tắt mặc định): tốn thêm FPS và VRAM.
- **Ray tracing phần cứng.**
- **HDR:** độ sáng đỉnh (400–4000 nit), mức đen, độ sáng, độ sáng HUD (80–500 nit).
- **Độ phân giải đặc biệt:** 16:10 và ultrawide (ví dụ 3440×1440, 5120×2160), tự áp dụng bản vá ultrawide.
- **Hiển thị:** VSync, cho phép tearing, giới hạn FPS.
- **Thế giới:** thanh trượt tầm nhìn xa, mật độ đám đông, mật độ giao thông. Chỉnh FOV góc nhìn thứ nhất.
- **Giảm giật và rút ngắn khởi động:** Warm Pipeline Manifest (khởi động lại khoảng 10 giây khi đã có cache), cache shader và pipeline, Chuẩn bị Shader ba chế độ (Full / Balanced / Fast), ẩn banner "đang biên dịch pipeline", ngân sách cache texture, streaming texture, DirectStorage.
- **Hướng dẫn VRAM:** ước lượng mức vừa VRAM, nhãn "Experimental" / "Heavy VRAM" trên từng tùy chọn, nút **Trim to fit** một chạm kèm Hoàn tác.
- **Cảnh báo hiệu năng tự động** (Perf Alerts, Auto / Luôn bật / Tắt) và dòng **Limiter** cho biết đang nghẽn ở FPS cap, GPU, CPU, VRAM/RAM hay đang biên dịch shader.
- **Overlay trong game:** F9 xem hiệu năng, F10 mở cài đặt trực tiếp (Picture, HDR & FX), F11 tắt cảnh báo.
- **GPU hỗ trợ:** NVIDIA RTX là mục tiêu chính. Radeon (RDNA) ở mức thử nghiệm. Linux qua Proton hoặc Wine ở mức thử nghiệm.

### 1.4 Điều khiển

- Bàn phím, chuột và tay cầm. Cài đặt phím riêng, kiểm tra phím trùng.
- **DualSense:** trigger thích ứng và rung haptic. Chọn nguồn đầu vào PlayStation: Auto, Native hoặc SDL.
- Mô phỏng LT/RT bằng bàn phím, chỉnh độc lập.
- Camera chuột mượt hơn nhờ luồng raw input riêng.
- Phím tắt tay cầm (View + Menu) mở menu F10.
- Chỉnh độ rung và cường độ haptic, nhả phím tự động khi mất focus.

### 1.5 Mod và Save

- Quản lý mod native, plugin và script ASI. Kiểm tra xung đột thư mục, tắt từng mod riêng.
- Nhập save kèm xem trước slot, tự sao lưu trước khi nhập, khôi phục từ bản sao lưu.
- Ghi save ở luồng nền để game không giật. Chỉ báo thành công khi file đã ghi xong.

### 1.6 Hệ thống, PC Setup và Runtime

- **Kiểm tra PC:** file thực thi của game, thư mục game, pagefile trên nhiều ổ, nút sửa pagefile.
- **Gói shader:** kiểm tra toàn vẹn bằng SHA-256, phát hiện và xóa shader lạ chỉ một chạm.
- **Get Runtimes (tải runtime):** cài một chạm DLSS, FSR, XeSS, Reflex 2 Frame Warp và các runtime khác. Mỗi file được xác minh SHA-256.
- **Cập nhật:** launcher ghi đủ file rồi mới thay, tự khôi phục nếu lỗi. Có thể **quay về bản ổn định trước** trong mục Game & Paths.
- **Chẩn đoán:** lọc log, hướng dẫn khắc phục ngay trên trang Chơi sau khi crash, báo cáo đã ẩn thông tin riêng, gợi ý khi đoán nguyên nhân (ví dụ lỗi đọc file nén lặp lại).

### 1.7 Launcher

- Giao diện **13 ngôn ngữ**, trong đó có tiếng Ả Rập bố cục phải sang trái. Chọn riêng ngôn ngữ launcher và ngôn ngữ game.
- Thiết lập lần đầu có hướng dẫn: kiểm tra thư mục, nhập save, chuẩn bị shader.
- Tìm kiếm trong Cài đặt, tự thu nhỏ launcher khi đang chơi, nhớ vị trí cửa sổ, tạo shortcut Quick Play trên desktop.

---

## 2. Tính năng của VODKA-ANDROID (dự kiến và hiện trạng)

Mục này là **kế hoạch ban đầu**. Cột trạng thái cho biết phần nào đã có mã. "Đã build trên CI" nghĩa là GitHub Actions biên dịch được và test qua, **chưa** có nghĩa là đã chạy đúng trên điện thoại. Ứng dụng không hiển thị nút hay tính năng giả: màn hình chưa triển khai nói rõ là chưa triển khai.

### 2.1 Ứng dụng Android (Kotlin, Jetpack Compose, NDK, Rust, JNI, CMake)

| # | Màn hình | Tên gốc | Trạng thái |
| --- | --- | --- | --- |
| 1 | Trang chủ | Home Dashboard | Đã build trên CI, chưa chạy trên máy thật |
| 2 | Thông tin thiết bị | Device Information | Đã build trên CI, chưa chạy trên máy thật |
| 3 | Dò GPU | GPU Detector | Đã build trên CI, chưa chạy trên máy thật |
| 4 | Kiểm tra Vulkan | Vulkan Inspector | Đã build trên CI, chưa chạy trên máy thật |
| 5 | Bộ dịch CPU | CPU Translator | Chỉ có màn hình thông tin; bộ dịch **chưa triển khai** |
| 6 | Quản lý Runtime | Runtime Manager | Chỉ có màn hình trạng thái; runtime **chưa triển khai** |
| 7 | Trung tâm tương thích | Compatibility Center | Đã build trên CI, chưa chạy trên máy thật (phân loại phần cứng, không có kết quả game) |
| 8 | Thư viện game | Game Library | Đã build trên CI, chưa chạy trên máy thật (chỉ ghi nhớ thư mục bạn chọn, không nhận diện game) |
| 9 | Giám sát hiệu năng | Performance Monitor | Đã build trên CI, chưa chạy trên máy thật (số đo hệ thống, không phải benchmark game) |
| 10 | Cài đặt | Settings | Đã build trên CI, chưa chạy trên máy thật |
| 11 | Kiểm tra khả thi | Feasibility Check | Đã build trên CI, chưa chạy trên máy thật (công cụ đo bổ sung ngoài 10 màn hình ban đầu, xem 2.5) |

Phong cách: giao diện tối, hiện đại, có biểu đồ hiệu năng và trạng thái hoạt động rõ ràng.

### 2.2 Bộ dò phần cứng (xuất báo cáo JSON) — đã build trên CI, chưa chạy trên máy thật

- **CPU:** kiến trúc, ABI, số nhân, tính năng CPU, tần số (nếu truy xuất được), hỗ trợ 64-bit.
- **RAM:** tổng RAM, RAM khả dụng, memory class của ứng dụng, ngân sách bộ nhớ cho runtime.
- **GPU:** tên GPU, Vendor ID, Device ID, phiên bản driver, phiên bản Vulkan, extension và feature được hỗ trợ, queue đồ họa, memory heap, kích thước ảnh tối đa.
- **Nhiệt:** trạng thái nhiệt, headroom nhiệt (nếu hệ thống hỗ trợ), dấu hiệu giảm xung CPU/GPU.

Không đánh giá khả năng chạy game chỉ dựa trên tên GPU, dung lượng RAM hay phiên bản Vulkan.

### 2.3 Phân loại thiết bị — đã build trên CI, chưa chạy trên máy thật

Ba hạng: **Cấu hình thấp** (Low-End), **Tầm trung** (Mid-Range), **Cao cấp** (High-End). Tiêu chí: CPU, GPU, RAM, Vulkan, độ ổn định driver, ngân sách bộ nhớ, hiệu năng nhiệt, hiệu năng bền vững.

Bốn trạng thái xác minh, tách bạch nhau:

1. Thiết bị đạt yêu cầu chạy ứng dụng.
2. Thiết bị có thể chạy runtime thử nghiệm.
3. Thiết bị đã vượt qua bài kiểm thử game.
4. Thiết bị chưa được kiểm chứng.

Không đưa ra FPS dự đoán khi chưa có benchmark đáng tin cậy.

Hiện trạng trong mã: bộ phân loại lấy mức **thấp nhất** trong các tiêu chí đã đo (CPU, GPU, RAM, Vulkan, ngân sách bộ nhớ). Độ ổn định driver, nhiệt và hiệu năng bền vững luôn là "Chưa đo", vì cần chạy tải thật. Tên GPU không bao giờ nâng mức đánh giá. Chỉ hai trạng thái xác minh đạt được hiện nay: "Chưa xác minh" và "Đạt yêu cầu của ứng dụng". Hai trạng thái còn lại cần runtime và kiểm thử game, chưa tồn tại. Các ngưỡng (RAM, nhân CPU, bộ nhớ GPU) là giá trị nghiên cứu **chưa hiệu chỉnh** bằng thử nghiệm.

### 2.4 Các module lõi (nghiên cứu)

| Module | Nội dung nghiên cứu |
| --- | --- |
| Bộ dịch CPU | Giải mã x86-64, sinh mã ARM64, dịch nhị phân động (DBT), ánh xạ thanh ghi, dịch truy cập bộ nhớ, xử lý ngoại lệ, đồng bộ luồng, tương thích SIMD, bộ nhớ đệm JIT |
| Tương thích runtime Xbox | Nạp PE32+, ánh xạ file thực thi, phân giải import DLL, tương thích API Xbox, mô phỏng API kernel, quản lý bộ nhớ, hệ thống file, luồng, đồng bộ, đầu vào, âm thanh |
| Backend GPU | Lớp chuyển đổi D3D12 sang Vulkan: dịch lệnh, tài nguyên, descriptor heap, trạng thái pipeline, shader, đồng bộ, định dạng texture, render target, ngân sách bộ nhớ GPU |
| Quản lý bộ nhớ Android | Bộ nhớ ảo, memory mapping, bảo vệ trang, shared memory, cấp phát buffer GPU, ngân sách bộ nhớ, cache, xử lý thiếu RAM, giám sát áp lực bộ nhớ |
| Âm thanh | AAudio hoặc AudioTrack, quản lý buffer, đổi sample rate, đồng bộ âm thanh |
| Đầu vào | Màn hình cảm ứng, tay cầm Bluetooth/USB, ánh xạ gamepad, bàn phím, chuột |

Vulkan không thay thế trực tiếp D3D12, nên backend GPU phải là một lớp chuyển đổi tương thích có kiểm soát. Điện thoại cũng không có VRAM riêng như PC.

Với mỗi API của runtime Xbox, tình trạng được phân thành: đã triển khai, đang nghiên cứu, chưa hỗ trợ, cần kiểm thử.

### 2.5 Kiểm tra khả thi — đã build trên CI, chưa chạy trên máy thật

Màn hình này (Trang chủ, ô "Kiểm tra khả thi", hoặc nút trong màn Bộ dịch CPU) chạy các phép đo thật trên máy khi bạn bấm "Chạy kiểm tra". Không tự chạy.

| Phép kiểm | Cách đo | Đạt khi |
| --- | --- | --- |
| Bộ nhớ thực thi được | Cấp vùng nhớ ghi được, ghi hai lệnh ARM64 (`mov w0, #42`, `ret`), đổi sang đọc+chạy, gọi thử; cũng thử cấp thẳng vùng RWX | Hàm chạy và trả về 42. Bộ dịch động cần khả năng này |
| Không gian địa chỉ | Đặt chỗ các vùng 1–256 GiB không cấp RAM thật, báo vùng lớn nhất thành công, kèm giới hạn `RLIMIT_AS` | Vùng lớn nhất từ 32 GiB trở lên |
| RAM so với mốc tham chiếu | So tổng RAM với 18 GiB, đầu thấp của khoảng 18–22 GiB ghi trong changelog VODKA cho bản PC | Tổng RAM từ 18 GiB trở lên. Mốc này **chưa kiểm chứng** |

Màn hình còn đo băng thông `memcpy` và tốc độ vòng lặp số nguyên một nhân, chỉ để tham khảo, không dùng để chấm đạt hay trượt.

Kết luận gồm ba mức: **Bị chặn** (có phép kiểm trượt), **Chưa kết luận** (có phép kiểm không đo được) và **Không thấy yếu tố chặn** (cả ba đạt). Mức thứ ba **không** có nghĩa game chạy được: bộ dịch CPU, runtime Xbox, lớp D3D12 sang Vulkan và độ ổn định driver, nhiệt, hiệu năng kéo dài đều chưa được đo. Kết quả lưu và chia sẻ được dưới dạng JSON.

Lần đo được bảo vệ chống sập: cờ ghi trước khi gọi native, xóa sau khi xong. Nếu lần trước làm tiến trình chết, màn hình báo lỗi rõ thay vì tự chạy lại.

---

## 3. Kết quả audit giai đoạn 1

Audit dựa trên CHANGELOG của VODKA (v0.7.6) và `Cargo.toml` của larp (dòng mã mà VODKA fork ra), vì không clone được repo gốc lúc audit. Danh sách crate và mức tái dùng là **suy luận, chưa kiểm chứng trực tiếp** từ mã.

Các trở ngại lớn nhất, xếp theo mức chặn:

1. **RAM.** Changelog ghi nhận RAM resident đỉnh khoảng 18–22 GiB trong một lần chạy chẩn đoán sơ bộ trên PC. Điện thoại 8–16 GB phải chia cho cả hệ điều hành.
2. **CPU.** Game là x86-64 chạy native trên Windows, nên ARM64 cần dịch nhị phân. Tự viết DBT là việc nhiều năm. Cần đánh giá các giải pháp có sẵn (FEX-Emu, Box64) trước.
3. **GPU.** Phụ thuộc Enhanced Barriers, ray tracing, DirectStorage và khoảng 107 nghìn pipeline. Driver di động khó đáp ứng cả bộ này.
4. **Thành phần chỉ có trên NVIDIA** (Streamline, NGX/DLSS-G, Reflex, driver cache) không có trên Android. FSR có thể dùng.
5. **Mã chỉ có trên x86** (XMA FFT, sao chép bộ nhớ bằng AVX2) cần chuyển sang NEON hoặc bản portable.
6. **Bản quyền.** Bản fork phải giữ GPL-3.0-or-later. Dữ liệu thử nghiệm phải là dữ liệu bạn có quyền dùng.

Khả năng tái dùng (suy luận từ tên crate):

- Tái dùng được: `larp-pe`, `larp-loader`, `larp-core`, `larp-formats`.
- Phải viết lại lớp hệ điều hành: `larp-hle` (dùng nhiều Win32: SEH, VirtualQuery, WaitOnAddress, MMCSS).
- Giữ front-end, thêm back-end SPIR-V: `larp-shader`.
- Viết lại sang Vulkan: `larp-gpu`.
- Phụ thuộc DBT: `larp-game`.
- Thay thế bằng Jetpack Compose: launcher Tauri/WebView2.

---

## 4. Lộ trình

| Giai đoạn | Nội dung | Trạng thái |
| --- | --- | --- |
| 1 | Audit mã nguồn | Làm một phần (xem mục 3) |
| 2 | Nền tảng Android: project, Gradle, NDK/CMake, Rust, cầu JNI, APK ARM64 | Đã build trên CI (Kotlin, Compose, NDK/CMake, JNI), chưa chạy trên máy thật. Chưa có Rust |
| 3 | Dò phần cứng: CPU, RAM, GPU, Vulkan, nhiệt, báo cáo JSON | Đã build trên CI, **chưa chạy trên máy thật** |
| 4 | Nền tảng runtime: tái dùng mã Rust phù hợp, quản lý bộ nhớ, trừu tượng hóa loader, log và chẩn đoán | Chưa bắt đầu |
| 5 | Dịch CPU: decoder, backend ARM64, ánh xạ thanh ghi, JIT, unit test | Chưa bắt đầu |
| 6 | Tương thích Xbox: PE loader, import, HLE, luồng, bộ nhớ | Chưa bắt đầu |
| 7 | Backend Vulkan: tài nguyên, lệnh, shader, pipeline | Chưa bắt đầu |
| 8 | Tương thích game: bộ test, kiểm thử từng API, đánh giá hiệu năng | Chưa bắt đầu |
| 9 | Tối ưu: CPU, GPU, bộ nhớ, nhiệt, pin | Chưa bắt đầu |
| 10 | Phát hành: hoàn thiện UI, kiểm tra bảo mật, kiểm thử nhiều thiết bị, GitHub Release, tài liệu cài đặt | Chưa bắt đầu |

Sau giai đoạn 3 cần một **cổng khả thi** trước khi đầu tư giai đoạn 5–7. Hiện đã có công cụ đo (màn hình "Kiểm tra khả thi", mục 2.5): thử cấp bộ nhớ thực thi được, đặt chỗ không gian địa chỉ, so RAM với mốc tham chiếu. **Chưa có** phần thử dịch lệnh x86-64 sang ARM64 thật, vì bộ dịch thuộc giai đoạn 5 và chưa viết. Vì vậy cổng chưa thể kết luận "nên làm tiếp"; kết quả "không thấy chặn" của công cụ không phải lời hứa game chạy được.

---

## 5. Build và kiểm chứng

Lần chạy GitHub Actions thành công đầu tiên: [run 50169109829](https://github.com/temu838655-dev/Vodka-android/actions/runs/50169109829) (commit `5076e32`). Lần chạy mới nhất, gồm cả màn hình Kiểm tra khả thi: [run 50257565942](https://github.com/temu838655-dev/Vodka-android/actions/runs/50257565942) (commit `3a73b78`), thành công. Lần chạy trước đó (`a9818c4`) đỏ vì lỗi của workflow, không phải của mã: bước `setup-android` cài gói `tools` đã bị Google gỡ. Đã sửa.

| Hạng mục | Tình trạng |
| --- | --- |
| Biên dịch Kotlin (Compose) | Qua trên CI |
| Unit test (83 test) | Bước `testDebugUnitTest` qua trên CI, không có test lỗi |
| Biên dịch C++ native bằng NDK 27 và header Vulkan thật | Qua trên CI (`buildCMakeDebug[arm64-v8a]`) |
| Căn lề 16 KB của `libvodka_probe.so` | Qua trên CI: cả ba đoạn LOAD đều căn `0x4000` |
| APK debug | Build được và được tải lên mục Artifacts của run |
| Chuỗi tiếng Việt | 356 tên dùng trong mã khớp 356 tên trong `strings.xml` |
| Chạy trên máy thật | **Một phần.** Bản đầu đã được cài trên vivo V2111 (MT6765, 8 nhân Cortex-A53, 3,7 GiB RAM) và các màn Thiết bị, Trang chủ, Tương thích hiển thị được. Các sửa lỗi sau đó (nút bị cắt chữ, nhân in-order, trần ngân sách bộ nhớ) và màn Kiểm tra khả thi **chưa** được xem trên máy |
| Thử thực thi mã ARM64 (JIT) của màn Kiểm tra khả thi | **Chưa chạy trên thiết bị.** C++ biên dịch được cho arm64-v8a trên CI; phần logic đánh giá được unit test; thử JIT thật chỉ chạy được trên điện thoại ARM64 |
| Độ chính xác của số đo | **Chưa kiểm chứng.** Chưa đối chiếu với thông số thật của thiết bị |
| Các ngưỡng phân loại | Giá trị nghiên cứu tự đặt, **chưa hiệu chỉnh** bằng thử nghiệm |

CI qua chỉ chứng minh mã biên dịch được và test logic thuần qua. Nó không chứng minh ứng dụng mở được, hiển thị đúng hay đọc đúng phần cứng trên điện thoại. Việc kế tiếp là cài APK lên máy thật và xem báo cáo JSON.

Tải APK: tab **Actions** của repo, chọn lần chạy mới nhất, mục **Artifacts**, `vodka-android-debug`. Workflow `build.yml` chạy unit test, build APK debug, kiểm tra căn lề 16 KB rồi tải APK lên.

Build cục bộ: cần JDK 17, Android SDK (platform 35, build-tools 34.0.0), NDK `27.0.12077973` và CMake `3.22.1`.

```
gradle --no-daemon testDebugUnitTest
gradle --no-daemon assembleDebug
```

**Chưa có Gradle wrapper** (`gradlew`) trong repo. Chạy `gradle wrapper --gradle-version 8.10.2` một lần, hoặc mở project bằng Android Studio. CI dùng lệnh `gradle` trực tiếp nên không bị ảnh hưởng.

Các lựa chọn cần biết:

- Ứng dụng chỉ build cho **arm64-v8a**. Máy 32-bit hoặc x86 không được hỗ trợ.
- Toàn bộ chuỗi giao diện tiếng Việt nằm trong `res/values/strings.xml` mặc định (không dùng `values-vi`), để chuỗi luôn tồn tại.
- Ứng dụng **không xin quyền nào**, kể cả Internet. Báo cáo JSON không chứa số serial, IMEI hay mã quảng cáo.
- Thư viện native dò Vulkan chỉ nạp `libvulkan.so`, đọc thông số rồi hủy instance, không tạo thiết bị hay bề mặt vẽ. Nếu lần dò trước làm tiến trình chết trong driver, lần mở sau sẽ bỏ qua dò tự động và báo rõ (có nút "Dò lại Vulkan").
- Thư viện game: chỉ ghi nhớ thư mục do bạn chọn (Storage Access Framework). Nút gỡ chỉ bỏ khỏi danh sách, không xóa tệp. Không nhận diện game, không sao chép dữ liệu.

---

## 6. Bản quyền và an toàn

- Mã nguồn VODKA/larp theo giấy phép **GPL-3.0-or-later**, nên nhánh Android cũng phải giữ giấy phép này.
- Repo này **không chứa game, tài sản game hay firmware**, và sẽ không bao giờ chứa.
- Chỉ kiểm thử với dữ liệu game mà người dùng có quyền sử dụng.
- Không hướng dẫn vượt DRM hay phá cơ chế bảo vệ bản quyền.
- Không bịa kết quả benchmark. Không tuyên bố tương thích game khi chưa kiểm chứng.
- Đây là dự án nghiên cứu, không liên kết hay được chứng thực bởi Microsoft hoặc nhà phát hành game nào.

## 7. Nguồn tham khảo

- [VODKA (skuza-oss)](https://github.com/skuza-oss/vodka) và [CHANGELOG](https://raw.githubusercontent.com/skuza-oss/vodka/master/CHANGELOG.md)
- [larp (LarpCity)](https://github.com/larpcity/larp), nguồn gốc của VODKA
