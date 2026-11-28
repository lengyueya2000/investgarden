# 🐾 投资花园 InvestGarden

把「每天记一笔投资」变成「每天喂一次宠物狗」的养成仪式。完成记录触发通关式庆祝动画 + 温暖文案，用治愈感帮你建立记账自律。

## ✨ 功能

- **每日记录**：人民币（¥）资产 / 盈亏 / 小结录入，完成后触发庆祝动效
- **庆祝动效**：黏土风卡片弹出、经验/金币/连击飘字、升级光晕、爪印粒子、摇尾巴的小狗 + 随机温暖文案（尊重 reduced-motion）
- **连续打卡**：Streak 火焰计数、断签重置、最佳记录
- **等级 / 经验 / 成就**：经验升级、4 枚勋章墙
- **统计图表**：`fl_chart` 收益曲线、本月收益、资产概览、最近记录
- **自动更新检测**：通过 GitHub Releases API 静默检查新版本，发现后弹出黏土风提示；可在「我的」页手动检查或开关自动检查
- **深色模式**：暖炭灰主题，非纯黑

## 🛠 技术栈

- Flutter 3.47 / Dart 3.13
- `provider` 状态管理、`shared_preferences` 本地存储
- `fl_chart` 图表、`intl` 格式化、`uuid` ID、`http` 网络
- 图标使用 Material Icons 矢量图标，小狗为 `CustomPainter` 自绘，不使用 emoji 作功能图标

## 🚀 运行

```bash
flutter pub get
flutter run
```

运行测试与分析：

```bash
flutter analyze
flutter test
```

## 🔄 更新检测的工作原理

应用默认通过 GitHub API 检查仓库 `lengyueya2000/investgarden` 的最新 release：

```
GET https://api.github.com/repos/lengyueya2000/investgarden/releases/latest
```

- 比较 `tag_name`（如 `v1.1.0`）与内置版本 `UpdateService.appVersion`
- 若更新，读取 release 的 `body` 作为更新说明、`assets` 中 `.apk` 的 `browser_download_url` 作为下载链接
- 启动时自动检查（可关闭，间隔 24 小时）；「我的」页可手动检查
- 无网络或仓库尚无 release 时静默降级，不打扰用户

发版时只需在 GitHub 上创建 Release 并上传 APK 即可。

> 更新链接的打开：移动端通过 `investgarden/links` MethodChannel（如需应用内打开浏览器可在原生侧实现）；Web 端用 `window.open`。

## 📁 目录

```
lib/
  main.dart              入口
  app.dart               MaterialApp / 主题 / 底部导航 / 启动更新检测
  models/                Record / Profile 数据模型
  services/              storage / update_service / url_helper
  state/                 app_state / gamification（纯计算）
  theme/                 tokens（黏土风设计令牌）
  widgets/               clay / pet_dog / celebration_overlay / update_dialog
  pages/                 今日 / 统计 / 成就 / 我的
design-preview/          设计稿预览图
docs/superpowers/specs/  设计规格与实现计划
```

## 📄 说明

数据仅保存在本机，不上传、无账号。单位：人民币（¥）。慢慢来，比较快。
