package com.hyuneil.hwj450remote

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.hardware.ConsumerIrManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private var ir: ConsumerIrManager? = null
    private var vibrator: Vibrator? = null
    private lateinit var statusDot: View
    private lateinit var statusText: TextView

    private val repeatHandler = Handler(Looper.getMainLooper())
    private var repeatRunnable: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.parseColor("#0B0D12")
        window.navigationBarColor = Color.parseColor("#0B0D12")

        ir = getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        val hasIr = ir?.hasIrEmitter() == true

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0B0D12"))
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(26), dp(20), dp(26))
        }

        // Header card
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = roundRect("#141821", 22f, strokeHex = "#232A38", strokeDp = 1)
            setPadding(dp(20), dp(18), dp(20), dp(16))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(18) }
        }

        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        titleRow.addView(TextView(this).apply {
            text = "HW-J450"
            setTextColor(Color.parseColor("#F8FAFC"))
            textSize = 26f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            letterSpacing = 0.02f
        })

        titleRow.addView(TextView(this).apply {
            text = "SAMSUNG"
            setTextColor(Color.parseColor("#60A5FA"))
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            background = roundRect("#172554", 10f)
            setPadding(dp(8), dp(4), dp(8), dp(4))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = dp(10) }
        })

        header.addView(titleRow)

        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(8), 0, 0)
        }

        statusDot = View(this).apply {
            background = roundRect(if (hasIr) "#22C55E" else "#EF4444", 10f)
            layoutParams = LinearLayout.LayoutParams(dp(8), dp(8)).apply { rightMargin = dp(8) }
        }
        statusRow.addView(statusDot)

        statusText = TextView(this).apply {
            text = if (hasIr) {
                "IR 준비 완료 · 사운드바를 향해 눌러 주세요"
            } else {
                "IR 센서를 찾을 수 없어요 (포코 F5에서 실행해 주세요)"
            }
            setTextColor(Color.parseColor(if (hasIr) "#94A3B8" else "#FCA5A5"))
            textSize = 13f
        }
        statusRow.addView(statusText)
        header.addView(statusRow)
        root.addView(header)

        // Row 1: Power / Source Cycle / Mute
        root.addView(row(
            actionButton("전원", "#DC2626", "#FFFFFF", "#EF4444", IrCodes.POWER, heightDp = 72, textSizeSp = 16f),
            actionButton("소스 전환\n(순환)", "#2563EB", "#FFFFFF", "#3B82F6", IrCodes.SOURCE, heightDp = 72, textSizeSp = 14f),
            actionButton("음소거", "#1E2533", "#E2E8F0", "#334155", IrCodes.MUTE, heightDp = 72, textSizeSp = 15f)
        ))

        // Section: Direct Input Jump
        root.addView(sectionLabel("입력 소스 바로가기 · 한 번에 전환"))
        root.addView(row(
            actionButton("TV / 광\nD.IN", "#141A26", "#93C5FD", "#1D4ED8", IrCodes.IN_DIN, heightDp = 68, textSizeSp = 14f, strokeHex = "#1E3A5F"),
            actionButton("유선\nAUX", "#141A26", "#86EFAC", "#15803D", IrCodes.IN_AUX, heightDp = 68, textSizeSp = 14f, strokeHex = "#1B3B2B"),
            actionButton("블루투스\nBT", "#141A26", "#C4B5FD", "#6D28D9", IrCodes.IN_BT, heightDp = 68, textSizeSp = 14f, strokeHex = "#2E2350"),
            actionButton("메모리\nUSB", "#141A26", "#FDE68A", "#B45309", IrCodes.IN_USB, heightDp = 68, textSizeSp = 14f, strokeHex = "#3E3219")
        ))

        // Section: Volume & Woofer
        root.addView(sectionLabel("볼륨 · 우퍼  (꾹 누르면 연속 조절)"))
        root.addView(row(
            actionButton("볼륨  −", "#171C28", "#F8FAFC", "#475569", IrCodes.VOL_DOWN, heightDp = 88, textSizeSp = 21f, strokeHex = "#273145", repeatable = true),
            actionButton("볼륨  ＋", "#171C28", "#F8FAFC", "#475569", IrCodes.VOL_UP, heightDp = 88, textSizeSp = 21f, strokeHex = "#273145", repeatable = true)
        ))
        root.addView(row(
            actionButton("우퍼  −", "#141821", "#CBD5E1", "#334155", IrCodes.WOOFER_DN, heightDp = 62, textSizeSp = 16f, strokeHex = "#232A38", repeatable = true),
            actionButton("우퍼  ＋", "#141821", "#CBD5E1", "#334155", IrCodes.WOOFER_UP, heightDp = 62, textSizeSp = 16f, strokeHex = "#232A38", repeatable = true)
        ))

        // Section: Extra
        root.addView(sectionLabel("부가 기능"))
        root.addView(row(
            actionButton("사운드 효과", "#141821", "#CBD5E1", "#334155", IrCodes.SOUND_FX, heightDp = 60, textSizeSp = 14f, strokeHex = "#232A38"),
            actionButton("재생 / 정지", "#141821", "#CBD5E1", "#334155", IrCodes.PLAY_PAUSE, heightDp = 60, textSizeSp = 14f, strokeHex = "#232A38"),
            actionButton("BT 전원", "#141821", "#CBD5E1", "#334155", IrCodes.BT_POWER, heightDp = 60, textSizeSp = 14f, strokeHex = "#232A38")
        ))

        // Subtle footer tip
        root.addView(TextView(this).apply {
            text = "광고 없음 · 네트워크 권한 없음 · Samsung AH59-02692 (38kHz)"
            setTextColor(Color.parseColor("#475569"))
            textSize = 11f
            gravity = Gravity.CENTER
            setPadding(0, dp(16), 0, 0)
        })

        scroll.addView(root)
        setContentView(scroll)
    }

    override fun onPause() {
        super.onPause()
        stopRepeat()
    }

    private fun sectionLabel(label: String): TextView = TextView(this).apply {
        text = label
        setTextColor(Color.parseColor("#64748B"))
        textSize = 12f
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(4), dp(14), 0, dp(8))
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
    }

    private fun row(vararg views: View): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        isBaselineAligned = false
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(10) }
        views.forEachIndexed { idx, v ->
            val h = v.layoutParams?.height ?: LinearLayout.LayoutParams.WRAP_CONTENT
            val lp = LinearLayout.LayoutParams(0, h, 1f).apply {
                if (idx > 0) leftMargin = dp(8)
            }
            addView(v, lp)
        }
    }

    private fun actionButton(
        label: String,
        bgHex: String,
        fgHex: String,
        rippleHex: String,
        code: IntArray,
        heightDp: Int = 64,
        textSizeSp: Float = 15f,
        strokeHex: String? = null,
        repeatable: Boolean = false
    ): TextView {
        val content = roundRect(bgHex, 18f, strokeHex = strokeHex, strokeDp = 1)
        val ripple = RippleDrawable(ColorStateList.valueOf(Color.parseColor(rippleHex)), content, null)
        val displayName = label.replace('\n', ' ').replace("  ", " ")

        return TextView(this).apply {
            text = label
            setTextColor(Color.parseColor(fgHex))
            textSize = textSizeSp
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = ripple
            includeFontPadding = false
            setPadding(dp(4), dp(4), dp(4), dp(4))
            setLineSpacing(dp(2).toFloat(), 1f)
            minHeight = dp(heightDp)
            isClickable = true
            isFocusable = true
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(heightDp)
            )

            if (repeatable) {
                setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            v.isPressed = true
                            sendIr(displayName, code)
                            startRepeat(displayName, code)
                            true
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            v.isPressed = false
                            stopRepeat()
                            true
                        }
                        else -> false
                    }
                }
            } else {
                setOnClickListener {
                    sendIr(displayName, code)
                }
            }
        }
    }

    private fun startRepeat(label: String, code: IntArray) {
        stopRepeat()
        val r = object : Runnable {
            override fun run() {
                sendIr(label, code)
                repeatHandler.postDelayed(this, 190L)
            }
        }
        repeatRunnable = r
        repeatHandler.postDelayed(r, 420L)
    }

    private fun stopRepeat() {
        repeatRunnable?.let { repeatHandler.removeCallbacks(it) }
        repeatRunnable = null
    }

    private fun sendIr(label: String, code: IntArray) {
        vibrator?.vibrate(VibrationEffect.createOneShot(22, VibrationEffect.DEFAULT_AMPLITUDE))
        val mgr = ir
        if (mgr == null || !mgr.hasIrEmitter()) {
            statusDot.background = roundRect("#EF4444", 10f)
            statusText.text = "IR 센서 없음 (포코 F5에서 실행해 주세요)"
            statusText.setTextColor(Color.parseColor("#FCA5A5"))
            return
        }
        try {
            mgr.transmit(IrCodes.FREQ_HZ, IrCodes.withRepeat(code))
            statusDot.background = roundRect("#22C55E", 10f)
            statusText.text = "전송됨 · $label"
            statusText.setTextColor(Color.parseColor("#86EFAC"))
        } catch (e: Exception) {
            statusDot.background = roundRect("#F59E0B", 10f)
            statusText.text = "전송 오류: ${e.message}"
            statusText.setTextColor(Color.parseColor("#FCD34D"))
        }
    }

    private fun roundRect(
        fillHex: String,
        radiusDp: Float,
        strokeHex: String? = null,
        strokeDp: Int = 0
    ): GradientDrawable = GradientDrawable().apply {
        setColor(Color.parseColor(fillHex))
        cornerRadius = dp(radiusDp.toInt()).toFloat()
        if (strokeHex != null && strokeDp > 0) {
            setStroke(dp(strokeDp), Color.parseColor(strokeHex))
        }
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
}
