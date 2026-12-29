package com.yifeplayte.wommo.hook.hooks.singlepackage.packageinstaller

import com.yifeplayte.wommo.hook.hooks.BaseHook
import com.yifeplayte.wommo.hook.hooks.HookGuard
import io.github.lingqiqi5211.ezhooktool.core.findAllMethods
import io.github.lingqiqi5211.ezhooktool.core.loadClass
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHooks

@Suppress("unused")
object DisableInstallerAd : BaseHook() {
    override val key = "disable_installer_ad"
    override val isEnabled get() = true

    override fun hook() {
        // B0.c = 安装器设置类（单例 B0.c.g(Context)，SP 读写委托 B0.d）：
        //   o()Z  → getBoolean("ads_enable")            ← 广告总开关
        //   p()Z  → getBoolean("app_store_recommend")     ← 应用商店推荐位
        // 对应 HyperCeiler DisableAd 的 mAdsEnableMethod / mAppStoreRecommendMethod
        // （它的 DexKit matcher 是“含某字符串且返回 boolean”）。
        // 不需要写 SP：判定点恒 false 即可，不会影响设置页显示。
        HookGuard.step("DisableInstallerAd", "ads_enable") {
            loadClass("B0.c")
                .findAllMethods { name("o") }
                .createHooks { before { param -> param.result = false } }
        }
        HookGuard.step("DisableInstallerAd", "app_store_recommend") {
            loadClass("B0.c")
                .findAllMethods { name("p") }
                .createHooks { before { param -> param.result = false } }
        }
        HookGuard.report("DisableInstallerAd")
    }
}
