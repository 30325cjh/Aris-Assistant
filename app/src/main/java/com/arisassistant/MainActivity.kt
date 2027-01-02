package com.arisassistant

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.graphics.Color

class MainActivity : Activity() {
    private lateinit var status: TextView
    private var pendingStartAfterNotificationPermission = false

    private val navy = Color.rgb(11, 31, 56)
    private val panel = Color.rgb(18, 48, 78)
    private val cyan = Color.rgb(88, 217, 242)
    private val pale = Color.rgb(230, 245, 250)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingStartAfterNotificationPermission =
            savedInstanceState?.getBoolean(STATE_PENDING_NOTIFICATION_START) ?: false
        buildScreen()
        refreshStatus()
        if (!Settings.canDrawOverlays(this)) showOverlayExplanation()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean(STATE_PENDING_NOTIFICATION_START, pendingStartAfterNotificationPermission)
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) refreshStatus()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(24), dp(36), dp(24), dp(28))
            setBackgroundColor(navy)
        }
        val eyebrow = TextView(this).apply {
            text = "M I L L E N N I U M   /   P E R S O N A L   A S S I S T A N T"
            textSize = 10f
            letterSpacing = 0.08f
            gravity = Gravity.CENTER
            setTextColor(cyan)
        }
        val title = TextView(this).apply {
            text = "ARIS  //  ASSISTANT"
            textSize = 25f
            letterSpacing = 0.03f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(0, dp(14), 0, dp(8))
        }
        val intro = TextView(this).apply {
            text = "화면 위에 아리스 런처를 표시하고, 필요할 때 두 번 눌러 텍스트 채팅을 여는 개인용 도우미입니다."
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(pale)
            setPadding(dp(8), dp(8), dp(8), dp(20))
        }
        val statusPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            setBackgroundColor(panel)
        }
        val statusTitle = TextView(this).apply {
            text = "SYSTEM STATUS"
            textSize = 11f
            letterSpacing = 0.1f
            setTextColor(cyan)
        }
        status = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(0, dp(8), 0, 0)
            contentDescription = "Overlay permission status"
        }
        statusPanel.addView(statusTitle)
        statusPanel.addView(status)
        val permission = actionButton("오버레이 권한 설정") { openOverlaySettings() }
        val start = actionButton("플로팅 아리스 실행") { startOverlay() }
        val stop = actionButton("플로팅 아리스 종료") {
            val stopped = stopService(Intent(this, FloatingAssistantService::class.java))
            status.text = if (stopped) {
                "종료 요청을 보냈습니다. 플로팅 창이 사라졌는지 확인해 주세요."
            } else {
                "실행 중인 플로팅 서비스가 확인되지 않습니다."
            }
        }
        val note = TextView(this).apply {
            text = "캐릭터는 현재 렌더러 연결 전 플레이스홀더입니다. 실제 Live2D 모델이나 AI 연결이 완료된 상태는 아닙니다."
            textSize = 11f
            setTextColor(Color.rgb(170, 194, 211))
            setPadding(dp(4), dp(18), dp(4), 0)
        }
        root.addView(eyebrow)
        root.addView(title)
        root.addView(intro)
        root.addView(statusPanel)
        root.addView(permission)
        root.addView(start)
        root.addView(stop)
        root.addView(note)

        // Keep every permission/control action reachable on compact phones and in
        // landscape; a plain vertical LinearLayout can otherwise clip the stop action.
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(navy)
            addView(
                root,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }
        setContentView(scroll)
    }

    private fun actionButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            setTextColor(navy)
            setBackgroundColor(cyan)
            textSize = 14f
            isAllCaps = false
            contentDescription = label
            setOnClickListener { action() }
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                topMargin = dp(8)
            }
            layoutParams = params
        }

    private fun showOverlayExplanation() {
        AlertDialog.Builder(this)
            .setTitle("화면 위 표시 권한")
            .setMessage("아리스 런처를 다른 앱 위에 표시하려면 Android의 '다른 앱 위에 표시' 권한이 필요합니다. 권한은 시스템 설정에서 직접 허용해야 하며, 언제든 취소할 수 있습니다.")
            .setNegativeButton("나중에", null)
            .setPositiveButton("설정 열기") { _, _ -> openOverlaySettings() }
            .show()
    }

    private fun openOverlaySettings() {
        startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
    }

    private fun refreshStatus() {
        status.text = if (Settings.canDrawOverlays(this)) {
            "● 오버레이 권한 허용됨\n플로팅 도우미를 사용자가 직접 실행할 수 있습니다."
        } else {
            "○ 오버레이 권한 필요\n권한 설정 후 이 화면으로 돌아오면 상태를 다시 확인합니다."
        }
    }

    private fun startOverlay() {
        if (!Settings.canDrawOverlays(this)) {
            showOverlayExplanation()
            return
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            AlertDialog.Builder(this)
                .setTitle("실행 알림 권한")
                .setMessage("실행 알림을 허용하면 아리스가 백그라운드에서 동작 중임을 더 쉽게 확인할 수 있습니다. 허용하지 않아도 Android의 포그라운드 서비스 알림/작업 관리자 정책은 그대로 적용됩니다.")
                .setNegativeButton("알림 없이 실행") { _, _ -> startOverlayService() }
                .setPositiveButton("알림 허용") { _, _ ->
                    pendingStartAfterNotificationPermission = true
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), REQUEST_NOTIFICATIONS)
                }
                .show()
            return
        }
        startOverlayService()
    }

    private fun startOverlayService() {
        if (!Settings.canDrawOverlays(this)) {
            refreshStatus()
            return
        }
        try {
            startForegroundService(Intent(this, FloatingAssistantService::class.java))
            status.text = "● 실행 요청 완료\n아리스 플로팅 런처가 시작됩니다."
        } catch (error: SecurityException) {
            status.text = "서비스 시작 권한 오류: ${error.message ?: "권한을 확인해 주세요."}"
        } catch (error: RuntimeException) {
            status.text = "서비스를 시작하지 못했습니다: ${error.message ?: "잠시 후 다시 시도해 주세요."}"
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_NOTIFICATIONS && pendingStartAfterNotificationPermission) {
            pendingStartAfterNotificationPermission = false
            if (grantResults.firstOrNull() == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                startOverlayService()
            } else {
                status.text = "알림 권한은 허용되지 않았습니다. 플로팅 실행을 원하면 '플로팅 아리스 실행'을 다시 눌러 알림 없이 진행할 수 있습니다."
            }
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_NOTIFICATIONS = 4101
        private const val STATE_PENDING_NOTIFICATION_START = "pending_notification_start"
    }
}
