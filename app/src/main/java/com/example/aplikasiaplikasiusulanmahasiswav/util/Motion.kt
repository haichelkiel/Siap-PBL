package com.example.aplikasiaplikasiusulanmahasiswav.util

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.os.Build
import android.provider.Settings
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.ImageView
import android.widget.TextView
import androidx.interpolator.view.animation.FastOutSlowInInterpolator
import com.example.aplikasiaplikasiusulanmahasiswav.R
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.button.MaterialButton
import com.google.android.material.progressindicator.CircularProgressIndicatorSpec
import com.google.android.material.progressindicator.IndeterminateDrawable

/**
 * Helper animasi terpadu SIAP-PBL.
 * Semua animasi menggunakan Material interpolator (FastOutSlowIn), durasi 200-400 ms,
 * dapat dibatalkan saat interaksi cepat, dan menghormati Animator Duration Scale = 0.
 */
object Motion {

    val standardInterpolator = FastOutSlowInInterpolator()
    private val overshootInterpolator = OvershootInterpolator(1.4f)

    fun areAnimationsEnabled(context: Context): Boolean {
        val scale = try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        } catch (_: Exception) {
            1f
        }
        if (scale <= 0f) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ValueAnimator.areAnimatorsEnabled()
        } else {
            true
        }
    }

    fun cancelMotion(view: View) {
        view.animate().cancel()
        (view.getTag(R.id.tag_motion_animator) as? Animator)?.cancel()
        view.setTag(R.id.tag_motion_animator, null)
    }

    /**
     * Transisi crossfade + sedikit slide Y antar halaman di showView().
     * Selalu membatalkan animator berjalan agar aman saat user berpindah tab dengan cepat.
     */
    fun switchPages(incoming: View, allPages: List<View>) {
        val animate = areAnimationsEnabled(incoming.context)
        val slideOffset = 12f * incoming.resources.displayMetrics.density

        for (page in allPages) {
            val wasVisible = page.visibility == View.VISIBLE && page.alpha > 0.01f
            cancelMotion(page)

            if (page === incoming) {
                if (!animate) {
                    page.visibility = View.VISIBLE
                    page.alpha = 1f
                    page.translationY = 0f
                    continue
                }
                if (page.visibility == View.VISIBLE && page.alpha >= 0.99f && page.translationY == 0f) {
                    continue
                }
                page.visibility = View.VISIBLE
                page.alpha = 0f
                page.translationY = slideOffset

                val anim = AnimatorSet().apply {
                    playTogether(
                        ObjectAnimator.ofFloat(page, View.ALPHA, 0f, 1f),
                        ObjectAnimator.ofFloat(page, View.TRANSLATION_Y, slideOffset, 0f)
                    )
                    duration = 260L
                    interpolator = standardInterpolator
                }
                page.setTag(R.id.tag_motion_animator, anim)
                anim.start()
            } else {
                if (!animate || !wasVisible) {
                    page.visibility = View.GONE
                    page.alpha = 1f
                    page.translationY = 0f
                } else {
                    val outAnim = ObjectAnimator.ofFloat(page, View.ALPHA, page.alpha, 0f).apply {
                        duration = 200L
                        interpolator = standardInterpolator
                        addListener(object : AnimatorListenerAdapter() {
                            private var cancelled = false
                            override fun onAnimationCancel(animation: Animator) {
                                cancelled = true
                            }

                            override fun onAnimationEnd(animation: Animator) {
                                page.alpha = 1f
                                page.translationY = 0f
                                if (!cancelled) {
                                    page.visibility = View.GONE
                                }
                            }
                        })
                    }
                    page.setTag(R.id.tag_motion_animator, outAnim)
                    outAnim.start()
                }
            }
        }
    }
}

/**
 * Animasi muncul bertahap (staggered fade + slide up) untuk item daftar dan kartu statistik.
 * Maksimal [maxAnimated] item pertama yang beranimasi agar list panjang tetap responsif.
 */
fun ViewGroup.staggerChildren(
    maxAnimated: Int = 10,
    delayStepMs: Long = 50L,
    durationMs: Long = 280L
) {
    val animate = Motion.areAnimationsEnabled(context)
    val slideY = 16f * resources.displayMetrics.density

    for (i in 0 until childCount) {
        val child = getChildAt(i)
        Motion.cancelMotion(child)

        if (!animate || i >= maxAnimated) {
            child.alpha = 1f
            child.translationY = 0f
            continue
        }

        child.alpha = 0f
        child.translationY = slideY

        val anim = AnimatorSet().apply {
            playTogether(
                ObjectAnimator.ofFloat(child, View.ALPHA, 0f, 1f),
                ObjectAnimator.ofFloat(child, View.TRANSLATION_Y, slideY, 0f)
            )
            startDelay = i * delayStepMs
            duration = durationMs
            interpolator = Motion.standardInterpolator
        }
        child.setTag(R.id.tag_motion_animator, anim)
        anim.start()
    }
}

