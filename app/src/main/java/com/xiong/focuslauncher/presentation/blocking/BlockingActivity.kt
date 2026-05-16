package com.xiong.focuslauncher.presentation.blocking

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.xiong.focuslauncher.presentation.focus.FocusViewModel
import com.xiong.focuslauncher.ui.theme.FocusLauncherTheme

private val motivationalQuotes = listOf(
    "The secret of getting ahead is getting started." to "Mark Twain",
    "Focus on being productive instead of busy." to "Tim Ferriss",
    "It's not that I'm so smart, it's just that I stay with problems longer." to "Albert Einstein",
    "The successful warrior is the average man, with laser-like focus." to "Bruce Lee",
    "Concentrate all your thoughts upon the work at hand." to "Alexander Graham Bell",
    "Where focus goes, energy flows." to "Tony Robbins",
    "You can't depend on your eyes when your imagination is out of focus." to "Mark Twain",
    "Stay focused, go after your dreams and keep moving toward your goals." to "LL Cool J",
    "The main thing is to keep the main thing the main thing." to "Stephen Covey",
    "Lack of direction, not lack of time, is the problem." to "Zig Ziglar",
    "Do what you have to do until you can do what you want to do." to "Oprah Winfrey",
    "Your focus determines your reality." to "Qui-Gon Jinn",
    "The only way to do great work is to love what you do." to "Steve Jobs",
    "Success is not final, failure is not fatal: it is the courage to continue that counts." to "Winston Churchill",
    "Discipline is the bridge between goals and accomplishment." to "Jim Rohn"
)

class BlockingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val blockedPackage = intent.getStringExtra("blocked_package") ?: ""

        setContent {
            FocusLauncherTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    BlockingScreen(
                        blockedPackage = blockedPackage,
                        onDismiss = { finish() }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlockingScreen(
    blockedPackage: String,
    onDismiss: () -> Unit,
    viewModel: FocusViewModel = viewModel()
) {
    val remainingTime by viewModel.remainingTime.collectAsState()
    val quote = remember { motivationalQuotes.random() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Stay Focused") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Motivational quote
            Text(
                text = "\"${quote.first}\"",
                style = MaterialTheme.typography.headlineSmall,
                fontStyle = FontStyle.Italic,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "— ${quote.second}",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.End,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(48.dp))

            // Time remaining
            Text(
                text = "Time remaining",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = viewModel.formatTime(remainingTime),
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Spacer(modifier = Modifier.height(48.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Go Home")
            }
        }
    }
}
