package com.example.domain

import com.example.data.local.entity.AttendanceLogEntity
import com.example.data.local.entity.AttendanceStatus
import com.example.data.local.entity.AttendanceSubjectEntity

data class AttendanceSummary(
  val subject: AttendanceSubjectEntity,
  val presentCount: Int,
  val absentCount: Int,
  val cancelledCount: Int,
  val totalConducted: Int,
  val percentage: Float,
  val isSafe: Boolean,
  val canBunkCount: Int,
  val mustAttendCount: Int,
  val adviceText: String,
  val recentLogs: List<AttendanceLogEntity>,
)

object AttendanceCalculator {

  fun computeSubjectSummary(
    subject: AttendanceSubjectEntity,
    logs: List<AttendanceLogEntity>,
  ): AttendanceSummary {
    val present = subject.initialPresent + logs.count { it.status == AttendanceStatus.PRESENT }
    val absent = subject.initialAbsent + logs.count { it.status == AttendanceStatus.ABSENT }
    val cancelled = subject.initialCancelled + logs.count { it.status == AttendanceStatus.CANCELLED }
    val total = present + absent
    val target = subject.targetPercent.coerceIn(1, 99)

    if (total == 0) {
      return AttendanceSummary(
        subject = subject,
        presentCount = 0,
        absentCount = 0,
        cancelledCount = cancelled,
        totalConducted = 0,
        percentage = 100f,
        isSafe = true,
        canBunkCount = 0,
        mustAttendCount = 0,
        adviceText = "Abhi koi class mark nahi hui",
        recentLogs = logs,
      )
    }

    val percentage = (present * 100f) / total.toFloat()
    val lhs = present * 100
    val rhs = target * total
    val isSafe = lhs >= rhs

    return if (isSafe) {
      val canBunk = (lhs - rhs) / target
      val advice = when {
        canBunk <= 0 -> "Borderline ${target}% — abhi bunk mat karo"
        canBunk == 1 -> "1 class bunk kar sakte ho"
        else -> "$canBunk classes bunk kar sakte ho"
      }
      AttendanceSummary(
        subject = subject,
        presentCount = present,
        absentCount = absent,
        cancelledCount = cancelled,
        totalConducted = total,
        percentage = percentage,
        isSafe = true,
        canBunkCount = canBunk,
        mustAttendCount = 0,
        adviceText = advice,
        recentLogs = logs,
      )
    } else {
      val deficit = rhs - lhs
      val step = 100 - target
      val mustAttend = (deficit + step - 1) / step
      val advice = if (mustAttend == 1) {
        "Agli 1 class attend karni padegi"
      } else {
        "$mustAttend lagatar classes attend karni padegi"
      }
      AttendanceSummary(
        subject = subject,
        presentCount = present,
        absentCount = absent,
        cancelledCount = cancelled,
        totalConducted = total,
        percentage = percentage,
        isSafe = false,
        canBunkCount = 0,
        mustAttendCount = mustAttend,
        adviceText = advice,
        recentLogs = logs,
      )
    }
  }
}
