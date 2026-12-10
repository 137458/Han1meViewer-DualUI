package com.yenaly.han1meviewer.ui.settings

import com.yenaly.han1meviewer.logic.prefs.NetworkSettings
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 网络设置「重启确认」的落盘契约（T-e-30）。
 *
 * 备用 CDN / 内建 Hosts 的改动只在用户确认重启后才提交；
 * 取消重启时设置必须原样保留，否则界面显示与实际生效状态不一致。
 */
class NetworkHostsRollbackTest {

    @Test
    fun `常规确认后待提交改动落到设置上`() {
        val current = NetworkSettings(useBackupMediaCdn = false, useBuiltInHosts = false)

        val applied = applyPendingNetworkChange(current) {
            it.copy(useBackupMediaCdn = true)
        }

        assertEquals("确认后开关值应更新", true, applied.useBackupMediaCdn)
        assertEquals("未涉及的字段保持不变", false, applied.useBuiltInHosts)
    }

    @Test
    fun `边界取消重启时设置完全不变`() {
        val current = NetworkSettings(
            useBackupMediaCdn = false,
            useBuiltInHosts = true,
            customHostsData = "1.1.1.1 hanime1.me",
        )

        val applied = applyPendingNetworkChange(current, transform = null)

        assertEquals("取消重启后设置必须原样返回", current, applied)
    }

    @Test
    fun `边界多个字段同时待提交时逐一写入`() {
        val current = NetworkSettings(useBackupMediaCdn = false, useBuiltInHosts = false)

        val applied = applyPendingNetworkChange(current) {
            it.copy(useBackupMediaCdn = true, useBuiltInHosts = true)
        }

        assertEquals("备用 CDN 已开启", true, applied.useBackupMediaCdn)
        assertEquals("内建 Hosts 已开启", true, applied.useBuiltInHosts)
    }
}
