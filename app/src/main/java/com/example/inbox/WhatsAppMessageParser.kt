package com.example.inbox

import com.example.core.time.IstDate
import com.example.data.local.entity.InboxEventType
import java.security.MessageDigest
import java.util.Locale

data class ParsedWhatsAppEvent(
  val detectedType: InboxEventType,
  val subject: String,
  val dateIso: String,
  val startMinuteOfDay: Int,
  val endMinuteOfDay: Int,
  val venue: String,
  val hasExplicitTime: Boolean,
  val confidenceLabel: String,
)

object WhatsAppMessageParser {

  private val SCHEDULE_KEYWORDS = listOf(
    "class", "classes", "lecture", "lectures", "lec", "lab", "practical",
    "tutorial", "tut", "viva", "quiz", "test", "exam", "midsem", "endsem",
    "assignment", "submission", "deadline", "seminar", "workshop", "notice",
    "cancel", "cancelled", "canceled", "postponed", "preponed", "reschedule",
    "rescheduled", "shifted", "makeup", "extra class", "timings", "timing",
    "nahi hogi", "nahi lagegi", "band rahegi", "off rahegi", "no class",
    "hogi", "lagegi", "room", "kamra", "hall", "auditorium",
    "क्लास", "कक्षा", "लैब", "लेक्चर", "परीक्षा", "असाइनमेंट",
    "कैंसल", "रद्द", "नहीं होगी", "बंद रहेगी", "होगी", "रूम",
  )

  private val CANCEL_PHRASES = listOf(
    "cancel", "cancelled", "canceled", "nahi hogi", "nhi hogi",
    "nahi lagegi", "nhi lagegi", "band rahegi", "band rhegi",
    "off rahegi", "no class", "called off", "not held", "won't be held",
    "wont be held", "will not take place", "postponed",
    "कैंसल", "रद्द", "नहीं होगी", "बंद रहेगी",
  )

  private val RESCHEDULE_PHRASES = listOf(
    "reschedule", "rescheduled", "shifted", "moved to", "shift ho",
    "timing change", "time change", "changed to", "badal", "preponed",
    "instead of", "शिफ्ट", "बदल",
  )

  private val EVENT_PHRASES = listOf(
    "exam", "midsem", "mid-sem", "endsem", "end-sem", "quiz", "viva",
    "assignment", "submission", "deadline", "seminar", "workshop",
    "notice", "meeting", "orientation", "test", "परीक्षा", "असाइनमेंट",
    "सेमिनार",
  )

  private val SUBJECT_CATALOG = listOf(
    "Computer Networks" to "Computer Networks",
    "Operating System" to "Operating System",
    "Operating Systems" to "Operating System",
    "Software Engineering" to "Software Engineering",
    "Compiler Design" to "Compiler Design",
    "Data Structures" to "Data Structures",
    "Discrete Math" to "Discrete Math",
    "Discrete Mathematics" to "Discrete Mathematics",
    "Digital Electronics" to "Digital Electronics",
    "Fluid Mechanics" to "Fluid Mechanics",
    "Strength of Materials" to "Strength of Materials",
    "Control System" to "Control System",
    "Machine Learning" to "Machine Learning",
    "Artificial Intelligence" to "Artificial Intelligence",
    "Theory of Computation" to "TOC",
    "Design and Analysis of Algorithms" to "DAA",
    "Microprocessor" to "Microprocessor",
    "Thermodynamics" to "Thermodynamics",
    "Engineering Mechanics" to "Engineering Mechanics",
    "Engineering Drawing" to "Engineering Drawing",
    "Maths-III" to "Maths-III",
    "Maths III" to "Maths-III",
    "Maths-II" to "Maths-II",
    "Maths II" to "Maths-II",
    "Maths-I" to "Maths-I",
    "Maths I" to "Maths-I",
    "Mathematics" to "Mathematics",
    "Maths" to "Maths",
    "Math" to "Maths",
    "DBMS" to "DBMS",
    "DSA" to "DSA",
    "DAA" to "DAA",
    "OOPS" to "OOPS",
    "OOP" to "OOP",
    "COA" to "COA",
    "TOC" to "TOC",
    "JAVA" to "Java",
    "PYTHON" to "Python",
    "OS" to "OS",
    "CN" to "CN",
    "SE" to "SE",
    "CD" to "CD",
    "AI" to "AI",
    "ML" to "ML",
    "BEE" to "BEE",
    "ECE" to "ECE",
    "SOM" to "SOM",
    "TOM" to "TOM",
    "FM" to "FM",
    "BME" to "BME",
    "EM" to "EM",
    "ED" to "ED",
    "Physics" to "Physics",
    "Chemistry" to "Chemistry",
    "English" to "English",
    "Biology" to "Biology",
    "Economics" to "Economics",
  )

