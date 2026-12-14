package com.lamz.presentation.alarm_alert

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lamz.data.system.AlarmRingService
import com.lamz.data.system.AlarmTriggerPayload
import com.lamz.ui.theme.PengingatSholatTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AlarmAlertActivity : ComponentActivity() {

    private val viewModel: AlarmAlertViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureLockScreenBehavior()
        enableEdgeToEdge()

        AlarmTriggerPayload.fromIntent(intent)?.let { payload ->
            viewModel.onIntent(AlarmAlertIntent.Initialize(payload))
        }

        setContent {
            PengingatSholatTheme(darkTheme = true) {
                val uiState by viewModel.state.collectAsStateWithLifecycle()

                LaunchedEffect(Unit) {
                    viewModel.effect.collect { effect ->
                        when (effect) {
                            AlarmAlertEffect.StopRingServiceAndFinish -> {
                                startService(AlarmRingService.createStopIntent(this@AlarmAlertActivity))
                                finishAndRemoveTask()
                            }
                        }
                    }
                }

                AlarmAlertScreen(
                    state = uiState,
                    onIntent = viewModel::onIntent,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureLockScreenBehavior()
        AlarmTriggerPayload.fromIntent(intent)?.let { payload ->
            viewModel.onIntent(AlarmAlertIntent.Initialize(payload))
        }
    }

    private fun configureLockScreenBehavior() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        }
        @Suppress("DEPRECATION")
        window.addFlags(
            WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON,
        )
    }

    companion object {
        fun createIntent(
            context: Context,
            payload: AlarmTriggerPayload,
        ): Intent = Intent(context, AlarmAlertActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION
            payload.writeToIntent(this)
        }
    }
}
