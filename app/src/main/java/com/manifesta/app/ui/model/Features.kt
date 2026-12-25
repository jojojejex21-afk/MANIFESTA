package com.manifesta.app.ui.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mood
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WbTwilight
import com.manifesta.app.R

object Features {
    val today = listOf(
        FeatureItem("today_affirmation", R.string.today_affirmation_title, R.string.today_affirmation_desc, Icons.Outlined.FormatQuote),
        FeatureItem("today_ritual", R.string.today_ritual_title, R.string.today_ritual_desc, Icons.Outlined.WbTwilight),
        FeatureItem("today_reminder", R.string.today_reminder_title, R.string.today_reminder_desc, Icons.Outlined.Notifications)
    )

    val manifest = listOf(
        FeatureItem("academy", R.string.feat_academy, R.string.feat_academy_desc, Icons.Outlined.School),
        FeatureItem("loa", R.string.feat_loa, R.string.feat_loa_desc, Icons.Outlined.Psychology),
        FeatureItem("journal", R.string.feat_journal, R.string.feat_journal_desc, Icons.Outlined.MenuBook),
        FeatureItem("scripting", R.string.feat_scripting, R.string.feat_scripting_desc, Icons.Outlined.EditNote),
        FeatureItem("ketertarikan", R.string.feat_ketertarikan, R.string.feat_ketertarikan_desc, Icons.Outlined.AutoAwesome),
        FeatureItem("method369", R.string.feat_369, R.string.feat_369_desc, Icons.Outlined.Numbers),
        FeatureItem("affirmations", R.string.feat_affirmations, R.string.feat_affirmations_desc, Icons.Outlined.FormatQuote),
        FeatureItem("goals", R.string.feat_goals, R.string.feat_goals_desc, Icons.Outlined.Flag),
        FeatureItem("gratitude", R.string.feat_gratitude, R.string.feat_gratitude_desc, Icons.Outlined.Favorite),
        FeatureItem("visualization", R.string.feat_visualization, R.string.feat_visualization_desc, Icons.Outlined.Visibility),
        FeatureItem("challenge7", R.string.feat_challenge7, R.string.feat_challenge7_desc, Icons.Outlined.DateRange),
        FeatureItem("challenge30", R.string.feat_challenge30, R.string.feat_challenge30_desc, Icons.Outlined.CalendarMonth)
    )

    val wellness = listOf(
        FeatureItem("breathing", R.string.feat_breathing, R.string.feat_breathing_desc, Icons.Outlined.Air),
        FeatureItem("frequency_audio", R.string.feat_frequency, R.string.feat_frequency_desc, Icons.Outlined.GraphicEq),
        FeatureItem("mood", R.string.feat_mood, R.string.feat_mood_desc, Icons.Outlined.Mood)
    )

    val progress = listOf(
        FeatureItem("habit", R.string.feat_habit, R.string.feat_habit_desc, Icons.Outlined.CheckCircle),
        FeatureItem("ritual", R.string.feat_ritual, R.string.feat_ritual_desc, Icons.Outlined.WbTwilight),
        FeatureItem("calendar", R.string.feat_calendar, R.string.feat_calendar_desc, Icons.Outlined.CalendarToday),
        FeatureItem("goal_progress", R.string.feat_goal_progress, R.string.feat_goal_progress_desc, Icons.Outlined.TrendingUp)
    )
}
