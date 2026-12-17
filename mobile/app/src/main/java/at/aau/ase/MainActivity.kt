package at.aau.ase

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import at.aau.ase.ui.theme.MobileTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import at.aau.ase.BuildConfig;

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MobileTheme {
                PingBackendScreen()
            }
        }
    }
}

@Composable
fun PingBackendScreen() {
  var status by remember { mutableStateOf("Connecting...") }

  LaunchedEffect(Unit) {
    status = if(pingBackend()) {
      "Ok"
    } else {
      "Unreachable"
    }
  }

  val color = when(status) {
    "Ok" -> Color(0xFF00FF00)
    "Unreachable" -> Color(0xFFFF0000)
    else -> MaterialTheme.colorScheme.onBackground
  }

  Surface(modifier = Modifier.fillMaxSize()) {
    Box(
      modifier = Modifier.fillMaxSize(),
      contentAlignment = Alignment.Center
    ) {
      Text(
        text = status,
        color = color,
        fontSize = 32.sp
      )
    }
  }
}

suspend fun pingBackend(): Boolean =
  withContext(Dispatchers.IO) {
    try {
      val backend_url = BuildConfig.BACKEND_URL
      val connection = URL("$backend_url/api/ping")
        .openConnection() as HttpURLConnection
      try {
          connection.requestMethod = "GET"
          connection.connectTimeout = 5000
          connection.readTimeout = 5000
          connection.instanceFollowRedirects = false
          connection.responseCode == 200
      }
      finally {
          connection.disconnect()
      }
    }
    catch (e: IOException) {
      false
    }
  }


