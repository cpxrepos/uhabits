/*
 * Copyright (C) 2016-2025 Álinson Santos Xavier <git@axavier.org>
 *
 * This file is part of Loop Habit Tracker.
 *
 * Loop Habit Tracker is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your
 * option) any later version.
 *
 * Loop Habit Tracker is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for
 * more details.
 *
 * You should have received a copy of the GNU General Public License along
 * with this program. If not, see <http://www.gnu.org/licenses/>.
 */

package org.isoron.uhabits.core.ui.screens.habits.show.views

import org.isoron.uhabits.core.models.Habit
import org.isoron.uhabits.core.models.PaletteColor
import org.isoron.uhabits.core.models.countSkippedDays
import org.isoron.uhabits.core.models.groupedSum
import org.isoron.uhabits.core.ui.views.Theme
import org.isoron.uhabits.core.utils.DateUtils
import java.util.ArrayList
import java.util.Calendar
import kotlin.math.min
import kotlin.math.max

data class TargetCardState(
    val color: PaletteColor,
    val values: List<Double> = listOf(),
    val targets: List<Double> = listOf(),
    val expected: List<Double> = listOf(),
    val intervals: List<Int> = listOf(),
    val theme: Theme
)

class TargetCardPresenter {
    companion object {
        fun buildState(
            habit: Habit,
            firstWeekday: Int,
            theme: Theme
        ): TargetCardState {
            val today = DateUtils.getTodayWithOffset()
            val oldest = habit.computedEntries.getKnown().lastOrNull()?.timestamp ?: today
            val entries = habit.computedEntries.getByInterval(oldest, today)

            val valueToday = entries.groupedSum(
                truncateField = DateUtils.TruncateField.DAY,
                isNumerical = habit.isNumerical
            ).firstOrNull()?.value?.toDouble() ?: 0.0

            val skippedDayToday = entries.countSkippedDays(
                truncateField = DateUtils.TruncateField.DAY
            ).firstOrNull()?.value?.toDouble() ?: 0.0

            val valueThisWeek = entries.groupedSum(
                truncateField = DateUtils.TruncateField.WEEK_NUMBER,
                firstWeekday = firstWeekday,
                isNumerical = habit.isNumerical
            ).firstOrNull()?.value?.toDouble() ?: 0.0

            val skippedDaysThisWeek = entries.countSkippedDays(
                truncateField = DateUtils.TruncateField.WEEK_NUMBER,
                firstWeekday = firstWeekday
            ).firstOrNull()?.value?.toDouble() ?: 0.0

            val valueThisMonth = entries.groupedSum(
                truncateField = DateUtils.TruncateField.MONTH,
                isNumerical = habit.isNumerical
            ).firstOrNull()?.value?.toDouble() ?: 0.0

            val skippedDaysThisMonth = entries.countSkippedDays(
                truncateField = DateUtils.TruncateField.MONTH
            ).firstOrNull()?.value?.toDouble() ?: 0.0

            val valueThisQuarter = entries.groupedSum(
                truncateField = DateUtils.TruncateField.QUARTER,
                isNumerical = habit.isNumerical
            ).firstOrNull()?.value?.toDouble() ?: 0.0

            val skippedDaysThisQuarter = entries.countSkippedDays(
                truncateField = DateUtils.TruncateField.QUARTER
            ).firstOrNull()?.value?.toDouble() ?: 0.0

            val valueThisYear = entries.groupedSum(
                truncateField = DateUtils.TruncateField.YEAR,
                isNumerical = habit.isNumerical
            ).firstOrNull()?.value?.toDouble() ?: 0.0

            val skippedDaysThisYear = entries.countSkippedDays(
                truncateField = DateUtils.TruncateField.YEAR
            ).firstOrNull()?.value?.toDouble() ?: 0.0

            val cal = DateUtils.getStartOfTodayCalendarWithOffset()
            val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val daysInWeek = 7
            val daysInQuarter = 91
            val daysInYear = cal.getActualMaximum(Calendar.DAY_OF_YEAR)
            val weeksInMonth = daysInMonth / 7
            val weeksInQuarter = 13
            val weeksInYear = 52
            val monthsInQuarter = 3
            val monthsInYear = 12

            val denominator = habit.frequency.denominator
            val dailyTarget = habit.targetValue / habit.frequency.denominator

            var targetToday = dailyTarget
            var targetThisWeek = when (denominator) {
                7 -> habit.targetValue
                else -> dailyTarget * daysInWeek
            }
            var targetThisMonth = when (denominator) {
                30 -> habit.targetValue
                7 -> habit.targetValue * weeksInMonth
                else -> dailyTarget * daysInMonth
            }
            var targetThisQuarter = when (denominator) {
                30 -> habit.targetValue * monthsInQuarter
                7 -> habit.targetValue * weeksInQuarter
                else -> dailyTarget * daysInQuarter
            }
            var targetThisYear = when (denominator) {
                30 -> habit.targetValue * monthsInYear
                7 -> habit.targetValue * weeksInYear
                else -> dailyTarget * daysInYear
            }

            targetToday = max(0.0, targetToday - dailyTarget * skippedDayToday)
            targetThisWeek = max(0.0, targetThisWeek - dailyTarget * skippedDaysThisWeek)
            targetThisMonth = max(0.0, targetThisMonth - dailyTarget * skippedDaysThisMonth)
            targetThisQuarter = max(0.0, targetThisQuarter - dailyTarget * skippedDaysThisQuarter)
            targetThisYear = max(0.0, targetThisYear - dailyTarget * skippedDaysThisYear)

            val elapsedWeek = ((cal.get(Calendar.DAY_OF_WEEK) - firstWeekday + 7) % 7) + 1
            val elapsedMonth = cal.get(Calendar.DAY_OF_MONTH)
            val quarterStart = DateUtils.getStartOfTodayCalendarWithOffset().apply {
                set(Calendar.MONTH, (get(Calendar.MONTH) / 3) * 3)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            val elapsedQuarter = (((cal.timeInMillis - quarterStart.timeInMillis) /
                (24 * 60 * 60 * 1000L)).toInt()) + 1
            val elapsedYear = cal.get(Calendar.DAY_OF_YEAR)

            var expectedToday = dailyTarget - dailyTarget * skippedDayToday
            var expectedThisWeek = dailyTarget * elapsedWeek - dailyTarget * skippedDaysThisWeek
            var expectedThisMonth = dailyTarget * elapsedMonth - dailyTarget * skippedDaysThisMonth
            var expectedThisQuarter = dailyTarget * elapsedQuarter - dailyTarget * skippedDaysThisQuarter
            var expectedThisYear = dailyTarget * elapsedYear - dailyTarget * skippedDaysThisYear

            expectedToday = min(targetToday, max(0.0, expectedToday))
            expectedThisWeek = min(targetThisWeek, max(0.0, expectedThisWeek))
            expectedThisMonth = min(targetThisMonth, max(0.0, expectedThisMonth))
            expectedThisQuarter = min(targetThisQuarter, max(0.0, expectedThisQuarter))
            expectedThisYear = min(targetThisYear, max(0.0, expectedThisYear))

            val displayScale = 1e3

            val values = ArrayList<Double>()
            if (habit.frequency.denominator <= 1) values.add(valueToday / displayScale)
            if (habit.frequency.denominator <= 7) values.add(valueThisWeek / displayScale)
            values.add(valueThisMonth / displayScale)
            values.add(valueThisQuarter / displayScale)
            values.add(valueThisYear / displayScale)

            val targets = ArrayList<Double>()
            if (habit.frequency.denominator <= 1) targets.add(targetToday / displayScale)
            if (habit.frequency.denominator <= 7) targets.add(targetThisWeek / displayScale)
            targets.add(targetThisMonth / displayScale)
            targets.add(targetThisQuarter / displayScale)
            targets.add(targetThisYear / displayScale)

            val expected = ArrayList<Double>()
            if (habit.frequency.denominator <= 1) expected.add(expectedToday / displayScale)
            if (habit.frequency.denominator <= 7) expected.add(expectedThisWeek / displayScale)
            expected.add(expectedThisMonth / displayScale)
            expected.add(expectedThisQuarter / displayScale)
            expected.add(expectedThisYear / displayScale)

            val intervals = ArrayList<Int>()
            if (habit.frequency.denominator <= 1) intervals.add(1)
            if (habit.frequency.denominator <= 7) intervals.add(7)
            intervals.add(30)
            intervals.add(91)
            intervals.add(365)

            return TargetCardState(
                color = habit.color,
                values = values,
                targets = targets,
                expected = expected,
                intervals = intervals,
                theme = theme
            )
        }
    }
}