  private val STOP_WORDS = setOf(
    "kal", "aaj", "parso", "today", "tomorrow", "tmrw", "tmr", "day", "after",
    "subah", "savere", "morning", "dopahar", "afternoon", "sham", "shaam", "evening", "raat",
    "baje", "bje", "am", "pm", "mein", "me", "ko", "ki", "ka", "ke", "se", "pe", "par",
    "hai", "hogi", "hoga", "lagegi", "lagega", "rahegi", "karo", "karna", "bhai", "log",
    "all", "students", "dear", "everyone", "please", "note", "that", "your", "our", "the",
    "this", "is", "will", "be", "held", "at", "in", "on", "to", "for", "from", "of",
    "room", "no", "number", "hall", "lt", "cancel", "cancelled", "canceled", "rescheduled",
    "shifted", "extra", "special", "regular", "class", "classes", "lecture", "lec",
    "tutorial", "tut", "practical", "viva", "quiz", "test", "exam", "assignment",
    "submission", "notice", "kal", "आज", "कल", "परसों", "की", "का", "के", "में",
    "होगी", "होगा", "है", "बजे", "रूम", "क्लास", "लैब", "कैंसल",
  )

  private const val MAX_MESSAGE_LENGTH = 2_000
  private val CONTROL_CHAR_REGEX = Regex("[\\u0000-\\u0008\\u000B\\u000C\\u000E-\\u001F\\u007F]")

  fun sanitizeInput(raw: String, maxLength: Int = MAX_MESSAGE_LENGTH): String {
    return raw.replace(CONTROL_CHAR_REGEX, "").trim().take(maxLength)
  }

  fun computeMessageHash(
    sourceGroup: String,
    senderName: String,
    message: String,
  ): String {
    val normalized = listOf(sourceGroup, senderName, sanitizeInput(message))
      .joinToString("|") { part ->
        part.trim().lowercase(Locale.ENGLISH).replace(Regex("\\s+"), " ")
      }
    val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
    return digest.joinToString("") { "%02x".format(it) }
  }

  fun parse(message: String, today: IstDate): ParsedWhatsAppEvent? {
    val cleaned = sanitizeInput(message)
    if (cleaned.length < 4) return null
    val lower = cleaned.lowercase(Locale.ENGLISH)

    val hasKeyword = SCHEDULE_KEYWORDS.any { kw ->
      if (kw.all { it.isLetter() && it.code < 128 }) {
        Regex("\\b${Regex.escape(kw)}\\b").containsMatchIn(lower)
      } else {
        lower.contains(kw)
      }
    }

    val timeMatch = extractTimeRange(lower)
    if (!hasKeyword && timeMatch == null) {
      return null
    }
    if (!hasKeyword) {
      // A bare time without any academic/event context is not reliable enough unless subject matches catalog
      val hasCatalogSubject = SUBJECT_CATALOG.any { (key, _) ->
        Regex("\\b${Regex.escape(key.lowercase(Locale.ENGLISH))}\\b").containsMatchIn(lower)
      }
      if (!hasCatalogSubject) return null
    }

    val detectedType = detectType(lower)
    val date = extractDate(lower, today)
    val venue = extractVenue(cleaned)
    val subject = extractSubject(cleaned, lower, venue, detectedType)

    val startMin = timeMatch?.first ?: (10 * 60)
    val endMin = timeMatch?.second ?: (startMin + 55).coerceAtMost(23 * 60 + 55)

    val confidence = when {
      timeMatch != null && venue.isNotBlank() && subject != "Class Update" -> "High"
      timeMatch != null || venue.isNotBlank() -> "Medium"
      else -> "Basic"
    }

    return ParsedWhatsAppEvent(
      detectedType = detectedType,
      subject = subject,
      dateIso = date.toIsoString(),
      startMinuteOfDay = startMin,
      endMinuteOfDay = endMin,
      venue = venue,
      hasExplicitTime = timeMatch != null,
      confidenceLabel = confidence,
    )
  }

