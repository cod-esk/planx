package com.example.inbox

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.core.time.SystemIstClock
import com.example.data.local.MyDayDatabase
import com.example.data.local.entity.InboxItemEntity
import com.example.data.local.entity.InboxStatus
import com.example.data.local.entity.UserProfileEntity
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Strictly read-only WhatsApp notification listener.
 * - Ignores all non-WhatsApp apps completely.
 * - Ignores all chats/groups not explicitly added to watched_groups.
 * - Captures MessagingStyle grouped messages and deduplicates via SHA-256 messageHash.
 * - Never sends, replies to, cancels, or modifies WhatsApp notifications or messages.
 */
class WhatsAppNotificationListenerService : NotificationListenerService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    val notification = sbn?.notification ?: return
    val pkg = sbn.packageName ?: return
    if (pkg !in WHATSAPP_PACKAGES) return

    val style = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
    val extras = notification.extras

    // Ignore pure group summary notifications that contain no actual message payload
    if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0 && style?.messages.isNullOrEmpty()) {
      return
    }

    val rawGroupTitle = style?.conversationTitle?.toString()
      ?: extras?.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
      ?: extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
      ?: return

    val cleanGroupTitle = normalizeWhatsAppGroupTitle(rawGroupTitle)
    if (cleanGroupTitle.isBlank()) return

    // Extract grouped messages from MessagingStyle, or fall back to EXTRA_TEXT
    val extractedMessages = mutableListOf<Pair<String, String>>()
    if (style != null && style.messages.isNotEmpty()) {
      style.messages.forEach { msg ->
        val text = msg.text?.toString()?.trim().orEmpty()
        val sender = msg.person?.name?.toString()?.trim().orEmpty()
        if (text.isNotEmpty()) {
          extractedMessages += sender to text
        }
      }
    } else {
      val fallbackText = extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
        ?: extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        ?: ""
      val trimmed = fallbackText.trim()
      if (trimmed.isNotEmpty()) {
        extractedMessages += "" to trimmed
      }
    }

    if (extractedMessages.isEmpty()) return

    val appCtx = applicationContext
    serviceScope.launch {
      try {
        val dao = MyDayDatabase.getInstance(appCtx).myDayDao()
        val watchedGroups = dao.getWatchedGroupsOnce()
        val matchedGroup = watchedGroups.firstOrNull {
          it.groupName.trim().equals(cleanGroupTitle, ignoreCase = true)
        } ?: return@launch // Strictly ignore non-watched chats

        val profile = dao.getUserProfileOnce() ?: UserProfileEntity()
        val today = SystemIstClock.today()

        for ((sender, text) in extractedMessages) {
          val hash = WhatsAppMessageParser.computeMessageHash(
            sourceGroup = matchedGroup.groupName,
            senderName = sender,
            message = text,
          )
          if (dao.existsInboxMessageHash(hash)) continue

          // Rule-based on-device parser runs first
          var parsed = WhatsAppMessageParser.parse(text, today)
          var usedGemini = false

          // Optional Gemini fallback only when user explicitly enabled it (OFF by default)
          if (parsed == null && profile.geminiParsingEnabled) {
            when (val geminiResult = GeminiMessageParser.parse(text, today)) {
              is GeminiParseResult.Detected -> {
                parsed = geminiResult.event
                usedGemini = true
              }
              is GeminiParseResult.NotAcademic,
              is GeminiParseResult.Error, -> Unit
            }
          }

          if (parsed != null) {
            val entity = InboxItemEntity(
              sourceGroup = matchedGroup.groupName,
              senderName = sender,
              originalMessage = text,
              messageHash = hash,
              detectedType = parsed.detectedType,
              subject = parsed.subject,
              dateIso = parsed.dateIso,
              startMinuteOfDay = parsed.startMinuteOfDay,
              endMinuteOfDay = parsed.endMinuteOfDay,
              venue = parsed.venue,
              parsedByGemini = usedGemini,
              status = InboxStatus.PENDING,
              createdAtMillis = SystemIstClock.nowMillis(),
            )
            val insertedId = dao.insertInboxItem(entity)
            NotificationHelper.showInboxDetectionNotification(
              context = appCtx,
              item = entity.copy(id = insertedId),
              today = today,
            )
          }
        }
      } catch (e: Exception) {
        Log.e(TAG, "Error processing WhatsApp notification", e)
      }
    }
  }

  override fun onDestroy() {
    serviceScope.cancel()
    super.onDestroy()
  }

  companion object {
    private const val TAG = "WhatsAppNotifListener"
    private val WHATSAPP_PACKAGES = setOf("com.whatsapp", "com.whatsapp.w4b")

    fun normalizeWhatsAppGroupTitle(rawTitle: String): String {
      return rawTitle
        .replace(Regex("\\s*\\(\\d+\\s+messages?\\)$", RegexOption.IGNORE_CASE), "")
        .trim()
    }
  }
}
