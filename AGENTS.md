# AI Usage Widget
Android 26+, target 35. Kotlin, Compose Material 3 và Glance. Không backend.

- Main.kt quản lý WebView, cài đặt JSON theo appWidgetId và mẫu. Widget.kt vẽ Bitmap chung với màn xem trước và khai báo bốn receiver.
- Provider.kt chỉ gửi sessionKey tới https://claude.ai/api/organizations và /api/organizations/{uuid}/usage. Chọn tổ chức đầu tiên. Cookie ChatGPT chỉ dùng cho https://chatgpt.com/api/auth/session, bearer tạm thời dùng cho /backend-api/wham/usage trên cùng host. Không ghi log phiên, không dùng Claude Code OAuth. Endpoint nội bộ có thể đổi.
- Core.kt xử lý dữ liệu, ngưỡng, nhịp và Retry-After. Live.kt chạy dataSync khi bật theo dõi, nhận mở khóa và dùng WorkManager dự phòng. Android có thể giới hạn thời gian chạy nền.
- Cài JDK 17 và SDK 35. Chạy ./gradlew testDebugUnitTest assembleRelease. Để ký, đặt .secrets/release.jks và ba biến ANDROID_KEY_ALIAS, ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_PASSWORD như workflow. CI giải mã ANDROID_KEYSTORE_BASE64 và dùng số lần chạy làm versionCode.
- Chụp thử bằng ./gradlew -Pscreens testDebugUnitTest --tests vn.stan.usage.ShotTest. PNG lưu trong docs/screenshots.
- Trên máy khởi tạo dùng $env:GIT_DIR="$pwd\.secrets\repository" và $env:GIT_WORK_TREE="$pwd" trước khi chạy Git. Sau gh auth login, chạy .\publish.ps1 một lần để tạo repo công khai, cài deploy key, secrets và push. Các lần tiếp theo dùng git -c 'core.sshCommand=ssh -i .secrets/deploy -o IdentitiesOnly=yes' push origin main.
- Không commit .secrets, cookie, token, mật khẩu hay dữ liệu người dùng. Chỉ chụp với dữ liệu giả.
