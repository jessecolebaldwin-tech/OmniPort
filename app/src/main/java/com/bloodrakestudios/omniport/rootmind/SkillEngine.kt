package com.bloodrakestudios.omniport.rootmind

enum class SkillDomain {
    ANDROID_INTELLIGENCE,
    COMMAND_ENGINEERING,
    CONNECTIVITY,
    FILE_SYSTEMS,
    SECURITY_ENGINEERING,
    AUTOMATION
}

enum class VerifiedLearningEvent(val xp: Int) {
    VERIFIED_READ_ONLY_TASK(10),
    ACCURATE_DIAGNOSTIC(15),
    VERIFIED_SAFE_WORKFLOW(20),
    SAFE_FAILURE_RECOVERY(15),
    PREVENTED_UNSAFE_OPERATION(25),
    USER_CORRECTION_APPLIED(10)
}

data class SkillProgress(
    val domain: SkillDomain,
    val level: Int,
    val experience: Int,
    val nextLevelAt: Int
)

data class LearningReceipt(
    val taskId: String,
    val domain: SkillDomain,
    val event: VerifiedLearningEvent,
    val awardedXp: Int
)

/**
 * Progression is deliberately isolated from permissions. No method in this class can
 * create grants, change Android permissions, enable root, or authorize an operation.
 */
class SkillEngine {
    private val xpByDomain = SkillDomain.values().associateWith { 0 }.toMutableMap()
    private val completedTaskIds = mutableSetOf<String>()

    @Synchronized
    fun recordVerifiedEvent(
        taskId: String,
        domain: SkillDomain,
        event: VerifiedLearningEvent,
        independentlyVerified: Boolean
    ): LearningReceipt? {
        if (!independentlyVerified || taskId.isBlank()) return null
        if (!completedTaskIds.add(taskId)) return null

        val boundedAward = event.xp.coerceIn(0, 25)
        xpByDomain[domain] = (xpByDomain[domain] ?: 0) + boundedAward
        return LearningReceipt(taskId, domain, event, boundedAward)
    }

    @Synchronized
    fun progress(domain: SkillDomain): SkillProgress {
        val totalXp = xpByDomain[domain] ?: 0
        var remaining = totalXp
        var level = 1
        var threshold = 100
        while (remaining >= threshold && level < 20) {
            remaining -= threshold
            level += 1
            threshold = 100 + (level - 1) * 50
        }
        return SkillProgress(domain, level, remaining, threshold)
    }

    @Synchronized
    fun allProgress(): List<SkillProgress> = SkillDomain.values().map(::progress)
}