  private fun detectType(lower: String): InboxEventType {
    if (CANCEL_PHRASES.any { lower.contains(it) }) {
      return InboxEventType.CANCEL
    }
    if (RESCHEDULE_PHRASES.any { lower.contains(it) }) {
      return InboxEventType.RESCHEDULE
    }
    if (EVENT_PHRASES.any { phrase ->
        if (phrase.all { it.isLetter() && it.code < 128 }) {
          Regex("\\b${Regex.escape(phrase)}\\b").containsMatchIn(lower)
        } else {
          lower.contains(phrase)
        }
      }
    ) {
      return InboxEventType.EVENT
    }
    return InboxEventType.CLASS
  }

  private fun extractDate(lower: String, today: IstDate): IstDate {
    if (lower.contains("day after tomorrow") || lower.contains("parso") || lower.contains("परसों")) {
      return today.plusDays(2)
    }
    if (Regex("\\b(kal|tomorrow|tmrw|tmr)\\b").containsMatchIn(lower) || lower.contains("कल")) {
      return today.plusDays(1)
    }
    if (Regex("\\b(aaj|today)\\b").containsMatchIn(lower) || lower.contains("आज")) {
      return today
    }

    // Weekday names
    val weekdayTokens = listOf(
      1 to listOf("monday", "mon", "somwar", "somvar"),
      2 to listOf("tuesday", "tue", "tues", "mangalwar", "mangalvar"),
      3 to listOf("wednesday", "wed", "budhwar", "budhvar"),
      4 to listOf("thursday", "thu", "thurs", "guruwar", "veerwar", "brihaspatiwar"),
      5 to listOf("friday", "fri", "shukrawar", "shukravar"),
      6 to listOf("saturday", "sat", "shaniwar", "shanivar"),
      7 to listOf("sunday", "sun", "raviwar", "ravivar"),
    )
    for ((targetDow, tokens) in weekdayTokens) {
      if (tokens.any { Regex("\\b$it\\b").containsMatchIn(lower) }) {
        val diff = (targetDow - today.dayOfWeek + 7) % 7
        return today.plusDays(diff)
      }
    }

    // Explicit DD Month or Month DD (e.g. "15 Dec", "Dec 15", "15 December")
    val months = mapOf(
      "jan" to 1, "january" to 1,
      "feb" to 2, "february" to 2,
      "mar" to 3, "march" to 3,
      "apr" to 4, "april" to 4,
      "may" to 5,
      "jun" to 6, "june" to 6,
      "jul" to 7, "july" to 7,
      "aug" to 8, "august" to 8,
      "sep" to 9, "sept" to 9, "september" to 9,
      "oct" to 10, "october" to 10,
      "nov" to 11, "november" to 11,
      "dec" to 12, "december" to 12,
    )
    val monthRegex = months.keys.joinToString("|")
    Regex("\\b(\\d{1,2})(?:st|nd|rd|th)?\\s+($monthRegex)\\b").find(lower)?.let { match ->
      val day = match.groupValues[1].toIntOrNull()
      val month = months[match.groupValues[2]]
      if (day != null && month != null && day in 1..31) {
        return buildSafeDate(today.year, month, day, today)
      }
    }
    Regex("\\b($monthRegex)\\s+(\\d{1,2})(?:st|nd|rd|th)?\\b").find(lower)?.let { match ->
      val month = months[match.groupValues[1]]
      val day = match.groupValues[2].toIntOrNull()
      if (day != null && month != null && day in 1..31) {
        return buildSafeDate(today.year, month, day, today)
      }
    }

    // Explicit DD/MM or DD-MM
    Regex("\\b(\\d{1,2})[/-](\\d{1,2})(?:[/-](\\d{2,4}))?\\b").find(lower)?.let { match ->
      val day = match.groupValues[1].toIntOrNull()
      val month = match.groupValues[2].toIntOrNull()
      val yearRaw = match.groupValues[3].toIntOrNull()
      val year = when {
        yearRaw == null -> today.year
        yearRaw < 100 -> 2000 + yearRaw
        else -> yearRaw
      }
      if (day != null && month != null && day in 1..31 && month in 1..12) {
        return buildSafeDate(year, month, day, today)
      }
    }

    return today
  }

