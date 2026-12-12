package com.example.petcareaisys

import android.animation.Animator
import android.animation.ValueAnimator
import android.os.Bundle
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class PawSpinActivity : AppCompatActivity() {

    private lateinit var wheel: PawSpinWheelView
    private lateinit var btnSpin: Button
    private lateinit var txtResult: TextView
    private lateinit var txtDailySpin: TextView

    private val rewards = listOf(
        "🎾 PLAYTIME PARTY!\nYour mission: Spend 10 fun minutes playing with your pet. Let the games begin! 🐶",

        "⚡ ZOOMIES CHALLENGE!\nGive your furry friend a fun play session with their favourite toy. Full of energy! 🐾",

        "🧠 PET GENIUS FACT!\nCats use their whiskers to sense nearby spaces. Pretty amazing, right? 🐱",

        "🚶 WALK ADVENTURE!\nIt's adventure time! Enjoy a safe, enjoyable walk with your pet. 🌳",

        "🧸 TOY EXPLORER!\nBring out a favourite toy and let your pet enjoy a little play adventure! 🎉",

        "💚 CUDDLE MOMENT!\nYour challenge: Give your pet some gentle attention and quality time today. 🥰",

        "🎓 SMART PAWS!\nTeach your pet a simple trick using patience and positive rewards. Brain power activated! ⭐",

        "🦴 TREAT TIME!\nSurprise your pet with a suitable pet-friendly treat. Remember: keep it safe and suitable! 😋",

        "📸 MODEL PAWS!\nTake a cute photo of your pet today. We need to see those superstar vibes! 🌟",

        "🛁 FRESH & FABULOUS!\nGive your pet a gentle grooming session if they enjoy it. Looking fresh! ✨",

        "🎁 MYSTERY SURPRISE!\nYour mission is to discover one new thing your pet enjoys today. Happy exploring! 🐾",

        "🏆 PAW POWER!\nYou unlocked today's special challenge! Spend some extra quality time with your furry friend. 💚"
    )

    private lateinit var preferences:
            android.content.SharedPreferences

    private var isSpinning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_paw_spin)

        wheel = findViewById(R.id.pawSpinWheel)
        btnSpin = findViewById(R.id.btnSpin)
        txtResult = findViewById(R.id.txtSpinResult)
        txtDailySpin = findViewById(R.id.txtDailySpin)

        preferences = getSharedPreferences(
            "PawSpinPreferences",
            MODE_PRIVATE
        )

        checkDailySpin()

        btnSpin.setOnClickListener {
            startSpin()
        }
    }

    private fun getTodayDate(): String {
        return SimpleDateFormat(
            "yyyyMMdd",
            Locale.getDefault()
        ).format(Date())
    }

    private fun checkDailySpin() {

        val lastSpinDate = preferences.getString(
            "lastSpinDate",
            ""
        )

        if (lastSpinDate == getTodayDate()) {

            txtDailySpin.text =
                "🌟 Today's surprise has already been unlocked!"

            btnSpin.isEnabled = false
            btnSpin.text = "🐾 COME BACK TOMORROW"

            txtResult.text =
                "🎉 You already had your PawSpin adventure today! Come back tomorrow for another surprise. 💚"

        } else {

            txtDailySpin.text =
                "⭐ Your daily surprise is waiting!"

            btnSpin.isEnabled = true
            btnSpin.text = "🎡 SPIN THE WHEEL!"
        }
    }

    private fun startSpin() {

        if (isSpinning || !btnSpin.isEnabled) return

        isSpinning = true
        btnSpin.isEnabled = false
        btnSpin.text = "🎡 SPINNING... GOOD LUCK!"

        txtResult.text =
            "😲 Oooooh! Where will the wheel stop? Get ready for your surprise! 🎉"

        val selectedIndex = Random.nextInt(rewards.size)

        val currentRotation = wheel.rotationAngle
        val sweep = 360f / rewards.size

        // Align the selected section with the top pointer.
        val targetAngle =
            (270f - (selectedIndex * sweep + sweep / 2f) + 360f) % 360f

        val currentNormalized =
            ((currentRotation % 360f) + 360f) % 360f

        val extraRotation =
            (targetAngle - currentNormalized + 360f) % 360f

        val finalRotation =
            currentRotation + (360f * 7f) + extraRotation

        val animator = ValueAnimator.ofFloat(
            currentRotation,
            finalRotation
        )

        // Long spin: fast at first, then gradually slows down.
        animator.duration = 7500L
        animator.interpolator = DecelerateInterpolator(2.5f)

        animator.addUpdateListener { animation ->
            wheel.rotationAngle =
                animation.animatedValue as Float
        }

        animator.addListener(
            object : Animator.AnimatorListener {

                override fun onAnimationStart(animation: Animator) {
                    // Spin started.
                }

                override fun onAnimationEnd(animation: Animator) {

                    wheel.rotationAngle = finalRotation

                    txtResult.text = rewards[selectedIndex]

                    preferences.edit()
                        .putString(
                            "lastSpinDate",
                            getTodayDate()
                        )
                        .apply()

                    txtDailySpin.text =
                        "🎊 Surprise unlocked! See you tomorrow!"

                    btnSpin.text = "🐾 COME BACK TOMORROW"
                    btnSpin.isEnabled = false

                    isSpinning = false
                }

                override fun onAnimationCancel(animation: Animator) {
                    isSpinning = false
                    btnSpin.isEnabled = true
                    btnSpin.text = "🎡 SPIN THE WHEEL!"
                }

                override fun onAnimationRepeat(animation: Animator) {
                    // Not used.
                }
            }
        )

        animator.start()
    }
}