package com.arisassistant

import android.app.*
import android.app.AppOpsManager
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.*
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.*

class FloatingAssistantService : Service() {
    private var windowManager: WindowManager? = null
    private var avatarView: TextView? = null
    private var chatPanel: LinearLayout? = null
    private var avatarParams: WindowManager.LayoutParams? = null
    private var chatParams: WindowManager.LayoutParams? = null
    private val channelId = "aris_assistant"
    private var appOpsManager: AppOpsManager? = null
    private val overlayPermissionListener = AppOpsManager.OnOpChangedListener { op, _ ->
        if (op == AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW && !Settings.canDrawOverlays(this)) {
            closeChat()
            stopSelf()
        }
    }

    companion object {
        const val ACTION_STOP = "com.arisassistant.action.STOP_OVERLAY"
        private const val NOTIFICATION_ID = 1
    }
    private var currentExpression = "기본표정"
    private var expanded = false
    private val positionPrefs by lazy { getSharedPreferences("aris_overlay", MODE_PRIVATE) }
    private var downX = 0
    private var downY = 0
    private var downRawX = 0f
    private var downRawY = 0f
    private var dragging = false
    private var draggedThisGesture = false
    private var doubleTapDetected = false

    override fun onCreate() {
        super.onCreate()
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(NotificationChannel(channelId, "Aris Assistant", NotificationManager.IMPORTANCE_LOW))
        }
        val stopIntent = Intent(this, FloatingAssistantService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this, 2, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, channelId)
            .setContentTitle("Aris Assistant 실행 중")
            .setContentText("화면 위 캐릭터 도우미가 실행 중이에요.")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .addAction(
                Notification.Action.Builder(
                    android.graphics.drawable.Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel),
                    "종료",
                    stopPendingIntent
                ).build()
            )
            .build()
        startForeground(NOTIFICATION_ID, notification)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        watchOverlayPermission()
        showAvatar()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (avatarView == null) showAvatar()
        return START_NOT_STICKY
    }

    private fun watchOverlayPermission() {
        val manager = getSystemService(APP_OPS_SERVICE) as AppOpsManager
        manager.startWatchingMode(AppOpsManager.OPSTR_SYSTEM_ALERT_WINDOW, packageName, overlayPermissionListener)
        appOpsManager = manager
    }

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun showAvatar() {
        val avatar = TextView(this).apply {
            text = "아리스\n3D 모델 연결 대기"
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setBackgroundColor(0xCC6750A4.toInt())
            contentDescription = "Aris Assistant 캐릭터 영역. 한 손가락으로 이동, 두 손가락으로 크기 조절, 두 번 눌러 채팅"
        }
        avatarView = avatar
        val params = WindowManager.LayoutParams(
            dp(132), dp(88), overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = positionPrefs.getInt("x", dp(18)); y = positionPrefs.getInt("y", dp(180))
        }
        avatarParams = params
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        val gestureDetector = GestureDetector(this, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent): Boolean = true
            override fun onScroll(e1: MotionEvent?, e2: MotionEvent, distanceX: Float, distanceY: Float): Boolean = true
            override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
                if (!Settings.canDrawOverlays(this@FloatingAssistantService)) return true
                if (resolveSingleTapAction(expanded, chatPanel != null) == OverlayGestureAction.EXPAND) {
                    expandCharacter()
                }
                return true
            }
            override fun onDoubleTap(e: MotionEvent): Boolean {
                doubleTapDetected = true
                return true
            }
        })
        avatar.setOnTouchListener { view, event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                // Reset before GestureDetector handles this down; it may identify
                // the second tap during this same event.
                doubleTapDetected = false
            }
            gestureDetector.onTouchEvent(event)
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = params.x
                    downY = params.y
                    downRawX = event.rawX
                    downRawY = event.rawY
                    dragging = false
                    draggedThisGesture = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!dragging && (kotlin.math.abs(dx) > touchSlop || kotlin.math.abs(dy) > touchSlop)) {
                        dragging = true
                        draggedThisGesture = true
                    }
                    if (dragging && event.pointerCount == 1) {
                        val metrics = resources.displayMetrics
                        val position = clampOverlayPosition(
                            x = downX - dx.toInt(),
                            y = downY + dy.toInt(),
                            screenWidth = metrics.widthPixels,
                            screenHeight = metrics.heightPixels,
                            windowWidth = params.width,
                            windowHeight = params.height
                        )
                        params.x = position.x
                        params.y = position.y
                        try { windowManager?.updateViewLayout(view, params) } catch (_: Exception) { stopSelf() }
                    }
                }
                MotionEvent.ACTION_UP -> {
                    val wasDragged = draggedThisGesture
                    if (wasDragged) {
                        positionPrefs.edit().putInt("x", params.x).putInt("y", params.y).apply()
                    }
                    val action = resolveDoubleTapCompletionAction(
                        doubleTapDetected, wasDragged, expanded, chatPanel != null
                    )
                    doubleTapDetected = false
                    dragging = false
                    draggedThisGesture = false
                    when (action) {
                        OverlayGestureAction.EXPAND -> expandCharacter()
                        OverlayGestureAction.OPEN_CHAT, OverlayGestureAction.CLOSE_CHAT -> toggleChat()
                        OverlayGestureAction.NONE -> Unit
                    }
                }
                MotionEvent.ACTION_CANCEL -> {
                    if (draggedThisGesture) {
                        positionPrefs.edit().putInt("x", params.x).putInt("y", params.y).apply()
                    }
                    doubleTapDetected = false
                    dragging = false
                    draggedThisGesture = false
                }
            }
            true
        }
        windowManager?.addView(avatar, params)
    }

    private fun expandCharacter() {
        val avatar = avatarView ?: return
        val params = avatarParams ?: return
        if (expanded) return
        expanded = true
        params.width = dp(156)
        params.height = dp(116)
        avatar.text = "아리스\n캐릭터 준비 중"
        avatar.setBackgroundColor(0xCC123B5D.toInt())
        avatar.contentDescription = "Aris Assistant 확장 캐릭터. 두 번 눌러 채팅 열기"
        try {
            val metrics = resources.displayMetrics
            val position = clampOverlayPosition(params.x, params.y, metrics.widthPixels, metrics.heightPixels, params.width, params.height)
            params.x = position.x
            params.y = position.y
            windowManager?.updateViewLayout(avatar, params)
        } catch (_: Exception) {
            stopSelf()
        }
    }

    private fun toggleChat() {
        if (chatPanel != null) {
            closeChat()
            return
        }
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            setBackgroundColor(0xF5102944.toInt())
        }
        val heading = TextView(this).apply {
            text = "Aris Assistant 채팅"
            textSize = 18f
            setTextColor(0xFF58D9F2.toInt())
        }
        val hint = TextView(this).apply {
            text = "현재는 표정 명령 테스트 UI예요. 실제 3D 표정 연결은 다음 단계에서 진행해요."
            textSize = 12f
            setTextColor(0xFF555555.toInt())
            setPadding(0, dp(6), 0, dp(8))
        }
        val output = TextView(this).apply {
            text = "현재 표정: $currentExpression"
            textSize = 14f
            setTextColor(Color.DKGRAY)
            setPadding(0, dp(4), 0, dp(8))
        }
        val input = EditText(this).apply {
            this.hint = "예: 웃는거, 놀란거, 무표정"
            setSingleLine(true)
            textSize = 14f
        }
        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.END }
        val close = Button(this).apply { text = "닫기"; setOnClickListener { closeChat() } }
        val send = Button(this).apply {
            text = "보내기"
            setOnClickListener {
                val expression = matchExpression(input.text.toString())
                if (expression != null) {
                    currentExpression = expression
                    output.text = "현재 표정: $currentExpression"
                    avatarView?.text = "아리스\n$currentExpression"
                } else {
                    output.text = "표정 명령을 찾지 못했어요. 기본표정, 웃는거, 우는거, 놀란거, 당황한거, 질색하는 표정을 입력해 보세요."
                }
                input.text.clear()
            }
        }
        buttons.addView(close)
        buttons.addView(send)
        panel.addView(heading)
        panel.addView(hint)
        panel.addView(output)
        panel.addView(input)
        panel.addView(buttons)
        val params = WindowManager.LayoutParams(
            dp(300), WindowManager.LayoutParams.WRAP_CONTENT, overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        }
        chatPanel = panel
        chatParams = params
        try {
            windowManager?.addView(panel, params)
            input.requestFocus()
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(input, InputMethodManager.SHOW_IMPLICIT)
        } catch (_: Exception) {
            chatPanel = null
            chatParams = null
        }
    }

    private fun matchExpression(text: String): String? {
        val value = text.trim().replace(" ", "")
        val expressions = linkedMapOf(
            "웃는거" to listOf("웃는거", "웃음", "웃는표정", "미소"),
            "우는거" to listOf("우는거", "울음", "우는표정", "슬픔"),
            "놀란거" to listOf("놀란거", "놀람", "놀란표정"),
            "당황한거" to listOf("당황한거", "당황", "당황한표정"),
            "질색하는표정" to listOf("질색하는표정", "질색", "싫어하는표정"),
            "무표정" to listOf("무표정", "덤덤한표정"),
            "기본표정" to listOf("기본표정", "기본", "초기화")
        )
        return expressions.entries.firstOrNull { (_, words) -> words.any { value.contains(it) } }?.key
    }

    private fun closeChat() {
        chatPanel?.let { view ->
            try { windowManager?.removeView(view) } catch (_: Exception) {}
        }
        chatPanel = null
        chatParams = null
    }

    override fun onDestroy() {
        appOpsManager?.stopWatchingMode(overlayPermissionListener)
        appOpsManager = null
        closeChat()
        avatarView?.let { try { windowManager?.removeView(it) } catch (_: Exception) {} }
        avatarView = null
        windowManager = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