  private fun buildSafeDate(year: Int, month: Int, day: Int, fallback: IstDate): IstDate {
    return runCatching {
      val maxDay = IstDate(year, month, 1).daysInMonth()
      IstDate(year, month, day.coerceIn(1, maxDay))
    }.getOrDefault(fallback)
  }

  private fun extractTimeRange(lower: String): Pair<Int, Int>? {
    // 1. Explicit range: "10:00 - 11:00 AM" or "10 to 11 am" or "2:30 - 3:30 pm"
    val rangeRegex = Regex(
      "\\b(\\d{1,2})(?:[:.](\\d{2}))?\\s*(am|pm)?\\s*(?:-|to|se)\\s*(\\d{1,2})(?:[:.](\\d{2}))?\\s*(am|pm|baje|bje|बजे)?\\b",
    )
    rangeRegex.find(lower)?.let { m ->
      val h1 = m.groupValues[1].toIntOrNull() ?: return@let
      val m1 = m.groupValues[2].toIntOrNull() ?: 0
      val p1 = m.groupValues[3]
      val h2 = m.groupValues[4].toIntOrNull() ?: return@let
      val m2 = m.groupValues[5].toIntOrNull() ?: 0
      val p2 = m.groupValues[6]
      val sharedPeriod = p1.ifEmpty { if (p2 == "am" || p2 == "pm") p2 else "" }
      val startMin = normalizeToMinuteOfDay(h1, m1, sharedPeriod, null)
      val endMin = normalizeToMinuteOfDay(h2, m2, if (p2 == "am" || p2 == "pm") p2 else sharedPeriod, null)
      if (startMin != null && endMin != null && endMin > startMin) {
        return startMin to endMin
      }
    }

    // 2. Hinglish/Hindi "baje" time: "subah 9 baje", "10:30 baje", "sham 4 baje", "10 बजे"
    val bajeRegex = Regex(
      "(?:(subah|savere|morning|dopahar|afternoon|sham|shaam|evening|raat|night|सुबह|दोपहर|शाम)\\s+)?(\\d{1,2})(?:[:.](\\d{2}))?\\s*(?:baje|bje|बजे)(?:\\s*(am|pm))?",
    )
    bajeRegex.find(lower)?.let { m ->
      val hindiHint = m.groupValues[1]
      val h = m.groupValues[2].toIntOrNull() ?: return@let
      val min = m.groupValues[3].toIntOrNull() ?: 0
      val period = m.groupValues[4]
      val startMin = normalizeToMinuteOfDay(h, min, period, hindiHint)
      if (startMin != null) {
        return startMin to (startMin + 55).coerceAtMost(23 * 60 + 55)
      }
    }

    // 3. Standard AM/PM time: "10:15 AM", "2:30pm", "9 am"
    val amPmRegex = Regex(
      "\\b(\\d{1,2})(?:[:.](\\d{2}))?\\s*(a\\.?m\\.?|p\\.?m\\.?)\\b",
    )
    amPmRegex.find(lower)?.let { m ->
      val h = m.groupValues[1].toIntOrNull() ?: return@let
      val min = m.groupValues[2].toIntOrNull() ?: 0
      val period = m.groupValues[3].replace(".", "")
      val startMin = normalizeToMinuteOfDay(h, min, period, null)
      if (startMin != null) {
        return startMin to (startMin + 55).coerceAtMost(23 * 60 + 55)
      }
    }

    // 4. 24-hour or HH:MM time (avoid matching dates or room numbers)
    val colonRegex = Regex("\\b([01]?\\d|2[0-3]):([0-5]\\d)\\b")
    colonRegex.find(lower)?.let { m ->
      val h = m.groupValues[1].toIntOrNull() ?: return@let
      val min = m.groupValues[2].toIntOrNull() ?: 0
      val startMin = if (h in 1..7) (h + 12) * 60 + min else h * 60 + min
      return startMin to (startMin + 55).coerceAtMost(23 * 60 + 55)
    }

    // 5. "at 10" or "pe 11"
    val atRegex = Regex("\\b(?:at|@|pe)\\s*(\\d{1,2})\\b")
    atRegex.find(lower)?.let { m ->
      val h = m.groupValues[1].toIntOrNull() ?: return@let
      val startMin = normalizeToMinuteOfDay(h, 0, "", null)
      if (startMin != null) {
        return startMin to (startMin + 55).coerceAtMost(23 * 60 + 55)
      }
    }

    return null
  }

