# 投资花园 InvestGarden

每天记一笔投资，喂一次宠物狗，用温暖的游戏化反馈养成记账习惯。

## 技术栈

- 原生 Android：Kotlin + Jetpack Compose + Material3
- 存储：SharedPreferences + org.json（无第三方数据库）
- 网络：HttpURLConnection（GitHub Releases 更新检测）
- 图表：Canvas 自绘
- 压缩：R8 + 资源收缩（APK 约 6.4 MB，旧 Flutter 版 50 MB）

## 功能

- 今日：输入资产/盈亏/笔记，完成记录触发庆祝动画（飘字、升级光晕、爪印粒子、摇尾小狗）
- 连续打卡 Streak（同日多次投喂不增加连击）
- 等级 / 经验 / 金币 / 4 枚成就勋章
- 统计：资产走势折线图、本月收益、最近记录
- 我的：深色模式、震动反馈、启动时自动检查更新、手动检查更新
- 数据全部保存在本机，无账号、无云同步

## 构建

```
./gradlew assembleRelease
```

APK 输出：app/build/outputs/apk/release/app-release.apk

> 当前 Release 使用 debug 签名，仅用于分发测试；正式上架请配置正式签名密钥。

## 版本

- 2.0.0 — 原生 Kotlin/Compose 重构，体积从 50 MB 降至 6.4 MB
- 旧 Flutter 版（1.1.1）已归档为 git tag flutter-final-v1.1.1
