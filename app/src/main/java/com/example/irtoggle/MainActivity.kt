package com.example.irtoggle

import android.content.Context
import android.content.Intent
import android.hardware.ConsumerIrManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.irtoggle.ui.theme.IRToggleTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            IRToggleTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ControllerScreen()
                }
            }
        }
    }
}

@Composable
fun ControllerScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val hasIrBlaster = remember {
        (context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager)?.hasIrEmitter() == true
    }
    // This state is now just for the UI, the service runs independently
    var isServiceActive by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (hasIrBlaster) {
            Text(text = "IR Blaster Service is ${if (isServiceActive) "ON" else "OFF"}")
            Spacer(modifier = Modifier.height(24.dp))

            Switch(
                checked = isServiceActive,
                onCheckedChange = { newCheckedState ->
                    isServiceActive = newCheckedState
                    if (newCheckedState) {
                        // Start the service
                        val intent = Intent(context, IRBlasterService::class.java)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            context.startForegroundService(intent)
                        } else {
                            context.startService(intent)
                        }
                    } else {
                        // Stop the service
                        val intent = Intent(context, IRBlasterService::class.java)
                        context.stopService(intent)
                    }
                }
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(text = "A notification will show while service is ON.")

        } else {
            Text(text = "No IR Blaster found on this device.")
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DefaultPreview() {
    IRToggleTheme {
        ControllerScreen()
    }
}