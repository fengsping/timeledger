# TimeLedger

在日历里按天记录工作时长，按时薪与倍数估算工资。Android，Jetpack Compose + Material 3，无任何权限，数据只存本地。

**全部代码由 AI 生成**，人类只负责提需求、验收和挑毛病。仓库里没有一行是手敲的历史遗留代码。

## 关键词（Topics）

`android` · `kotlin` · `jetpack-compose` · `material3` · `time-tracker` · `work-hours` · `overtime-tracker` · `salary-calculator` · `work-calendar` · `local-first` · `offline-first` · `data-privacy` · `gpl-3.0`

## 功能

- 日历视图按月浏览，工作日 / 休息日 / 法定节假日自动着色（内置 2025–2026 年节假日表）
- 每天可加多条记录：填开始与结束时间，或直接填时长；两者都填时会互相校验
- 工资计算：时薪 × 类型倍数（工作日 / 休息日 / 节假日三档可自定义），可整体关闭只记时长
- 统计页：按月看工作天数、总时长、各类型时长与预计工资，附每日时长条形图
- 深色 / 浅色主题跟随系统
- 中英双语，设置里可手动切换或跟随系统

## 构建

需要 JDK 17、Android SDK 35。

```bash
gradle assembleRelease
```

未提供 `local.properties` 时，请先设置 `ANDROID_HOME` 或 `ANDROID_SDK_ROOT`。

## 依赖

全部来自 Maven，无 vendored 源码：

- androidx：Compose、Material 3、Lifecycle、DataStore、Activity
- Kotlin 标准库、kotlinx.coroutines

## 关于 AI 生成

这个项目的做法是“人出题、AI 交卷”：需求、验收标准、界面反馈由人给，代码、资源、构建脚本由 AI 产出。因此你可能会看到一些不太像人类手写风格的命名和注释，这是正常的。

同类“全 AI 产出”的开源项目在 GitHub 上已经不少，本仓库只是其中一个普通样本。

## 许可证

GPL-3.0，见 [LICENSE](LICENSE)。

你可以自由使用、修改、分发；但分发修改后的版本时，必须同样以 GPL-3.0 开源。不能拿去做闭源应用卖钱。

## 说明

- 个人项目，随缘维护
- 数据存于应用私有目录（DataStore），卸载即清除，不做云同步