/**
 * Efek tekan skala (0.96 saat ditekan, kembali ke 1.0 saat dilepas) tanpa mengganggu klik & ripple.
 */
@SuppressLint("ClickableViewAccessibility")
fun View.pressScale(scaleDown: Float = 0.96f) {
    if (getTag(R.id.tag_press_scale_attached) == true) return
    setTag(R.id.tag_press_scale_attached, true)

    setOnTouchListener { v, event ->
        if (!v.isEnabled || !Motion.areAnimationsEnabled(v.context)) {
            if (v.scaleX != 1f || v.scaleY != 1f) {
                v.scaleX = 1f
                v.scaleY = 1f
            }
            return@setOnTouchListener false
        }

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                v.animate().cancel()
                v.animate()
                    .scaleX(scaleDown)
                    .scaleY(scaleDown)
                    .setDuration(90L)
                    .setInterpolator(Motion.standardInterpolator)
                    .start()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                v.animate().cancel()
                v.animate()
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(150L)
                    .setInterpolator(Motion.standardInterpolator)
                    .start()
            }
        }
        false
    }
}

/**
 * Mengganti teks hero dengan animasi fade + slide out lalu fade + slide in.
 */
fun TextView.swapTextAnimated(newText: CharSequence) {
    Motion.cancelMotion(this)
    if (!Motion.areAnimationsEnabled(context)) {
        text = newText
        alpha = 1f
        translationY = 0f
        return
    }

    val offset = 10f * resources.displayMetrics.density
    val outAnim = AnimatorSet().apply {
        playTogether(
            ObjectAnimator.ofFloat(this@swapTextAnimated, View.ALPHA, alpha, 0f),
            ObjectAnimator.ofFloat(this@swapTextAnimated, View.TRANSLATION_Y, 0f, -offset)
        )
        duration = 180L
        interpolator = Motion.standardInterpolator
        addListener(object : AnimatorListenerAdapter() {
            private var cancelled = false
            override fun onAnimationCancel(animation: Animator) {
                cancelled = true
                alpha = 1f
                translationY = 0f
            }

            override fun onAnimationEnd(animation: Animator) {
                if (cancelled) return
                text = newText
                translationY = offset
                val inAnim = AnimatorSet().apply {
                    playTogether(
                        ObjectAnimator.ofFloat(this@swapTextAnimated, View.ALPHA, 0f, 1f),
                        ObjectAnimator.ofFloat(this@swapTextAnimated, View.TRANSLATION_Y, offset, 0f)
                    )
                    duration = 220L
                    interpolator = Motion.standardInterpolator
                }
                setTag(R.id.tag_motion_animator, inAnim)
                inAnim.start()
            }
        })
    }
    setTag(R.id.tag_motion_animator, outAnim)
    outAnim.start()
}

/**
 * Animasi bounce ringan pada ikon item BottomNavigationView yang dipilih.
 */
fun BottomNavigationView.bounceSelectedIcon(itemId: Int) {
    if (!Motion.areAnimationsEnabled(context)) return
    val itemView = findViewById<View>(itemId) ?: return
    val iconView = itemView.findViewById<View>(com.google.android.material.R.id.navigation_bar_item_icon_view)
        ?: itemView

    Motion.cancelMotion(iconView)
    val bounceX = PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.18f, 0.96f, 1f)
    val bounceY = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.18f, 0.96f, 1f)
    val anim = ObjectAnimator.ofPropertyValuesHolder(iconView, bounceX, bounceY).apply {
        duration = 280L
        interpolator = Motion.standardInterpolator
    }
    iconView.setTag(R.id.tag_motion_animator, anim)
    anim.start()
}

private data class ButtonSavedState(
    val text: CharSequence?,
    val icon: Drawable?,
    val iconTint: ColorStateList?,
    val iconGravity: Int
)

/**
 * Mengubah MaterialButton menjadi indikator progres terintegrasi (atau mengembalikannya).
 */
