package com.example.mp3retrowidget

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView

/**
 * First-run disclosure for the notification access the widget needs to read the
 * active media session.
 *
 * Android has no runtime dialog for a NotificationListenerService: the only way
 * is the system settings list. Play asks for a clear, in-app explanation before
 * sending the user there, which is exactly what this screen does. It also stays
 * reachable from Settings ("¿Por qué este acceso?").
 */
class NotificationOnboardingActivity : Activity() {

    private lateinit var state: TextView
    private lateinit var title: TextView
    private lateinit var intro: TextView
    private lateinit var stepsHeader: TextView
    private lateinit var steps: TextView
    private lateinit var access: Button
    private lateinit var skip: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)

        state = findViewById(R.id.txtState)
        title = findViewById(R.id.txtTitle)
        intro = findViewById(R.id.txtIntro)
        stepsHeader = findViewById(R.id.txtStepsHeader)
        steps = findViewById(R.id.txtSteps)
        access = findViewById(R.id.btnAccess)
        skip = findViewById(R.id.btnSkip)

        access.setOnClickListener {
            if (NotificationAccess.isGranted(this)) {
                finishOnboarding()
            } else {
                NotificationAccess.openSettings(this)
            }
        }
        skip.setOnClickListener { finishOnboarding() }
    }

    override fun onResume() {
        super.onResume()
        render(NotificationAccess.isGranted(this))
    }

    /** Back while undecided counts as "ahora no", so we do not nag every launch. */
    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        finishOnboarding()
    }

    private fun render(granted: Boolean) {
        if (granted) {
            state.setText(R.string.onboarding_state_on)
            state.setTextColor(0xFF8FDDA0.toInt())
            title.setText(R.string.onboarding_granted_title)
            intro.setText(R.string.onboarding_granted_body)
            stepsHeader.visibility = View.GONE
            steps.visibility = View.GONE
            access.setText(R.string.onboarding_continue)
            skip.visibility = View.GONE
        } else {
            state.setText(R.string.onboarding_state_off)
            state.setTextColor(0xFFFFCC80.toInt())
            title.setText(R.string.onboarding_title)
            intro.setText(R.string.onboarding_intro)
            stepsHeader.visibility = View.VISIBLE
            steps.visibility = View.VISIBLE
            access.setText(R.string.onboarding_open_settings)
            skip.visibility = View.VISIBLE
        }
    }

    private fun finishOnboarding() {
        WidgetPrefs.setOnboardingDone(this, true)
        finish()
    }
}
