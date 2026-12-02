package com.example.buttonremapper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.buttonremapper.ui.RemapperApp
import com.example.buttonremapper.ui.RemapperViewModel
import com.example.buttonremapper.ui.theme.ButtonReMapperTheme

class MainActivity : ComponentActivity() {

    private val viewModel: RemapperViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        lifecycle.addObserver(
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    viewModel.refreshEnvironment()
                }
            }
        )

        setContent {
            ButtonReMapperTheme {
                RemapperApp(viewModel = viewModel)
            }
        }
    }
}