  private fun normalizeToMinuteOfDay(
    hourRaw: Int,
    minuteRaw: Int,
    amPm: String,
    hindiPeriod: String?,
  ): Int? {
    if (minuteRaw !in 0..59) return null
    if (hourRaw in 13..23 && amPm.isEmpty()) {
      return hourRaw * 60 + minuteRaw
    }
    if (hourRaw !in 0..12) return null

    val period = when {
      amPm.startsWith("a") -> "am"
      amPm.startsWith("p") -> "pm"
      hindiPeriod in setOf("subah", "savere", "morning", "सुबह") -> "am"
      hindiPeriod in setOf("dopahar", "afternoon", "sham", "shaam", "evening", "raat", "night", "दोपहर", "शाम") -> "pm"
      hourRaw in 1..7 -> "pm" // BEU classes 1..7 are afternoon/evening unless marked AM
      hourRaw in 8..11 -> "am"
      hourRaw == 12 -> "pm"
      else -> "am"
    }

    val h24 = when {
      period == "am" && hourRaw == 12 -> 0
      period == "pm" && hourRaw < 12 -> hourRaw + 12
      else -> hourRaw
    }
    return (h24 * 60 + minuteRaw).coerceIn(0, 23 * 60 + 59)
  }

  private fun extractVenue(original: String): String {
    // 1. Room / Kamra
    Regex("(?i)\\b(?:room|rm|kamra|रूम)\\s*(?:no\\.?|number)?\\s*[:\\-]?\\s*([A-Za-z]?\\d{1,4}[A-Za-z]?(?:-\\d+)?)").find(original)?.let {
      return "Room ${it.groupValues[1].uppercase(Locale.ENGLISH)}"
    }
    // 2. Lecture Theatre (LT-1, LT 2)
    Regex("(?i)\\bLT\\s*[-–]?\\s*(\\d+[A-Za-z]?)\\b").find(original)?.let {
      return "LT-${it.groupValues[1].uppercase(Locale.ENGLISH)}"
    }
    // 3. Numbered / named Lab (e.g. "CSE Lab 2", "Lab 3", "Computer Lab")
    Regex("(?i)\\b((?:[A-Za-z]{2,8}\\s+)?lab\\s*[-#]?\\s*\\d+[A-Za-z]?)\\b").find(original)?.let {
      return it.groupValues[1].trim().replace(Regex("\\s+"), " ")
    }
    // 4. Hall / Auditorium / Block
    Regex("(?i)\\b((?:seminar|conference|exam)\\s+hall(?:\\s*\\d+)?|auditorium(?:\\s*\\d+)?|hall\\s*[-#]?\\s*[A-Za-z0-9]+|block\\s*[-#]?\\s*[A-Za-z0-9]+)\\b").find(original)?.let {
      return it.groupValues[1].trim().replace(Regex("\\s+"), " ")
    }
    return ""
  }

