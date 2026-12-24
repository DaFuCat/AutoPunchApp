# autopunchapp

## 简介

autopunchapp 是一款 Android 平台的自动打卡与签到应用，主要用于帮助用户自动完成上班打卡、百度贴吧签到和 B 站签到功能。该应用支持定时自动执行、实时考勤记录查询以及多平台批量签到等核心功能。

## 功能特性

### 上班打卡

- **自动打卡**：支持设置晨间打卡和晚间打卡，自动完成考勤签到
- **手动打卡**：提供手动触发打卡功能，方便用户即时操作
- **补打卡**：支持晚间补打卡，灵活应对漏打卡情况
- **设备绑定**：自动处理设备绑定，确保打卡请求的合法性
- **考勤记录**：实时查询今日打卡记录，查看打卡时间和位置信息
- **模拟测试**：提供模拟打卡测试模式，方便调试
- **地址管理**：支持配置多个打卡地点和位置信息

### 百度贴吧签到

- **批量签到**：自动为用户关注的所有贴吧一键签到
- **签到统计**：显示签到结果、奖励积分、等级等信息
- **手动触发**：支持手动执行全吧签到

### B 站签到

- **每日任务**：自动完成登录、观看视频、分享视频、投币等每日任务
- **直播签到**：自动完成 B 站直播签到
- **漫画签到**：自动完成漫画签到
- **VIP 权益**：自动领取 B 站大会员每月权益（B 币券、优惠券等）
- **充电打赏**：支持为指定 UP 主充电
- **大积分任务**：完成 VIP 大积分任务获取积分

### 验证码处理

- **百度 OCR**：集成百度文字识别 API，自动识别登录验证码
- **手动输入**：支持手动输入验证码作为备选方案

### 后台运行

- **前台服务**：以后台前台服务形式运行，确保任务稳定执行
- **定时提醒**：基于 AlarmManager 实现精准定时
- **开机启动**：支持开机自启动，自动恢复任务
- **更新下载**：支持应用内检查更新和下载安装包

## 软件架构

项目采用模块化架构设计，分为以下层次：

### 模块划分

- **app 模块**：主应用入口，包含 MainActivity、设置页面、日志查看等功能
- **core 模块**：公共基础库，提供网络请求、数据存储、任务调度等基础能力
- **feature 模块**：功能模块集合，每个子模块独立实现特定功能
  - `feature/checkin`：上班打卡模块
  - `feature/tieba`：百度贴吧签到模块
  - `feature/bilibili`：B 站签到模块

### 分层设计

- **Activity/Fragment 层**：负责 UI 交互，包括主界面、各功能页面、设置页面等
- **Service 层**：提供前台服务和定时提醒服务
- **业务服务层**：封装核心业务逻辑
  - `AuthService`：认证登录服务
  - `CheckInService`：打卡业务服务
  - `DeviceBindService`：设备绑定服务
  - `KeepAliveService`：保活服务
  - `RecordService`：考勤记录查询服务
  - `TiebaSignEngine`：贴吧签到引擎
  - `BilibiliSignEngine`：B 站签到引擎
- **网络层**：使用 OkHttp 统一处理 HTTP 请求
- **工具层**：提供加密、日志、通知等通用功能

### 核心类说明

- **AutoFeature**：功能模块接口，定义模块的基本属性和生命周期
- **AutoTask**：任务抽象基类，提供任务执行的标准流程（准备、执行、处理结果、清理）
- **TaskResult**：任务结果包装类，统一处理成功和失败情况
- **AppSettings**：应用配置管理，基于 SharedPreferences 实现

## 技术栈

- **语言**：Java
- **平台**：Android
- **最小 SDK**：24 (Android 7.0)
- **目标 SDK**：34 (Android 14)
- **网络框架**：OkHttp
- **定时任务**：AlarmManager
- **数据存储**：SharedPreferences
- **验证码识别**：百度 OCR API
- **加密**：SM2 国密算法
- **日志**：本地文件存储，支持导出

## 项目结构

```
autopunchapp/
├── app/                          # 主应用模块
│   └── src/main/java/
│       └── com/puch/autopunchapp/
│           ├── app/              # 应用入口
│           │   ├── App.java
│           │   └── MainActivity.java
│           ├── settings/         # 设置相关
│           │   └── ui/
│           │       ├── activity/
│           │       └── fragment/
│           └── system/           # 系统级组件
│               ├── receiver/     # 广播接收器
│               └── service/      # 系统服务
│
├── core/                         # 核心公共库
│   └── src/main/java/
│       └── com/puch/autopunchapp/core/
│           ├── base/             # 基础接口和类
│           │   ├── AutoFeature.java
│           │   ├── AutoTask.java
│           │   └── TaskResult.java
│           ├── config/           # 配置常量
│           │   └── AppConfig.java
│           ├── network/          # 网络相关
│           │   ├── ApiClient.java
│           │   ├── UpdateChecker.java
│           │   └── UpdateDownloader.java
│           └── util/             # 工具类
│               ├── AlarmScheduler.java
│               ├── AppLogger.java
│               ├── AppSettings.java
│               └── CryptoUtil.java
│
└── feature/                      # 功能模块
    ├── checkin/                  # 打卡模块
    │   └── src/main/java/
    │       └── com/puch/autopunchapp/feature/checkin/
    │           ├── manager/
    │           ├── model/
    │           ├── receiver/
    │           ├── service/
    │           ├── task/
    │           ├── ui/
    │           └── util/
    │
    ├── tieba/                    # 贴吧模块
    │   └── src/main/java/
    │       └── com/puch/autopunchapp/feature/tieba/
    │           ├── api/
    │           ├── model/
    │           ├── receiver/
    │           ├── service/
    │           ├── task/
    │           └── ui/
    │
    └── bilibili/                 # B站模块
        └── src/main/java/
            └── com/puch/autopunchapp/feature/bilibili/
                ├── api/
                ├── model/
                ├── receiver/
                ├── service/
                ├── task/
                └── ui/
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
2. 进入「设置」页面，根据需要配置各功能模块
3. **打卡设置**：填写用户名、密码，如需自动识别验证码请填写百度 API Key 和 Secret Key
4. **贴吧设置**：填写贴吧 Cookie 和用户 ID
5. **B站设置**：填写 B 站 Cookie
6. 开启需要的功能开关

### 打卡功能

- 开启自动打卡：点击「启动」按钮，应用将根据设置定时执行打卡
- 手动打卡：在「打卡」页面点击打卡按钮
- 查看记录：在「打卡」页面可查看今日打卡记录
- 管理地址：在设置中添加或编辑打卡位置

### 贴吧签到

- 切换到「贴吧」页面，点击「全部签到」按钮执行签到

### B 站签到

- 切换到「B站」页面，可执行单个任务或全部任务
- 查看用户信息和任务完成状态
- 支持配置自动执行各项任务

## 注意事项

- 应用需要网络权限和后台运行权限
- 为保证定时任务正常执行，建议将应用加入电池白名单
- 验证码识别功能需要有效的百度 OCR API 凭证
- 请妥善保管账户密码，本地存储采用安全加密
- B 站签到需要有效的 Cookie 信息