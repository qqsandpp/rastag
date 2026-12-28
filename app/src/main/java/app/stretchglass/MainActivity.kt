package app.stretchglass

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge

class MainActivity : ComponentActivity() {

    private lateinit var controller: Controller

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        controller = Controller(application)
        setContent { GlassTheme { App(controller) } }
    }

    override fun onResume() {
        super.onResume()
        controller.refresh()
    }

    override fun onDestroy() {
        controller.dispose()
        super.onDestroy()
    }
}
