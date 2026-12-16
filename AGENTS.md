# AI Usage Widget
Android 26+, target 35. Kotlin, Compose Material 3 và Glance. Không backend.

- Main.kt quản lý WebView, cài đặt JSON theo appWidgetId và mẫu. Widget.kt vẽ Bitmap chung với màn xem trước và khai báo bốn receiver.
- Provider.kt chỉ gửi sessionKey tới https://claude.ai/api/organizations và /api/organizations/{uuid}/usage. Chọn tổ chức đầu tiên. Cookie ChatGPT chỉ dùng cho https://chatgpt.com/api/auth/session, bearer tạm thời dùng cho /backend-api/wham/usage trên cùng host. Không ghi log phiên, không dùng Claude Code OAuth. Endpoint nội bộ có thể đổi.
- Core.kt xử lý dữ liệu, ngưỡng, nhịp và Retry-After. Live.kt chạy dataSync khi bật theo dõi, nhận mở khóa và dùng WorkManager dự phòng. Android có thể giới hạn thời gian chạy nền.
- CI chạy ./gradlew assembleDebug testDebugUnitTest với JDK 17 và SDK 35. Khi dist/ thay đổi trên main và build đạt, job release dùng GITHUB_TOKEN cập nhật android-latest với APK đã ký và version.json.
- Chụp thử bằng ./gradlew -Pscreens testDebugUnitTest --tests vn.stan.usage.ShotTest. PNG lưu trong docs/screenshots.
- Trên Stan PC, commit mã nguồn trước. Chạy .\publish.ps1 từ main để tăng versionCode theo dist/version.json, kiểm thử, ký bằng .secrets/release.jks cũ, xác minh chữ ký, ghi dist/, commit hai tệp và push origin (git@github.com:anbeoxxx/ai-usage-widget.git). Dùng -BuildOnly nếu chỉ cần chuẩn bị dist/. Giữ nguyên keystore và sao lưu an toàn.
- Script dùng JDK 17, SDK, password, deploy và hosts trong .secrets. hosts chứa khóa máy chủ GitHub đã đối chiếu API meta. Nếu push lỗi, thử lại commit hiện tại bằng PowerShell.

```powershell
$env:GIT_DIR=".secrets/repository"
$env:GIT_WORK_TREE="$pwd"
git -c 'core.sshCommand=ssh -i .secrets/deploy -o IdentitiesOnly=yes -o BatchMode=yes -o UserKnownHostsFile=.secrets/hosts -o ConnectTimeout=12' push origin main
```
- Không commit .secrets, cookie, token, mật khẩu hay dữ liệu người dùng. Chỉ chụp với dữ liệu giả.