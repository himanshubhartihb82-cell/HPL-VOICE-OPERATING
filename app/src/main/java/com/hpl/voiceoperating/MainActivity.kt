package com.hpl.voiceoperating

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import com.hpl.voiceoperating.ui.AppRoot
import com.hpl.voiceoperating.ui.HplTheme
import com.hpl.voiceoperating.ui.MainViewModel

class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { HplTheme { AppRoot(viewModel) } }
    }

    override fun onResume() {
        super.onResume()
        // The user may have changed permissions in system settings.
        viewModel.resumeTick.intValue++
    }
}
