
package com.example.petcareaisys

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import android.view.animation.DecelerateInterpolator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class PawSpinActivity : AppCompatActivity() {

    private lateinit var wheel: PawSpinWheelView
    private lateinit var btnSpin: Button
    private lateinit var txtResult: TextView
    private lateinit var txtDailySpin:
            TextView

    private lateinit var preferences:
            android.content.SharedPreferences

    private var isSpinning = false

    private val rewards = listOf(

        "🎾 PLAYTIME PARTY!\nYour mission: Spend 10 fun minutes playing with your pet. Let the games begin! 🐶",

        "⚡ ZOOMIES CHALLENGE!\nGive your furry friend a fun play session with their favourite toy. 🐾",

        "🧠 PET GENIUS FACT!\nCats use their whiskers to sense nearby spaces. Pretty amazing! 🐱",

        "🚶 WALK ADVENTURE!\nEnjoy a safe and enjoyable walk with your pet. 🌳",

        "🧸 TOY EXPLORER!\nBring out a favourite toy and enjoy a little play adventure! 🎉",

        "💗 CUDDLE MOMENT!\nGive your pet some gentle attention and quality time today. 🥰",

        "🎓 SMART PAWS!\nTeach your pet a simple trick using patience and positive rewards. ⭐",

        "🦴 TREAT TIME!\nSurprise your pet with a suitable pet-friendly treat. 😋",

        "📸 MODEL PAWS!\nTake a cute photo of your pet today. 🌟",

        "🛁 FRESH & FABULOUS!\nGive your pet a gentle grooming session if they enjoy it. ✨",

        "🎁 MYSTERY SURPRISE!\nDiscover one new thing your pet enjoys today. 🐾",

        "🏆 PAW POWER!\nSpend some extra quality time with your furry friend. 💗"
    )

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

        btnSpin.setOnClickListener {
            startSpin()
        }
    }

    override fun onResume() {
        super.onResume()

        if (::preferences.isInitialized) {
            checkDailySpin()
        }
    }

    private fun getTodayDate(): String {
        return SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.US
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
                "🎉 You already had your PawSpin adventure today! Come back tomorrow for another surprise. 💗"

        } else {

            txtDailySpin.text =
                "⭐ Your daily surprise is waiting!"

            btnSpin.isEnabled = true

            btnSpin.text = "🎡 SPIN THE WHEEL!"

            txtResult.text =
                "✨ Your surprise will appear here. What will you get? 🐶"
        }
    }

    private fun startSpin() {

        if (isSpinning || !btnSpin.isEnabled) {
            return
        }

        isSpinning = true

        btnSpin.isEnabled = false

        btnSpin.text = "🎡 SPINNING... GOOD LUCK!"

        txtResult.text =
            "😲 Oooooh! Where will the wheel stop? Get ready! 🎉"

        val selectedIndex = Random.nextInt(rewards.size)

        val sweep = 360f / rewards.size

        val currentRotation = wheel.rotationAngle

        // Align selected segment with the top pointer.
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

        animator.duration = 7500L

        animator.interpolator =
            DecelerateInterpolator(2.5f)

        animator.addUpdateListener { animation ->

            wheel.rotationAngle =
                animation.animatedValue as Float
        }

        animator.addListener(
            object : AnimatorListenerAdapter() {

                override fun onAnimationEnd(animation: Animator) {

                    wheel.rotationAngle = finalRotation

                    txtResult.text = rewards[selectedIndex]

                    // Save today's spin only after animation finishes.
                    preferences.edit()
                        .putString(
                            "lastSpinDate",
                            getTodayDate()
                        )
                        .apply()

                    txtDailySpin.text =
                        "🎊 Surprise unlocked! See you tomorrow!"

                    btnSpin.text =
                        "🐾 COME BACK TOMORROW"

                    btnSpin.isEnabled = false

                    isSpinning = false
                }

                override fun onAnimationCancel(animation: Animator) {

                    isSpinning = false

                    checkDailySpin()
                }
            }
        )

        animator.start()
    }
}
