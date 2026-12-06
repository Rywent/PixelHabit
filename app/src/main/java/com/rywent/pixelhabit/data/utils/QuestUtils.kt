package com.rywent.pixelhabit.data.utils

import com.rywent.pixelhabit.data.local.entity.QuestEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeParseException
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

object QuestUtils {
    private val savedDateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy")

    fun parseSavedDate(value: String): LocalDate =
        try {
            LocalDate.parse(value, savedDateFormat)
        } catch (_: DateTimeParseException) {
            LocalDate.parse(value)
        }

    private fun formatSavedDate(date: LocalDate): String = date.format(savedDateFormat)

    fun parseCheckInDates(value: String?): Set<LocalDate> =
        value?.takeIf { it.isNotBlank() }?.split(",")?.map(LocalDate::parse)?.toSet().orEmpty()

    fun canEditStartDate(
        startDate: LocalDate,
        completedDays: Int,
        skippedDays: Int,
        finished: Boolean,
        today: LocalDate
    ): Boolean = !finished && completedDays == 0 && skippedDays == 0 && !today.isAfter(startDate)

    fun applyEdits(
        quest: QuestEntity,
        draft: QuestEntity,
        today: LocalDate,
        editedAt: Long
    ): QuestEntity? {
        if (draft.name.isBlank() || draft.description.length > 200) return null

        val current = refreshSchedule(quest, today)
        val completed = current.totalDays - current.daysLeft
        val finished = current.isCompleted || current.isFailed
        val start = parseSavedDate(current.startDate)
        val requestedStart = parseSavedDate(draft.startDate)
        val startChanged = requestedStart != start
        val durationChanged = draft.totalDays != current.totalDays
        if (startChanged && (requestedStart.isBefore(today) ||
                !canEditStartDate(start, completed, current.skippedDays, finished, today))
        ) return null
        if (durationChanged && (finished || draft.totalDays !in completed + 1..365)) return null

        val details = current.copy(
            name = draft.name.trim(),
            description = draft.description,
            iconPath = draft.iconPath,
            iconColorArgb = draft.iconColorArgb,
            updatedAt = editedAt
        )
        if (!startChanged && !durationChanged) return details

        return details.copy(
            startDate = formatSavedDate(requestedStart),
            endDate = formatSavedDate(requestedStart.plusDays(draft.totalDays - 1L + current.skippedDays)),
            totalDays = draft.totalDays,
            daysLeft = draft.totalDays - completed,
            completionPercent = calculateCompletionPercent(completed, draft.totalDays)
        )
    }

    fun refreshSchedule(quest: QuestEntity, today: LocalDate): QuestEntity {
        if (quest.isCompleted) {
            return quest.copy(currentDay = quest.totalDays, daysLeft = 0, completionPercent = 1f)
        }
        if (quest.isFailed) return quest

        val start = parseSavedDate(quest.startDate)
        if (today.isBefore(start)) return quest

        val completedDays = quest.totalDays - quest.daysLeft
        val lastCheckIn = quest.lastCompletionDate?.let(::parseSavedDate)
            ?: if (completedDays > 0) {
                Instant.ofEpochMilli(quest.updatedAt).atZone(ZoneId.systemDefault()).toLocalDate()
            } else null
        val completedBeforeToday = if (lastCheckIn == today) completedDays - 1 else completedDays
        val missedDays = (ChronoUnit.DAYS.between(start, today).toInt() - completedBeforeToday)
            .coerceAtLeast(quest.skippedDays)
        val isStrict = quest.failureMode == "FAIL"

        return quest.copy(
            currentDay = (completedDays + 1).coerceAtMost(quest.totalDays),
            completionPercent = calculateCompletionPercent(completedDays, quest.totalDays),
            lastCompletionDate = lastCheckIn?.let(::formatSavedDate),
            skippedDays = if (isStrict) missedDays.coerceAtMost(1) else missedDays,
            isFailed = isStrict && missedDays > 0,
            endDate = if (isStrict) quest.endDate else {
                formatSavedDate(start.plusDays(quest.totalDays - 1L + missedDays))
            }
        )
    }

    fun checkIn(quest: QuestEntity, today: LocalDate, checkedInAt: Long): QuestEntity {
        val current = refreshSchedule(quest, today)
        val lastCheckIn = current.lastCompletionDate?.let(::parseSavedDate)
        if (current.isCompleted || current.isFailed ||
            today.isBefore(parseSavedDate(current.startDate)) ||
            (lastCheckIn != null && !today.isAfter(lastCheckIn))
        ) return current

        val remaining = (current.daysLeft - 1).coerceAtLeast(0)
        val completedDays = current.totalDays - remaining
        val checkIns = parseCheckInDates(current.checkInDates) + listOfNotNull(lastCheckIn, today)
        return current.copy(
            currentDay = (completedDays + 1).coerceAtMost(current.totalDays),
            daysLeft = remaining,
            isCompleted = remaining == 0,
            completionPercent = calculateCompletionPercent(completedDays, current.totalDays),
            lastCompletionDate = formatSavedDate(today),
            checkInDates = checkIns.sorted().joinToString(","),
            updatedAt = checkedInAt
        )
    }

    fun calculateDaysLeft(startDate: String, endDate: String): Int {
        val start = LocalDate.parse(startDate)
        val end = LocalDate.parse(endDate)
        val today = LocalDate.now()

        return if (today.isAfter(end)) {
            0
        } else {
            ChronoUnit.DAYS.between(today, end).toInt() + 1
        }
    }

    fun calculateCurrentDay(startDate: String): Int {
        val start = LocalDate.parse(startDate)
        val today = LocalDate.now()

        return if (today.isBefore(start)) {
            0
        } else {
            ChronoUnit.DAYS.between(start, today).toInt() + 1
        }
    }

    fun calculateCompletionPercent(currentDay: Int, totalDays: Int): Float {
        return if (totalDays > 0) {
            (currentDay.toFloat() / totalDays).coerceIn(0f, 1f)
        } else 0f
    }

    fun isQuestActive(startDate: String, endDate: String, isCompleted: Boolean): Boolean {
        if (isCompleted) return false
        val today = LocalDate.now()
        val start = LocalDate.parse(startDate)
        val end = LocalDate.parse(endDate)

        return !today.isBefore(start) && !today.isAfter(end)
    }

    fun formatDate(date: String): String {
        return try {
            val localDate = LocalDate.parse(date)
            val formatter = DateTimeFormatter.ofPattern("dd MMM")
            localDate.format(formatter)
        } catch (e: Exception) {
            date
        }
    }
}
