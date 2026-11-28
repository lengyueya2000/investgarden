# 投资花园 InvestGarden — 实现计划

对应规格：`2026-11-28-investgarden-design.md`

## 步骤

1. **脚手架 + 依赖**
   - `flutter create --org com.investgarden --project-name investgarden .`（在 zhibo 根目录）
   - 编辑 `pubspec.yaml`：provider / shared_preferences / fl_chart / intl / uuid（均用离线缓存版本）
   - `flutter pub get --offline`

2. **设计令牌 + 主题** (`lib/theme/tokens.dart`, `lib/app.dart`)
   - 颜色、圆角、阴影、间距、字体、图标尺寸令牌
   - MaterialApp 亮/暗主题；底部 4 tab 骨架

3. **数据层** (`lib/models/`, `lib/services/storage.dart`)
   - `Record` / `Profile` 模型 + JSON 序列化
   - shared_preferences 读写

4. **状态层** (`lib/state/app_state.dart`)
   - Provider：记录列表、profile、连击/经验/金币/勋章计算、今日是否已记录

5. **通用组件** (`lib/widgets/`)
   - `ClayCard`（黏土卡片/按钮/输入框）
   - `PetDog`（自绘黏土小狗，状态：饿/满足/开心，随连击变化）
   - `CelebrationOverlay`（完成通关编排：按钮反馈→小狗跳→飘字 stagger→光晕→粒子→文案）

6. **页面** (`lib/pages/`)
   - 今日页：录入表单 + 狗狗花园 + 完成按钮 + 完成态
   - 统计页：fl_chart 收益曲线 + 资产分布 + 月度摘要
   - 成就页：等级/经验条 + 勋章墙
   - 我的页：连击统计 + 音效/深色模式开关 + 数据说明

7. **测试** (`test/`)
   - 连击计算、经验升级、模型序列化单测

8. **验证**
   - `flutter analyze`、`flutter test`
   - 小屏/深色/reduced-motion 检查
   - 真机或 `flutter run -d web-server` 冒烟（若环境允许）
