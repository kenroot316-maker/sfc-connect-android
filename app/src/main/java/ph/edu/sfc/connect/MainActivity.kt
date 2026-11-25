package ph.edu.sfc.connect

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

const val APP_NAME = "SFC Connect"

private val SfcBrown = Color(0xFF4A3024)
private val SfcIvory = Color(0xFFF7F2E9)
private val SfcGold = Color(0xFFC6A15B)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = SfcGold,
                    secondary = SfcGold,
                    background = SfcBrown,
                    surface = SfcBrown,
                    onPrimary = SfcBrown,
                    onBackground = SfcIvory,
                    onSurface = SfcIvory
                )
            ) {
                SfcConnectWelcome()
            }
        }
    }
}

@Composable
private fun SfcConnectWelcome() {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = SfcIvory
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .width(54.dp)
                    .height(5.dp)
                    .background(SfcGold, RoundedCornerShape(50))
            )
            Spacer(Modifier.height(28.dp))
            Text(
                text = "SAINT FRANCIS COLLEGE",
                color = SfcBrown.copy(alpha = 0.72f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "SFC Connect",
                color = SfcBrown,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = "One community. Connected.",
                color = SfcBrown.copy(alpha = 0.78f),
                fontSize = 17.sp
            )
            Spacer(Modifier.height(28.dp))
            Text(
                text = "Your school companion is taking shape.",
                color = SfcBrown,
                fontSize = 14.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Secure access for students, faculty, families, and school administrators.",
                color = SfcBrown.copy(alpha = 0.72f),
                fontSize = 13.sp,
                lineHeight = 20.sp
            )
        }
    }
}
