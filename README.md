# SMS2ME

一款 Android 应用，用于监听接收的短信，并通过 SMTP 自动转发到指定的电子邮箱。当前仅支持配置发件箱为163邮箱(未来会支持多邮箱配置)、短信记录查看与搜索、转发状态跟踪等功能。

## 功能特性

- 📱 **短信监听**：实时监听设备接收的短信
- 📧 **邮件转发**：通过 SMTP 协议将短信内容转发到配置的邮箱
- ⚙️ **多邮箱配置**：支持配置发件邮箱和收件邮箱
- 📋 **转发记录**：查看所有短信转发记录，包含时间、发件人、内容、转发状态
- 🔍 **记录搜索**：根据关键词搜索历史短信记录
- 🗑️ **记录管理**：支持单条删除或批量清空记录
- 🎨 **Material Design 3**：现代化 UI 设计，支持深色模式适配

## 技术栈

- **开发语言**：Java
- **最低 SDK**：Android 12 (API 31)
- **目标 SDK**：Android 13 (API 33)
- **UI 框架**：Material Design Components, ConstraintLayout, CardView
- **数据库**：Room (SQLite)
- **邮件发送**：Jakarta Mail (SMTP)
- **异步处理**：ExecutorService + Handler
- **权限**：RECEIVE_SMS, SEND_SMS, INTERNET, POST_NOTIFICATIONS (Android 13+)

## 项目结构
```text
app/
├── src/main/java/com/s2m/
│ ├── activity/ # 界面 Activity
│ │ ├── MainActivity.java # 主界面（服务开关）
│ │ ├── AddEmailActivity.java # 邮箱配置界面
│ │ └── SMSInfoListActivity.java # 短信记录列表
│ ├── entity/ # 数据实体
│ │ ├── EmailConfig.java
│ │ └── SMSInfo.java
│ ├── util/ # 工具类
│ │ ├── AppDatabase.java # Room 数据库
│ │ ├── EmailSender.java # 邮件发送逻辑
│ │ └── SmsReceiver.java # 短信广播接收器
│ └── service/ # 后台服务（如需要）
├── res/ # 资源文件
│ ├── layout/ # 布局文件
│ ├── drawable/ # 图标、背景等
│ ├── values/ # 颜色、字符串、主题
│ └── xml/ # 其他配置
└── AndroidManifest.xml # 清单文件
```

## 安装与配置

### 1. 克隆项目
```bash
https://github.com/JiangMok/SMS2ME.git
```

### 2. 使用 Android Studio 打开项目
- 确保已安装 Android Studio Flamingo 或更高版本
- 等待 Gradle 同步完成

### 3. 配置 SMTP 邮箱
首次启动后，进入“配置邮箱”界面，填写以下信息：
- **发件邮箱地址**（例如：your@gmail.com）
- **发件邮箱密码**（Gmail 需使用“应用专用密码”）
- **收件邮箱地址**（接收转发的短信）

> 注意：对于 Gmail，请先在 Google 账号安全设置中开启“两步验证”，然后生成“应用专用密码”。

### 4. 授予权限
应用需要以下权限才能正常工作：
- **短信权限**：接收短信
- **通知权限**（Android 13+）：用于后台发送通知
- **网络权限**：发送邮件

首次运行时会动态请求权限，请允许。

### 5. 启动转发服务
在主界面点击 **启动服务** 按钮，状态指示器变为绿色即表示开始监听短信。

## 使用说明

### 主界面
- **启动/停止服务**：控制短信监听和自动转发
- **配置邮箱**：修改发件/收件邮箱地址
- **查看记录**：查看所有短信转发历史
- **添加测试数据**：生成模拟短信记录（仅用于测试）

### 短信记录列表
- **搜索**：输入关键词筛选记录
- **长按条目**：删除单条记录
- **清空所有**：删除全部记录

### 转发规则
- 收到短信后自动提取发件人号码和短信内容
- 通过 SMTP 发送到配置的收件邮箱
- 转发成功/失败状态会记录到本地数据库

## 常见问题

### Q1：收不到短信广播？
- 确保已授予 `RECEIVE_SMS` 权限
- Android 8.0+ 要求动态注册广播接收器，应用必须在前台或运行后台服务
- 部分厂商系统可能会限制后台广播，请将应用加入白名单

### Q2：邮件发送失败？
- 检查 SMTP 服务器地址和端口是否正确
- 确认邮箱密码/授权码正确
- 网络连接是否正常

### Q3：应用在后台无法转发？
- Android 12+ 限制了后台运行，请将应用加入“忽略电池优化”列表
- 或使用前台服务（需显示持续通知）

## 构建与发布

### 生成 APK
1. 在 Android Studio 中选择 `Build` → `Build Bundle(s)/APK` → `Build APK`
2. APK 文件位于 `app/build/outputs/apk/debug/`

### 签名发布
使用 `Build` → `Generate Signed Bundle / APK` 按照向导生成签名 APK。

## 许可证

本项目采用 MIT 许可证。详见 [LICENSE](LICENSE) 文件。

## 联系方式

- 作者：JiangMok
- 邮箱：jiangmok@qq.com
- 项目地址：https://github.com/JiangMok/SMS2ME

---

**免责声明**：本应用仅供学习交流使用，请勿用于非法用途。转发短信可能涉及隐私，请遵守当地法律法规。