package com.yifeplayte.wommo.hook.hooks.singlepackage.packageinstaller

import com.yifeplayte.wommo.hook.hooks.BaseHook
import io.github.lingqiqi5211.ezhooktool.core.findAllMethods
import io.github.lingqiqi5211.ezhooktool.core.loadClass
import io.github.lingqiqi5211.ezhooktool.xposed.dsl.createHooks

@Suppress("unused")
object DisableInstallRiskControl : BaseHook() {
    override val key = "disable_install_risk_control"
    override val isEnabled get() = true

    override fun hook() {
        // 风控等级：0=无风控；1/2/3 分别弹频繁安装/验证等弹窗（InstallPrepareAlertActivity.e1）
        runCatching {
            loadClass("com.miui.packageInstaller.model.RiskControlRules")
                .findAllMethods { name("getCurrentLevel") }
                .createHooks {
                    before { param -> param.result = 0 }
                }
        }
    }
}
