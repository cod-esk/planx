package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.time.IstDate
import com.example.core.time.formatTime12Hr
import com.example.data.local.entity.InboxEventType
import com.example.data.local.entity.InboxItemEntity
import com.example.data.local.entity.InboxStatus
import com.example.data.local.entity.WatchedGroupEntity
import com.example.domain.MyDayAppState
import com.example.notifications.NotificationHelper
import com.example.ui.theme.LocalMyDayColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InboxScreen(
  appState: MyDayAppState,
  shareFeedback: String?,
  onDismissShareFeedback: () -> Unit,
  onAddWatchedGroup: (String) -> Unit,
  onRemoveWatchedGroup: (Long) -> Unit,
  onToggleGeminiParsing: (Boolean) -> Unit,
  onConfirmInboxItem: (
    itemId: Long,
    type: InboxEventType,
    subject: String,
    dateIso: String,
    startMinute: Int,
    endMinute: Int,
    venue: String,
  ) -> Unit,
  onIgnoreInboxItem: (Long) -> Unit,
  onDeleteInboxItem: (Long) -> Unit,
  onOpenTestMessageScreen: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val extended = LocalMyDayColors.current
  val lifecycleOwner = LocalLifecycleOwner.current

  var listenerEnabled by remember {
    mutableStateOf(NotificationHelper.isNotificationListenerEnabled(context))
  }
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        listenerEnabled = NotificationHelper.isNotificationListenerEnabled(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  var groupInput by remember { mutableStateOf("") }
  var showPendingOnly by remember { mutableStateOf(true) }
  var showGeminiPrivacyDialog by remember { mutableStateOf(false) }
  var editingItem by remember { mutableStateOf<InboxItemEntity?>(null) }

  val pendingCount = remember(appState.inboxItems) {
    appState.inboxItems.count { it.status == InboxStatus.PENDING }
  }
  val visibleItems = remember(appState.inboxItems, showPendingOnly) {
    if (showPendingOnly) {
      appState.inboxItems.filter { it.status == InboxStatus.PENDING }
    } else {
      appState.inboxItems
    }
  }

  Box(
    modifier = modifier.fillMaxSize(),
    contentAlignment = Alignment.TopCenter,
  ) {
    LazyColumn(
      modifier = Modifier
        .widthIn(max = 620.dp)
        .fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Minimalist Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "WhatsApp Inbox",
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "Watched groups se class & notice detection",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          OutlinedButton(
            onClick = onOpenTestMessageScreen,
            modifier = Modifier.testTag("open_test_whatsapp_btn"),
          ) {
            Icon(
              imageVector = Icons.Filled.Science,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text("Test")
          }
        }
      }

      // Share feedback banner if user just shared text from WhatsApp
      if (shareFeedback != null) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(0.75.dp, extended.success),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = shareFeedback,
                style = MaterialTheme.typography.bodySmall,
                color = extended.success,
                modifier = Modifier.weight(1f),
              )
              IconButton(onClick = onDismissShareFeedback, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
              }
            }
          }
        }
      }

      // Notification Listener Permission Card
      item {
        ListenerPermissionCard(
          isEnabled = listenerEnabled,
          onOpenSettings = {
            runCatching {
              context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            }
          },
        )
      }

      // Watched Groups Card
      item {
        WatchedGroupsCard(
          groupInput = groupInput,
          onGroupInputChange = { groupInput = it },
          onAddGroup = {
            if (groupInput.trim().isNotEmpty()) {
              onAddWatchedGroup(groupInput)
              groupInput = ""
            }
          },
          watchedGroups = appState.watchedGroups,
          onRemoveGroup = onRemoveWatchedGroup,
        )
      }

      // Optional Gemini Parsing Toggle (OFF by default with explicit privacy warning)
      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.medium,
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(0.75.dp, extended.cardBorder),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = "Optional Gemini AI Parsing",
                style = MaterialTheme.typography.titleSmall,
              )
              Text(
                text = if (appState.profile.geminiParsingEnabled) {
                  "ON · Rule parser fail hone par Gemini fallback use hoga"
                } else {
                  "OFF (Default) · Sirf offline Hinglish/English rules active hain"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = appState.profile.geminiParsingEnabled,
              onCheckedChange = { wantEnable ->
                if (wantEnable) {
                  showGeminiPrivacyDialog = true
                } else {
                  onToggleGeminiParsing(false)
                }
              },
              modifier = Modifier.testTag("gemini_parsing_switch"),
            )
          }
        }
      }

      // Inbox Filter Row
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilterChip(
            selected = showPendingOnly,
            onClick = { showPendingOnly = true },
            label = { Text("Pending ($pendingCount)") },
            modifier = Modifier.testTag("inbox_filter_pending"),
          )
          FilterChip(
            selected = !showPendingOnly,
            onClick = { showPendingOnly = false },
            label = { Text("Sab (${appState.inboxItems.size})") },
            modifier = Modifier.testTag("inbox_filter_all"),
          )
        }
      }

      // Empty state or items
      if (visibleItems.isEmpty()) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(0.75.dp, extended.cardBorder),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.Share,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = if (showPendingOnly) "Koi pending item nahi" else "Inbox abhi khaali hai",
                  style = MaterialTheme.typography.titleSmall,
                )
              }
              Text(
                text = "Watched group pe koi class ya notice notification aayega toh yahan dikhega. Manual add karne ke liye WhatsApp message ko 'Share to MyDay' bhi kar sakte ho, ya upar 'Test' button se try karo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(visibleItems, key = { it.id }) { item ->
          InboxItemCard(
            item = item,
            today = appState.today,
            onConfirm = {
              onConfirmInboxItem(
                item.id,
                item.detectedType,
                item.subject,
                item.dateIso,
                item.startMinuteOfDay,
                item.endMinuteOfDay,
                item.venue,
              )
            },
            onEdit = { editingItem = item },
            onIgnore = { onIgnoreInboxItem(item.id) },
            onDelete = { onDeleteInboxItem(item.id) },
          )
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  // Privacy Warning Dialog before enabling Gemini parsing
  if (showGeminiPrivacyDialog) {
    AlertDialog(
      onDismissRequest = { showGeminiPrivacyDialog = false },
      title = { Text("Privacy Warning: Gemini AI") },
      text = {
        Text(
          "By default Gemini parsing OFF rehta hai. Isko ON karne par watched WhatsApp groups ke woh messages jo on-device rules se parse nahi ho paate, Google Gemini servers par bheje jaayenge.\n\n" +
            "Non-watched chats aur personal DMs kabhi read nahi kiye jaate. Kya aap Gemini AI fallback ON karna chahte hain?",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onToggleGeminiParsing(true)
            showGeminiPrivacyDialog = false
          },
          modifier = Modifier.testTag("confirm_enable_gemini_btn"),
        ) {
          Text("Haan, ON Karo")
        }
      },
      dismissButton = {
        TextButton(onClick = { showGeminiPrivacyDialog = false }) {
          Text("Cancel")
        }
      },
    )
  }

  // Edit Inbox Item Sheet
  editingItem?.let { item ->
    EditInboxItemSheet(
      item = item,
      today = appState.today,
      onDismiss = { editingItem = null },
      onConfirmEdited = { type, subject, dateIso, startMin, endMin, venue ->
        onConfirmInboxItem(item.id, type, subject, dateIso, startMin, endMin, venue)
        editingItem = null
      },
    )
  }
}

