package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalMyDayColors

@Composable
fun AcademicsPlaceholderScreen(modifier: Modifier = Modifier) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 620.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "BEU Academics",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Phase 1 mein Today, Habits & Streak live hain. Academics agle phases mein unlock honge:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item {
        PhasePreviewCard(
          phaseBadge = "PHASE 3",
          title = "Timetable, Alerts & 75% Attendance",
          description = "Weekly BEU class timetable, 15 min pehle alarm alerts, aur attendance tracker jo batayega kitni class bunk kar sakte ho ya attend karni padegi.",
          icon = Icons.Filled.Schedule,
        )
      }

      item {
        PhasePreviewCard(
          phaseBadge = "PHASE 5",
          title = "Syllabus, Ask AI & YouTube",
          description = "Semester & subject-wise syllabus checklist, topic pe Ask AI (Gemini) aur YouTube search shortcuts.",
          icon = Icons.Filled.MenuBook,
        )
      }

      item {
        PhasePreviewCard(
          phaseBadge = "PHASE 5",
          title = "PYQ PDFs, GATE Prep & Holidays",
          description = "Apne offline PYQ/notes PDFs import aur view karo, GATE checklist, exam countdown, aur BEU Results/Notices links.",
          icon = Icons.Filled.PictureAsPdf,
        )
      }

      item {
        PhasePreviewCard(
          phaseBadge = "PHASE 5",
          title = "SGPA & CGPA Calculator",
          description = "Editable credits aur grade points ke saath instant BEU SGPA/CGPA calculation.",
          icon = Icons.Filled.Calculate,
        )
      }
    }
  }
}

@Composable
fun InboxPlaceholderScreen(modifier: Modifier = Modifier) {
  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 620.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = "WhatsApp Inbox",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Phase 4 mein smart notification-based class & notice detector aayega:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item {
        PhasePreviewCard(
          phaseBadge = "PHASE 4",
          title = "Sirf Selected College Groups",
          description = "NotificationListenerService sirf tumhare choose kiye hue WhatsApp groups ko padhega — baaki sab chats completely ignore.",
          icon = Icons.Filled.NotificationsActive,
        )
      }

      item {
        PhasePreviewCard(
          phaseBadge = "PHASE 4",
          title = "Hinglish + Hindi + English Parser",
          description = "\"Kal 10 baje DBMS ki class hogi room 204\" jaise messages se subject, time, room aur cancel/reschedule auto-detect hoga.",
          icon = Icons.Filled.AutoAwesome,
        )
      }

      item {
        PhasePreviewCard(
          phaseBadge = "PHASE 4",
          title = "Confirm -> Timetable & Today",
          description = "Confirm karte hi class Today list aur Timetable mein add hoke reminder set ho jayega. Share to MyDay bhi milega.",
          icon = Icons.Filled.EventAvailable,
        )
      }
    }
  }
}

@Composable
private fun PhasePreviewCard(
  phaseBadge: String,
  title: String,
  description: String,
  icon: ImageVector,
) {
  val extended = LocalMyDayColors.current
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, extended.cardBorder),
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalAlignment = Alignment.Top,
    ) {
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.size(44.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(22.dp),
          )
        }
      }
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(6.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
          Text(
            text = phaseBadge,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
          )
        }
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = description,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
