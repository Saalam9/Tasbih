package com.tasbih.app
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

private val BG = 0xFF0E1714.toInt()
private val CARD = 0xFF1A2622.toInt()
private val TRACK = 0xFF22322D.toInt()
private val ACCENT = 0xFF2BB673.toInt()
private val GOLD = 0xFFD4AF37.toInt()
private val MUTED = 0xFF8FA39C.toInt()

class MainActivity : AppCompatActivity() {

    private val azkar = listOf(
        "سبحان الله", "الحمد لله", "الله أكبر",
        "لا إله إلا الله", "أستغفر الله", "اللهم صلِّ على محمد"
    )
    private val targets = listOf(33, 99, 100, 1000, 0) // 0 = بدون هدف

    private val prefs by lazy { getSharedPreferences("tasbih", MODE_PRIVATE) }
    private var zikrIndex = 0
    private var targetIndex = 0
    private var count = 0
    private var rounds = 0
    private var total = 0
    private var vibrationOn = true

    private lateinit var ring: RingView
    private lateinit var zikrText: TextView
    private lateinit var infoText: TextView
    private lateinit var targetButton: TextView
    private lateinit var vibrateButton: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        load()

        zikrText = TextView(this).apply {
            textSize = 30f
            setTextColor(GOLD)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setOnClickListener { nextZikr() }
        }

        val zikrHint = TextView(this).apply {
            text = "اضغط على الذكر لتغييره"
            textSize = 12f
            setTextColor(MUTED)
            gravity = Gravity.CENTER
        }

        ring = RingView(this).apply { setOnClickListener { increment() } }

        infoText = TextView(this).apply {
            textSize = 15f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        targetButton = pill { nextTarget() }
        vibrateButton = pill {
            vibrationOn = !vibrationOn
            save(); render()
        }
        val resetButton = pill { confirmReset() }.apply {
            text = "تصفير"
            setTextColor(0xFFFF6B6B.toInt())
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            listOf(targetButton, vibrateButton, resetButton).forEach {
                addView(it, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = dp(4); marginEnd = dp(4)
                })
            }
        }