fun MaterialButton.setLoading(isLoading: Boolean, loadingText: String? = null) {
    if (isLoading) {
        if (getTag(R.id.tag_button_saved_state) == null) {
            setTag(
                R.id.tag_button_saved_state,
                ButtonSavedState(text, icon, iconTint, iconGravity)
            )
        }
        isEnabled = false
        if (loadingText != null) text = loadingText

        val density = resources.displayMetrics.density
        val spec = CircularProgressIndicatorSpec(context, null, 0, com.google.android.material.R.style.Widget_Material3_CircularProgressIndicator_ExtraSmall).apply {
            indicatorSize = (18f * density).toInt()
            trackThickness = (2.5f * density).toInt().coerceAtLeast(2)
            indicatorColors = intArrayOf(currentTextColor)
        }
        val spinner = IndeterminateDrawable.createCircularDrawable(context, spec)
        icon = spinner
        iconTint = ColorStateList.valueOf(currentTextColor)
        iconGravity = MaterialButton.ICON_GRAVITY_TEXT_START
        spinner.start()
    } else {
        (icon as? IndeterminateDrawable<*>)?.stop()
        val saved = getTag(R.id.tag_button_saved_state) as? ButtonSavedState
        if (saved != null) {
            text = saved.text
            icon = saved.icon
            iconTint = saved.iconTint
            iconGravity = saved.iconGravity
            setTag(R.id.tag_button_saved_state, null)
        }
        isEnabled = true
    }
}

/**
 * Denyut alpha untuk placeholder skeleton tanpa library eksternal.
 */
fun View.startSkeletonPulse() {
    stopSkeletonPulse()
    if (!Motion.areAnimationsEnabled(context)) {
        alpha = 0.7f
        return
    }
    val pulse = ObjectAnimator.ofFloat(this, View.ALPHA, 0.4f, 1f).apply {
        duration = 750L
        repeatMode = ValueAnimator.REVERSE
        repeatCount = ValueAnimator.INFINITE
        interpolator = Motion.standardInterpolator
    }
    setTag(R.id.tag_skeleton_animator, pulse)
    pulse.start()
}

fun View.stopSkeletonPulse() {
    (getTag(R.id.tag_skeleton_animator) as? Animator)?.cancel()
    setTag(R.id.tag_skeleton_animator, null)
    alpha = 1f
}

/**
 * Efek getar horizontal singkat pada field yang gagal validasi.
 */
fun View.shakeError() {
    Motion.cancelMotion(this)
    if (!Motion.areAnimationsEnabled(context)) return
    val d = resources.displayMetrics.density
    val anim = ObjectAnimator.ofFloat(
        this,
        View.TRANSLATION_X,
        0f, -10f * d, 10f * d, -8f * d, 8f * d, -4f * d, 4f * d, 0f
    ).apply {
        duration = 360L
        interpolator = Motion.standardInterpolator
    }
    setTag(R.id.tag_motion_animator, anim)
    anim.start()
}

/**
 * Animasi ikon centang kecil saat aksi simpan berhasil.
 */
fun ImageView.animateSuccessCheck(autoHideDelayMs: Long = 1600L) {
    Motion.cancelMotion(this)
    visibility = View.VISIBLE
    if (!Motion.areAnimationsEnabled(context)) {
        alpha = 1f
        scaleX = 1f
        scaleY = 1f
        if (autoHideDelayMs > 0L) {
            postDelayed({ visibility = View.GONE }, autoHideDelayMs)
        }
        return
    }

    alpha = 0f
    scaleX = 0.4f
    scaleY = 0.4f
    val popIn = AnimatorSet().apply {
        playTogether(
            ObjectAnimator.ofFloat(this@animateSuccessCheck, View.ALPHA, 0f, 1f),
            ObjectAnimator.ofFloat(this@animateSuccessCheck, View.SCALE_X, 0.4f, 1f),
            ObjectAnimator.ofFloat(this@animateSuccessCheck, View.SCALE_Y, 0.4f, 1f)
        )
        duration = 280L
        interpolator = OvershootInterpolator(1.6f)
        addListener(object : AnimatorListenerAdapter() {
            override fun onAnimationEnd(animation: Animator) {
                if (autoHideDelayMs > 0L) {
                    val fadeOut = ObjectAnimator.ofFloat(this@animateSuccessCheck, View.ALPHA, 1f, 0f).apply {
                        startDelay = autoHideDelayMs
                        duration = 220L
                        interpolator = Motion.standardInterpolator
                        addListener(object : AnimatorListenerAdapter() {
                            override fun onAnimationEnd(animation: Animator) {
                                visibility = View.GONE
                                alpha = 1f
                            }
                        })
                    }
                    setTag(R.id.tag_motion_animator, fadeOut)
                    fadeOut.start()
                }
            }
        })
    }
    setTag(R.id.tag_motion_animator, popIn)
    popIn.start()
}

/**
 * Menampilkan Dialog / AlertDialog dengan animasi masuk fade + scale ringan.
 */
fun <T : Dialog> T.showWithMotion(): T {
    setOnShowListener {
        val target = window?.decorView?.findViewById<View>(android.R.id.content) ?: window?.decorView
        if (target != null && Motion.areAnimationsEnabled(context)) {
            target.alpha = 0f
            target.scaleX = 0.92f
            target.scaleY = 0.92f
            target.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(240L)
                .setInterpolator(Motion.standardInterpolator)
                .start()
        }
    }
    show()
    return this
}
