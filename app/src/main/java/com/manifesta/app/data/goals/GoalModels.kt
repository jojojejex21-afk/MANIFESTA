package com.manifesta.app.data.goals

data class Milestone(val id: Long, val text: String, val done: Boolean)

data class Goal(
    val id: Long,
    val title: String,
    val note: String,
    val targetDay: Long?,
    val createdAt: Long,
    val completedAt: Long?,
    val milestones: List<Milestone>
) {
    val isAchieved: Boolean get() = completedAt != null

    /** 0..1. Tujuan tercapai = 1; tanpa langkah = 0; selain itu rasio langkah selesai. */
    val progress: Float
        get() = when {
            isAchieved -> 1f
            milestones.isEmpty() -> 0f
            else -> milestones.count { it.done }.toFloat() / milestones.size
        }
}

data class GoalStats(
    val active: Int,
    val achieved: Int,
    val averageProgress: Float,
    val upcoming: List<Goal>
)

object GoalRules {
    /** Sisa hari ke tanggal target; null jika tidak ada target atau sudah tercapai. Negatif = terlambat. */
    fun daysLeft(goal: Goal, today: Long): Long? =
        if (goal.isAchieved) null else goal.targetDay?.minus(today)

    fun stats(goals: List<Goal>, today: Long): GoalStats {
        val active = goals.filter { !it.isAchieved }
        return GoalStats(
            active = active.size,
            achieved = goals.size - active.size,
            averageProgress = if (active.isEmpty()) 0f else active.map { it.progress }.average().toFloat(),
            upcoming = active.filter { it.targetDay != null }.sortedBy { it.targetDay }.take(3)
        )
    }
}
