# autopunchapp

## 简介

autopunchapp 是一款 Android 平台的自动打卡与签到应用，主要用于帮助用户自动完成上班打卡和百度贴吧签到功能。该应用支持定时自动打卡、手动打卡、考勤记录查询以及贴吧批量签到等核心功能。

## 功能特性

### 上班打卡
- **自动打卡**：支持设置晨间打卡和晚间打卡，自动完成考勤签到
- **手动打卡**：提供手动触发打卡功能，方便用户即时操作
- **补打卡**：支持晚间补打卡，灵活应对漏打卡情况
- **设备绑定**：自动处理设备绑定，确保打卡请求的合法性
- **考勤记录**：实时查询今日打卡记录，查看打卡时间和位置信息
- **模拟测试**：提供模拟打卡测试模式，方便调试

### 百度贴吧签到
- **批量签到**：自动为用户关注的所有贴吧一键签到
- **签到统计**：显示签到结果、奖励积分、等级等信息
- **手动触发**：支持手动执行全吧签到

### 验证码处理
- **百度 OCR**：集成百度文字识别 API，自动识别登录验证码
- **手动输入**：支持手动输入验证码作为备选方案

### 后台运行
- **前台服务**：以后台前台服务形式运行，确保打卡任务稳定执行
- **定时提醒**：基于 AlarmManager 实现精准定时
- **开机启动**：支持开机自启动，自动恢复打卡任务

## 软件架构

项目采用模块化架构，主要分为以下层次：

- **Activity 层**：负责 UI 交互，包括主界面、打卡设置、贴吧设置、验证码输入等
- **Fragment 层**：实现底部导航页面，打卡、贴吧签到、设置三个主要 tab
- **Service 层**：提供前台服务和定时提醒服务
- **业务服务层**：封装核心业务逻辑
  - `AuthService`：认证登录
  - `CheckInService`：打卡业务
  - `DeviceBindService`：设备绑定
  - `KeepAliveService`：保活服务
  - `RecordService`：考勤记录查询
  - `TiebaSignEngine`：贴吧签到引擎
- **网络层**：使用 OkHttp 统一处理 HTTP 请求
- **工具层**：提供加密、OCR、日志等通用功能

## 技术栈

- **语言**：Java
- **平台**：Android
- **网络框架**：OkHttp
- **定时任务**：AlarmManager
- **数据存储**：SharedPreferences
- **验证码识别**：百度 OCR API
- **加密**：SM2 国密算法

## 项目结构

```
app/src/main/java/com/puch/autopunchapp/
├── activity/              # Activity 页面
│   ├── CaptchaInputActivity.java
│   ├── CheckInSettingsActivity.java
│   ├── MainActivity.java
│   └── TiebaSettingsActivity.java
├── app/
│   ├── receiver/          # 广播接收器
│   │   ├── BootReceiver.java
│   │   └── CheckInAlarmReceiver.java
│   └── service/           # 服务
│       ├── CheckInForegroundService.java
│       └── TestReminderService.java
├── checkin/               # 打卡模块
│   ├── CheckInManager.java
│   ├── service/           # 业务服务
│   └── task/              # 任务
├── common/                # 公共基类
│   ├── base/
│   ├── config/
│   └── network/
├── fragment/              # 页面 Fragment
├── tieba/                 # 贴吧签到模块
│   ├── api/
│   ├── model/
│   ├── service/
│   └── task/
└── util/                  # 工具类
```

## 安装教程

1. 确保已安装 Android Studio 和 Android SDK
2. 克隆项目到本地
3. 在 Android Studio 中打开项目
4. 同步 Gradle 依赖
5. 编译打包 APK

## 使用说明

### 首次配置

1. 安装并打开应用
2. 进入「设置」页面，点击「打卡设置」
3. 填写用户名、密码
4. 如需自动识别验证码，请填写百度 API Key 和 Secret Key
5. 设置设备 ID（可选）
6. 选择启用晨间打卡、晚间打卡或模拟测试

### 开始使用

1. 开启自动打卡：点击「启动」按钮，应用将根据设置定时执行打卡
2. 手动打卡：切换到「打卡」页面，点击打卡按钮
3. 贴吧签到：切换到「贴吧」页面，点击「全部签到」按钮
4. 查看记录：在「打卡」页面可查看今日打卡记录

### 百度贴吧签到设置

1. 进入「设置」页面，点击「贴吧设置」
2. 填写贴吧 Cookie 和用户 ID
3. 启用自动签到或手动签到

## 注意事项

- 应用需要网络权限和后台运行权限
- 为保证定时任务正常执行，建议将应用加入电池白名单
- 验证码识别功能需要有效的百度 OCR API 凭证
- 请妥善保管账户密码，本地存储采用安全加密