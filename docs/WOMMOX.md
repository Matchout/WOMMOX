# WOMMOX 2.0.26 维护基线

稳定分支 [baseline/2.0.26](https://github.com/Matchout/WOMMOX/tree/baseline/2.0.26) 固定在 61a6f96b997446a908c84fcc5945e5e0dcdbd799，上游 YifePlayte/WOMMO 为 4491cf1f。NativeHookKit 固定 99484def。保留 main 和 rollback/*。

使用 [定制构建 #26](https://github.com/Matchout/WOMMOX/actions/runs/51902371840) 的 WOMMO-2.0.26.apk，SHA-256 为 `4c010ec5eb55681d2384fb5b713a497a1de1432a7d0599debeab1f6a957527c6`。保留原有 MT 签名方式。历史 Android CI 的 app-release 含 GMS、缺少主题管理，不能用作定制版本。需要回退时优先取已保存的原 APK 并沿用原证书。低版本可能无法直接覆盖，重新构建基线分支也会产生新的版本号。

## 验证

在仓库根目录执行 `python3 ci/check_apk.py path/to/WOMMO.apk`，核对二进制清单（版本字段除外）、Hook 顶层类集合、完整作用域、Xposed 入口、资源表和原生库。单独核对版本、签名和业务逻辑。产物过期后仍保留检查快照。不同构建工具产生的二进制差异需要审查，不要自动覆盖快照。

## 第二阶段迁移清单

按原包名加入独立源码目录。默认打开菜单替代旧入口，沿用旧键。HookGuard 是辅助类，不能按独立 Hook 计数。

- singlepackage/Thememanager.kt
- singlepackage/system/AllowThirdTheme.kt
- singlepackage/thememanager/DisableThemeRightsCheck.kt
- singlepackage/system/FrameworkExtensions.kt
- singlepackage/settings/AllowManageAllNotifications.kt
- singlepackage/securitycenter/DisableSafepayAutoScan.kt
- singlepackage/securitycenter/DisableRootDetection.kt
- singlepackage/securitycenter/BypassAdbInstallVerify.kt
- singlepackage/securitycenter/LockOneHundredPoints.kt
- singlepackage/packageinstaller/DisableAppInfoUpload.kt
- singlepackage/packageinstaller/DisableInstallRiskControl.kt
- singlepackage/packageinstaller/DisableUnregisteredAppDialog.kt
- singlepackage/packageinstaller/DisablePureModeDialog.kt
- singlepackage/securitycenter/AddOpenByDefaultMenuEntry.kt
- singlepackage/securitycenter/PermissionForegroundAll.kt
- singlepackage/systemui/RemoveNotificationWhiteList.kt
- singlepackage/systemui/FixNotificationIconAddView.kt
- singlepackage/xiaomiserviceframework/FakeReceiverForFrozenApp.kt
- singlepackage/packageinstaller/HideFullSafeHint.kt
- HookGuard.kt
- singlepackage/packageinstaller/DisableInstallerAd.kt

## 同步上游时保留的差异

- build.yml 统一编译定制源码。JDK 21 和递归子模块就绪后，设置 VERSION_CODE、VERSION_NAME 并执行 `./gradlew :app:assembleRelease`。不再需要 -Pwommox 或源码补丁。构建只生成未签名 Release，mapping 单独保存。
- 2.0.26 静态检查用于等价重构。后续功能升级时审查预期差异，并明确更新或切换验证基准。禁止自动重写基准。
- 合并上游时检查通知重要性回退、通知白名单、频道跳转、下载目录、手机管家资源与 Context、bootaware 进程过滤、旧菜单移除、GMS 移除、作用域、版本和签名。不要恢复上游 android.yml。
- 保留现有反射缓存、插件加载、日志汇总、AICR 适配。两个通知白名单实现共享键且强制启用，UI 开关不能关闭它们。通知回退仍依赖同一回调，另案处理。
- 维持安装器 5.5.7 原生云配置、提示、弹窗和扫描行为，不恢复四个退役实验。GMS 排除，主题管理保留。检查新增类是否与上游重名。
- 从定制分支创建临时同步分支，合并上游后复核每个重叠项、工作流及子模块。验机覆盖冷启动、热重载、通知、权限、默认打开、安装器、桌面和冻结应用消息。静态比对不证明真机行为。
