package com.juniordurval.microverse

import android.app.Activity
import android.os.Bundle
import android.app.AlertDialog
import android.text.InputFilter
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : Activity() {

    private lateinit var view: GameView
    private lateinit var root: FrameLayout
    private var banner: AdView? = null
    private var ads: Ads? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        view = GameView(this)
        root = FrameLayout(this)
        root.addView(
            view,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        // Banner solo en el menu: durante la partida no se interrumpe nunca.
        try {
            val prefs = Prefs(this)
            val manager = Ads(this, prefs)
            manager.init()
            ads = manager
            view.ads = manager

            val ad = AdView(this)
            ad.adUnitId = AdIds.banner
            ad.setAdSize(AdSize.BANNER)
            val lp = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
            lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            ad.layoutParams = lp
            ad.visibility = View.GONE
            root.addView(ad)
            ad.loadAd(AdRequest.Builder().build())
            banner = ad
        } catch (t: Throwable) {
            banner = null
        }

        view.onRequestName = { askPlanetName() }

        view.onPhase = { phase ->
            banner?.visibility = when (phase) {
                Phase.MENU, Phase.SHOP, Phase.RECORDS, Phase.SKINS -> View.VISIBLE
                else -> View.GONE
            }
        }

        setContentView(root)

        val controller = WindowInsetsControllerCompat(window, view)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            view.setInsets(
                bars.top.toFloat(), bars.bottom.toFloat(),
                bars.left.toFloat(), bars.right.toFloat()
            )
            insets
        }
    }

    /** Ponerle nombre a tu planeta: cuesta poco y cambia el apego. */
    private fun askPlanetName() {
        try {
            val prefs = Prefs(this)
            val input = EditText(this)
            input.setText(prefs.planetName)
            input.hint = "El mundo de..."
            input.filters = arrayOf(InputFilter.LengthFilter(18))
            input.setSingleLine()
            AlertDialog.Builder(this)
                .setTitle("Nombre de tu planeta")
                .setView(input)
                .setPositiveButton("Guardar") { _, _ ->
                    prefs.planetName = input.text.toString()
                    hideBars()
                }
                .setNegativeButton("Cancelar") { d, _ -> d.dismiss(); hideBars() }
                .setOnDismissListener { hideBars() }
                .show()
        } catch (t: Throwable) {
        }
    }

    override fun onResume() {
        super.onResume()
        banner?.resume()
        ads?.preload()
        view.resume()
        hideBars()
    }

    override fun onPause() {
        banner?.pause()
        view.pause()
        super.onPause()
    }

    override fun onDestroy() {
        banner?.destroy()
        view.destroy()
        super.onDestroy()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideBars()
    }

    private fun hideBars() {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (!view.handleBack()) super.onBackPressed()
    }
}
