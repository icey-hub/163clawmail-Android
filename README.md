# 163ClawMail Android

[中文](#中文) | [English](#english)

ClawEmail 邮箱客户端 Android 版，使用 Kotlin 和 Jetpack Compose 构建，直接连接 `claw.163.com` API。

An Android client for ClawEmail, built with Kotlin and Jetpack Compose and connected directly to the `claw.163.com` API.

## 中文

### 下载

前往 [GitHub Releases](https://github.com/icey-hub/163clawmail-Android/releases) 下载最新 APK。

### 功能

- 浏览邮箱与文件夹
- 查看、搜索、删除和移动邮件
- 标记邮件已读或未读
- 编写并发送邮件
- 创建、切换和删除子邮箱

### 使用

1. 从 Releases 下载并安装 APK。
2. 打开应用，进入“设置”。
3. 输入在 `claw.163.com` 控制台获取的 API Key。
4. 保存配置，应用会自动加载邮箱和邮件。

API Key 保存在应用的本地私有存储中。应用已关闭系统备份和明文网络流量。

### 技术栈

- Kotlin 2.0
- Jetpack Compose + Material 3
- Retrofit + OkHttp + Moshi
- MVVM + ViewModel + StateFlow
- minSdk 26 / targetSdk 34

### 本地构建

环境要求：JDK 17、Android SDK 34。

Windows：

```powershell
.\gradlew.bat assembleDebug
```

Linux / macOS：

```bash
./gradlew assembleDebug
```

生成的 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。

### 项目结构

```text
app/src/main/java/com/clawemail/app/
├── MainActivity.kt
├── api/                  # ClawEmail API 与认证
├── model/                # 邮件、文件夹和邮箱模型
├── viewmodel/            # 界面状态与业务操作
└── ui/
    ├── components/       # 邮件、文件夹和邮箱组件
    ├── screens/          # 列表、详情、写信与设置页面
    └── theme/            # Compose 主题
```

### API

应用通过以下接口完成认证和邮件操作：

```text
API Key -> /claw-api-gateway/open/v1/mail/auth/token
JWT     -> /claw-api-gateway/api/coremail/proxy
```

---

## English

### Download

Download the latest APK from [GitHub Releases](https://github.com/icey-hub/163clawmail-Android/releases).

### Features

- Browse mailboxes and folders
- View, search, delete, and move messages
- Mark messages as read or unread
- Compose and send messages
- Create, switch, and delete sub-mailboxes

### Usage

1. Download and install the APK from Releases.
2. Open the app and go to Settings.
3. Enter the API Key from the `claw.163.com` console.
4. Save the configuration to load mailboxes and messages.

The API Key is stored in the app's private local storage. System backup and cleartext network traffic are disabled.

### Tech Stack

- Kotlin 2.0
- Jetpack Compose + Material 3
- Retrofit + OkHttp + Moshi
- MVVM + ViewModel + StateFlow
- minSdk 26 / targetSdk 34

### Local Build

Requirements: JDK 17 and Android SDK 34.

Windows:

```powershell
.\gradlew.bat assembleDebug
```

Linux / macOS:

```bash
./gradlew assembleDebug
```

The generated APK is located at `app/build/outputs/apk/debug/app-debug.apk`.

### Project Structure

```text
app/src/main/java/com/clawemail/app/
├── MainActivity.kt
├── api/                  # ClawEmail API and authentication
├── model/                # Message, folder, and mailbox models
├── viewmodel/            # UI state and business operations
└── ui/
    ├── components/       # Message, folder, and mailbox components
    ├── screens/          # List, detail, compose, and settings screens
    └── theme/            # Compose theme
```

### API

The app uses the following endpoints for authentication and mail operations:

```text
API Key -> /claw-api-gateway/open/v1/mail/auth/token
JWT     -> /claw-api-gateway/api/coremail/proxy
```