  private fun extractSubject(
    original: String,
    lower: String,
    venue: String,
    detectedType: InboxEventType,
  ): String {
    // 1. Catalog match first (longest matches checked first)
    for ((alias, canonical) in SUBJECT_CATALOG) {
      val pattern = Regex("\\b${Regex.escape(alias.lowercase(Locale.ENGLISH))}\\b")
      if (pattern.containsMatchIn(lower)) {
        val hasLab = Regex("\\b${Regex.escape(alias.lowercase(Locale.ENGLISH))}\\s+lab\\b").containsMatchIn(lower)
        val hasViva = Regex("\\b${Regex.escape(alias.lowercase(Locale.ENGLISH))}\\s+viva\\b").containsMatchIn(lower)
        val hasExam = Regex("\\b${Regex.escape(alias.lowercase(Locale.ENGLISH))}\\s+(?:exam|quiz|test)\\b").containsMatchIn(lower)
        return when {
          hasLab -> "$canonical Lab"
          hasViva -> "$canonical Viva"
          hasExam -> "$canonical Test"
          detectedType == InboxEventType.EVENT && lower.contains("assignment") -> "$canonical Assignment"
          else -> canonical
        }
      }
    }

    // 2. Course code pattern like CS-301, EC402, ME-204
    Regex("\\b([A-Z]{2,4}[- ]?\\d{3,4})\\b").find(original)?.let {
      return it.groupValues[1]
    }

    // 3. Phrase before "ki class" / "ka lecture" / "class" / "lab"
    val phraseRegex = Regex(
      "(?i)\\b([A-Za-z][A-Za-z0-9&+\\- ]{1,24}?)\\s+(?:ki|ka|ke|की|का|के)?\\s*(?:extra\\s+|special\\s+)?(?:class|lecture|lec|lab|tutorial|tut|viva|quiz|test|exam|assignment|क्लास|लैब)\\b",
    )
    phraseRegex.findAll(original).forEach { match ->
      val candidateTokens = match.groupValues[1]
        .trim()
        .split(Regex("\\s+"))
        .filter { tok ->
          val clean = tok.lowercase(Locale.ENGLISH).trim(',', '.', ':', ';', '!', '?')
          clean.isNotEmpty() && clean !in STOP_WORDS && !clean.all { ch -> ch.isDigit() }
        }
      if (candidateTokens.isNotEmpty()) {
        val candidate = candidateTokens.takeLast(3).joinToString(" ")
        if (venue.isBlank() || !venue.equals(candidate, ignoreCase = true)) {
          return candidate
        }
      }
    }

    // 4. All-caps short acronym in original text (e.g., CN, DBMS, TOC)
    Regex("\\b([A-Z]{2,6}(?:-[I|V|X]+)?)\\b").findAll(original).forEach { match ->
      val token = match.groupValues[1]
      if (token !in setOf("AM", "PM", "IST", "BEU", "LT", "OK", "FYI")) {
        return token
      }
    }

    return when (detectedType) {
      InboxEventType.EVENT -> "Academic Event"
      InboxEventType.CANCEL -> "Class Cancel"
      else -> "Class Update"
    }
  }
}
