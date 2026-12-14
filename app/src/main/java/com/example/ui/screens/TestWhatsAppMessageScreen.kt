package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.time.IstDate
import com.example.core.time.formatTime12Hr
import com.example.ui.theme.LocalMyDayColors
import com.example.ui.viewmodel.TestParserUiState

private val TEST_MESSAGE_PRESETS = listOf(
  "Class Hinglish" to "kal 10 baje DBMS ki class hogi room 204",
  "Lab Cancel" to "aaj 2:30 PM OS lab cancel ho gayi hai",
  "Reschedule" to "DBMS class shifted to 11:15 AM room 302",
  "Hindi Class" to "कल सुबह 9 बजे CN लेक्चर LT-2 में होगा",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TestWhatsAppMessageScreen(
  today: IstDate,
  geminiEnabled: Boolean,
  testParserState: TestParserUiState,
  onEnableGemini: () -> Unit,
  onRunParser: (message: String, forceGemini: Boolean) -> Unit,
  onAddResultToInbox: (sourceGroup: String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  val extended = LocalMyDayColors.current
  var messageInput by remember { mutableStateOf("") }
  var sourceGroup by remember { mutableStateOf("BEU CSE Group") }
  var showPrivacyDialog by remember { mutableStateOf(false) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = { Text("Test WhatsApp Message") },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("test_whatsapp_back")) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = "Back",
            )
          }
        },
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background,
        ),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier
          .widthIn(max = 600.dp)
          .fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item {
          Text(
            text = "Koi bhi English, Hindi ya Hinglish message paste karke check karo ki MyDay kya detect karta hai.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        item {
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            TEST_MESSAGE_PRESETS.forEach { (label, text) ->
              AssistChip(
                onClick = { messageInput = text },
                label = { Text(label) },
              )
            }
          }
        }

        item {
          OutlinedTextField(
            value = sourceGroup,
            onValueChange = { sourceGroup = it },
            label = { Text("Group Name (Test)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }

        item {
          OutlinedTextField(
            value = messageInput,
            onValueChange = { messageInput = it },
            label = { Text("WhatsApp message paste karo") },
            placeholder = { Text("e.g. kal 10 baje DBMS ki class hogi room 204") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("test_message_input"),
          )
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Button(
              onClick = { onRunParser(messageInput, false) },
              enabled = messageInput.trim().isNotEmpty(),
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("test_parse_rules_btn"),
            ) {
              Text("Parse Karo")
            }

            OutlinedButton(
              onClick = {
                if (geminiEnabled) {
                  onRunParser(messageInput, true)
                } else {
                  showPrivacyDialog = true
                }
              },
              enabled = messageInput.trim().isNotEmpty(),
              modifier = Modifier
                .height(48.dp)
                .testTag("test_parse_gemini_btn"),
            ) {
              Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.size(6.dp))
              Text("Gemini")
            }
          }
        }

        // Result Display
        item {
          when (testParserState) {
            is TestParserUiState.Idle -> Unit

            is TestParserUiState.Loading -> {
              Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.75.dp, extended.cardBorder),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                  Text("Gemini AI se message parse ho raha hai...", style = MaterialTheme.typography.bodyMedium)
                }
              }
            }

            is TestParserUiState.Parsed -> {
              val event = testParserState.event
              val parsedDateLabel = when (event.dateIso) {
                today.toIsoString() -> "Aaj (${event.dateIso})"
                today.plusDays(1).toIsoString() -> "Kal (${event.dateIso})"
                today.plusDays(2).toIsoString() -> "Parso (${event.dateIso})"
                else -> event.dateIso
              }
              val timeStr = formatTime12Hr(event.startMinuteOfDay / 60, event.startMinuteOfDay % 60)

              Card(
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("test_parsed_result_card"),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.75.dp, extended.success),
              ) {
                Column(
                  modifier = Modifier.padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = if (testParserState.parsedByGemini) {
                      "DETECTED VIA GEMINI AI"
                    } else {
                      "DETECTED ON-DEVICE (${event.confidenceLabel.uppercase()})"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = extended.success,
                  )
                  HorizontalDivider(thickness = 0.5.dp, color = extended.cardBorder)
                  ParsedFieldRow("Type", event.detectedType.label)
                  ParsedFieldRow("Subject", event.subject)
                  ParsedFieldRow("Date", parsedDateLabel)
                  ParsedFieldRow("Time", if (event.hasExplicitTime) timeStr else "$timeStr (default)")
                  ParsedFieldRow("Venue", event.venue.ifEmpty { "Mentioned nahi" })

                  Spacer(modifier = Modifier.height(4.dp))
                  Button(
                    onClick = {
                      onAddResultToInbox(sourceGroup)
                      onBack()
                    },
                    modifier = Modifier
                      .fillMaxWidth()
                      .testTag("test_add_to_inbox_btn"),
                  ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Inbox mein Add Karo")
                  }
                }
              }
            }

            is TestParserUiState.NoDetection -> {
              Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.75.dp, extended.cardBorder),
              ) {
                Text(
                  text = testParserState.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.padding(16.dp),
                )
              }
            }

            is TestParserUiState.Error -> {
              Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.error),
              ) {
                Text(
                  text = testParserState.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.error,
                  modifier = Modifier.padding(16.dp),
                )
              }
            }
          }
        }
      }
    }
  }

  if (showPrivacyDialog) {
    AlertDialog(
      onDismissRequest = { showPrivacyDialog = false },
      title = { Text("Privacy Warning: Gemini AI") },
      text = {
        Text(
          "Gemini parsing abhi OFF hai. Isko use karne par yeh message text Google Gemini servers par bheja jayega. Kya ON karke test karein?",
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onEnableGemini()
            showPrivacyDialog = false
            onRunParser(messageInput, true)
          },
        ) {
          Text("Haan, Parse Karo")
        }
      },
      dismissButton = {
        TextButton(onClick = { showPrivacyDialog = false }) {
          Text("Cancel")
        }
      },
    )
  }
}

@Composable
private fun ParsedFieldRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