@Composable
private fun ListenerPermissionCard(
  isEnabled: Boolean,
  onOpenSettings: () -> Unit,
) {
  val extended = LocalMyDayColors.current
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(
      width = 0.75.dp,
      color = if (isEnabled) extended.cardBorder else MaterialTheme.colorScheme.primary,
    ),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector = if (isEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsOff,
          contentDescription = null,
          tint = if (isEnabled) extended.success else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = if (isEnabled) "Notification Listener Active" else "Notification Access Chahiye",
            style = MaterialTheme.typography.titleSmall,
          )
          Text(
            text = if (isEnabled) {
              "Sirf neeche diye watched WhatsApp groups read ho rahe hain. Reply ya modify kabhi nahi hota."
            } else {
              "WhatsApp group messages auto-detect karne ke liye Notification Access allow karo."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      OutlinedButton(
        onClick = onOpenSettings,
        modifier = Modifier.testTag("open_listener_settings_btn"),
      ) {
        Text(if (isEnabled) "Listener Settings" else "Permission Allow Karo")
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WatchedGroupsCard(
  groupInput: String,
  onGroupInputChange: (String) -> Unit,
  onAddGroup: () -> Unit,
  watchedGroups: List<WatchedGroupEntity>,
  onRemoveGroup: (Long) -> Unit,
) {
  val extended = LocalMyDayColors.current
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(0.75.dp, extended.cardBorder),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Watched WhatsApp Groups", style = MaterialTheme.typography.titleSmall)
        Text(
          text = "Exact WhatsApp group naam daalo (baaki sab chats aur apps completely ignore honge)",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = groupInput,
          onValueChange = onGroupInputChange,
          placeholder = { Text("jaise BEU CSE 5th Sem") },
          singleLine = true,
          modifier = Modifier
            .weight(1f)
            .testTag("watched_group_input"),
        )
        Button(
          onClick = onAddGroup,
          enabled = groupInput.trim().isNotEmpty(),
          modifier = Modifier
            .height(52.dp)
            .testTag("add_watched_group_btn"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = "Add group")
        }
      }

      if (watchedGroups.isEmpty()) {
        Text(
          text = "Abhi koi group watched nahi hai.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          watchedGroups.forEach { group ->
            InputChip(
              selected = false,
              onClick = { onRemoveGroup(group.id) },
              label = { Text(group.groupName) },
              trailingIcon = {
                Icon(
                  imageVector = Icons.Filled.Close,
                  contentDescription = "Remove ${group.groupName}",
                  modifier = Modifier.size(16.dp),
                )
              },
              modifier = Modifier.testTag("watched_group_chip_${group.id}"),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun InboxItemCard(
  item: InboxItemEntity,
  today: IstDate,
  onConfirm: () -> Unit,
  onEdit: () -> Unit,
  onIgnore: () -> Unit,
  onDelete: () -> Unit,
) {
  val extended = LocalMyDayColors.current
  val dateLabel = remember(item.dateIso, today) {
    when (item.dateIso) {
      today.toIsoString() -> "Aaj"
      today.plusDays(1).toIsoString() -> "Kal"
      today.plusDays(2).toIsoString() -> "Parso"
      else -> runCatching { IstDate.fromIsoString(item.dateIso).formatReadable() }.getOrDefault(item.dateIso)
    }
  }
  val timeRange = remember(item.startMinuteOfDay, item.endMinuteOfDay) {
    formatTime12Hr(item.startMinuteOfDay / 60, item.startMinuteOfDay % 60)
  }

  val metadata = listOfNotNull(
    item.detectedType.label.uppercase(),
    item.sourceGroup,
    item.senderName.takeIf { it.isNotBlank() },
    if (item.parsedByGemini) "Gemini AI" else null,
  ).joinToString(" · ")

  val scheduleLine = listOfNotNull(
    "$dateLabel · $timeRange",
    item.venue.takeIf { it.isNotBlank() },
  ).joinToString(" · ")

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("inbox_item_card_${item.id}"),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(0.75.dp, extended.cardBorder),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = metadata,
          style = MaterialTheme.typography.labelSmall,
          color = if (item.detectedType == InboxEventType.CANCEL) {
            MaterialTheme.colorScheme.error
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        if (item.status != InboxStatus.PENDING) {
          Text(
            text = if (item.status == InboxStatus.CONFIRMED) "CONFIRMED" else "IGNORED",
            style = MaterialTheme.typography.labelSmall,
            color = if (item.status == InboxStatus.CONFIRMED) {
              extended.success
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
          )
        }
      }

      Text(
        text = item.subject,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
      )

      Text(
        text = scheduleLine,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
      )

      // Original Message Quote
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(0.5.dp, extended.cardBorder),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = "\"${item.originalMessage}\"",
          style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 4,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }

      HorizontalDivider(thickness = 0.5.dp, color = extended.cardBorder)

      if (item.status == InboxStatus.PENDING) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Button(
            onClick = onConfirm,
            modifier = Modifier
              .weight(1f)
              .testTag("inbox_confirm_${item.id}"),
          ) {
            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.size(4.dp))
            Text("Confirm")
          }
          OutlinedButton(
            onClick = onEdit,
            modifier = Modifier.testTag("inbox_edit_${item.id}"),
          ) {
            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.size(4.dp))
            Text("Edit")
          }
          TextButton(
            onClick = onIgnore,
            modifier = Modifier.testTag("inbox_ignore_${item.id}"),
          ) {
            Text("Ignore")
          }
        }
      } else {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(
            onClick = onDelete,
            modifier = Modifier.testTag("inbox_delete_${item.id}"),
          ) {
            Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.size(4.dp))
            Text("Delete")
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun EditInboxItemSheet(
  item: InboxItemEntity,
  today: IstDate,
  onDismiss: () -> Unit,
  onConfirmEdited: (
    type: InboxEventType,
    subject: String,
    dateIso: String,
    startMinute: Int,
    endMinute: Int,
    venue: String,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var selectedType by remember(item) { mutableStateOf(item.detectedType) }
  var subject by remember(item) { mutableStateOf(item.subject) }
  var venue by remember(item) { mutableStateOf(item.venue) }
  var selectedDate by remember(item) {
    mutableStateOf(runCatching { IstDate.fromIsoString(item.dateIso) }.getOrDefault(today))
  }
  var startMinute by remember(item) { mutableIntStateOf(item.startMinuteOfDay) }
  var endMinute by remember(item) { mutableIntStateOf(item.endMinuteOfDay) }
  var pickingStart by remember { mutableStateOf(false) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .navigationBarsPadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Details Edit Karo", style = MaterialTheme.typography.headlineSmall)
        IconButton(onClick = onDismiss) {
          Icon(Icons.Filled.Close, contentDescription = "Close")
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        InboxEventType.entries.forEach { type ->
          FilterChip(
            selected = selectedType == type,
            onClick = { selectedType = type },
            label = { Text(type.label) },
          )
        }
      }

      OutlinedTextField(
        value = subject,
        onValueChange = { subject = it },
        label = { Text("Subject / Event") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      OutlinedTextField(
        value = venue,
        onValueChange = { venue = it },
        label = { Text("Room / Lab / Venue (optional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )

      // Date quick choices
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        val options = listOf(
          today to "Aaj",
          today.plusDays(1) to "Kal",
          today.plusDays(2) to "Parso",
        )
        options.forEach { (date, label) ->
          FilterChip(
            selected = selectedDate == date,
            onClick = { selectedDate = date },
            label = { Text(label) },
          )
        }
        OutlinedButton(onClick = { selectedDate = selectedDate.plusDays(1) }) {
          Text(selectedDate.formatWithWeekday())
        }
      }

      OutlinedButton(
        onClick = { pickingStart = true },
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text("Start Time: ${formatTime12Hr(startMinute / 60, startMinute % 60)}")
      }

      Button(
        onClick = {
          onConfirmEdited(
            selectedType,
            subject,
            selectedDate.toIsoString(),
            startMinute,
            endMinute.coerceAtLeast(startMinute + 15),
            venue,
          )
        },
        enabled = subject.trim().isNotEmpty(),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp)
          .testTag("save_edited_inbox_confirm_btn"),
      ) {
        Text("Confirm & Add")
      }
    }
  }

  if (pickingStart) {
    val pickerState = rememberTimePickerState(
      initialHour = startMinute / 60,
      initialMinute = startMinute % 60,
      is24Hour = false,
    )
    AlertDialog(
      onDismissRequest = { pickingStart = false },
      title = { Text("Time Chuno") },
      text = { TimePicker(state = pickerState) },
      confirmButton = {
        TextButton(
          onClick = {
            startMinute = pickerState.hour * 60 + pickerState.minute
            endMinute = (startMinute + 55).coerceAtMost(23 * 60 + 55)
            pickingStart = false
          },
        ) {
          Text("Theek Hai")
        }
      },
      dismissButton = {
        TextButton(onClick = { pickingStart = false }) {
          Text("Cancel")
        }
      },
    )
  }
}