        val keysHint = TextView(this).apply {
            text = "🔊 رفع الصوت: +1     🔉 خفض الصوت: −1"
            textSize = 13f
            setTextColor(MUTED)
            gravity = Gravity.CENTER
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(BG)
            addView(zikrText)
            addView(zikrHint)
            addView(ring, LinearLayout.LayoutParams(dp(280), dp(280)).apply {
                topMargin = dp(32); bottomMargin = dp(24)
            })
            addView(infoText)
            addView(row, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(28) })
            addView(keysHint, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(28) })
        }

        ViewCompat.setOnApplyWindowInsetsListener(root) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(dp(20) + bars.left, dp(20) + bars.top, dp(20) + bars.right, dp(20) + bars.bottom)
            insets
        }

        setContentView(root)
        render()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_VOLUME_UP -> {
                if (event.repeatCount == 0) increment()
                return true
            }
            KeyEvent.KEYCODE_VOLUME_DOWN -> {
                if (event.repeatCount == 0) decrement()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    private fun increment() {
        count++
        total++
        val target = targets[targetIndex]
        if (target > 0 && count >= target) {
            rounds++
            count = 0
            vibrate(400)
            Toast.makeText(this, "اكتملت دورة ✓", Toast.LENGTH_SHORT).show()
        } else {
            vibrate(25)
        }
        save(); render(); pulse()
    }

    private fun decrement() {
        if (count == 0) return
        count--
        if (total > 0) total--
        vibrate(15)
        save(); render()
    }

    private fun nextZikr() {
        save()
        zikrIndex = (zikrIndex + 1) % azkar.size
        count = prefs.getInt("count_$zikrIndex", 0)
        rounds = prefs.getInt("rounds_$zikrIndex", 0)
        save(); render()
    }

    private fun nextTarget() {
        targetIndex = (targetIndex + 1) % targets.size
        save(); render()
    }

    private fun confirmReset() {
        AlertDialog.Builder(this)
            .setTitle("تصفير")
            .setMessage("بدك تصفّر العداد والدورات لـ \"${azkar[zikrIndex]}\"؟")
            .setPositiveButton("نعم") { _, _ ->
                count = 0; rounds = 0
                save(); render()
            }
            .setNegativeButton("لا", null)
            .show()
    }

    private fun render() {
        zikrText.text = azkar[zikrIndex]
        ring.count = count
        ring.target = targets[targetIndex]
        ring.invalidate()
        infoText.text = "الدورات: $rounds    •    المجموع الكلي: $total"
        val t = targets[targetIndex]
        targetButton.text = if (t > 0) "الهدف: $t" else "بدون هدف"
        vibrateButton.text = if (vibrationOn) "الاهتزاز ✓" else "الاهتزاز ✗"
    }

    private fun pulse() {
        ring.animate().scaleX(0.95f).scaleY(0.95f).setDuration(60).withEndAction {
            ring.animate().scaleX(1f).scaleY(1f).setDuration(120).start()
        }.start()
    }

    @Suppress("DEPRECATION")
    private fun vibrate(ms: Long) {
        if (!vibrationOn) return
        val v = getSystemService(VIBRATOR_SERVICE) as Vibrator
        if (Build.VERSION.SDK_INT >= 26) {
            v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            v.vibrate(ms)
        }
    }

    private fun load() {
        zikrIndex = prefs.getInt("zikr", 0)
        targetIndex = prefs.getInt("target", 0)
        vibrationOn = prefs.getBoolean("vibration", true)
        total = prefs.getInt("total", 0)
        count = prefs.getInt("count_$zikrIndex", 0)
        rounds = prefs.getInt("rounds_$zikrIndex", 0)
    }

    private fun save() {
        prefs.edit()
            .putInt("zikr", zikrIndex)
            .putInt("target", targetIndex)
            .putBoolean("vibration", vibrationOn)
            .putInt("total", total)
            .putInt("count_$zikrIndex", count)
            .putInt("rounds_$zikrIndex", rounds)
            .apply()
    }

    private fun pill(onClick: () -> Unit) = TextView(this).apply {
        setTextColor(Color.WHITE)
        textSize = 14f
        gravity = Gravity.CENTER
        setPadding(dp(10), dp(12), dp(10), dp(12))
        background = GradientDrawable().apply {
            cornerRadius = dp(50).toFloat()
            setColor(CARD)
        }
        setOnClickListener { onClick() }
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}

class RingView(context: Context) : View(context) {
    var count = 0
    var target = 33

    private val track = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; color = TRACK; strokeCap = Paint.Cap.ROUND
    }
    private val progress = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; color = ACCENT; strokeCap = Paint.Cap.ROUND
    }
    private val numberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
    }
    private val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = MUTED; textAlign = Paint.Align.CENTER
    }
    private val rect = RectF()

    override fun onDraw(canvas: Canvas) {
        val stroke = width * 0.06f
        track.strokeWidth = stroke
        progress.strokeWidth = stroke
        val pad = stroke / 2 + 4
        rect.set(pad, pad, width - pad, height - pad)

        canvas.drawArc(rect, 0f, 360f, false, track)
        if (target > 0 && count > 0) {
            canvas.drawArc(rect, -90f, 360f * count / target, false, progress)
        }

        val cx = width / 2f
        val cy = height / 2f
        numberPaint.textSize = width * 0.25f
        val numberY = cy + numberPaint.textSize * 0.35f
        canvas.drawText(count.toString(), cx, numberY, numberPaint)

        subPaint.textSize = width * 0.06f
        val sub = if (target > 0) "من $target" else "بدون هدف"
        canvas.drawText(sub, cx, numberY + subPaint.textSize * 1.8f, subPaint)
    }
}
