package org.example

import org.example.org.example.Task

class StatisticsCollector {
    private val statsBySource: MutableMap<Int, SourceStats> = mutableMapOf()
    private val busyTimeByWorker: MutableMap<Int, Double> = mutableMapOf()

    fun recordGenerated(task: Task) = getOrCreateSourceStats(task.sourceId).generatedCount++
    fun recordRejected(task: Task) = getOrCreateSourceStats(task.sourceId).rejectedCount++

    fun recordCompleted(task: Task, worker: Worker) {
        val bufferEnteredAt = checkNotNull(task.bufferEnteredAt) { "поле bufferEnteredAt не заполнено" }
        val serviceStartedAt = checkNotNull(task.serviceStartedAt) { "поле serviceStartedAt не заполнено" }
        val completedAt = checkNotNull(task.completedAt) { "поле completedAt не заполнено" }

        val waitDuration = serviceStartedAt - bufferEnteredAt
        val serviceDuration = completedAt - serviceStartedAt

        val stats = getOrCreateSourceStats(task.sourceId)

        stats.completedCount++
        stats.waitingTimeSum += waitDuration
        stats.waitingTimeSquaredSum += waitDuration * waitDuration
        stats.serviceTimeSum += serviceDuration
        stats.serviceTimeSquaredSum += serviceDuration * serviceDuration

        busyTimeByWorker[worker.id] =
            (busyTimeByWorker[worker.id] ?: 0.0) + serviceDuration
    }

    fun getGeneratedCount(sourceId: Int): Int = statsBySource[sourceId]?.generatedCount ?: 0

    fun getRejectedCount(sourceId: Int): Int = statsBySource[sourceId]?.rejectedCount ?: 0

    fun getCompletedCount(sourceId: Int): Int = statsBySource[sourceId]?.completedCount ?: 0

    fun getRejectProbability(sourceId: Int): Double? {
        val stats = statsBySource[sourceId] ?: return null
        if (stats.generatedCount == 0) return null

        return stats.rejectedCount.toDouble() / stats.generatedCount
    }

    fun getAverageWaitingTime(sourceId: Int): Double? {
        val stats = statsBySource[sourceId] ?: return null
        if (stats.completedCount == 0) return null

        return stats.waitingTimeSum / stats.completedCount
    }

    fun getAverageServiceTime(sourceId: Int): Double? {
        val stats = statsBySource[sourceId] ?: return null
        if (stats.completedCount == 0) return null

        return stats.serviceTimeSum / stats.completedCount
    }

    fun getAverageSystemTime(sourceId: Int): Double? {
        val stats = statsBySource[sourceId] ?: return null
        if (stats.completedCount == 0) return null

        return (stats.waitingTimeSum + stats.serviceTimeSum) / stats.completedCount
    }

    fun getWaitingTimeVariance(sourceId: Int): Double? {
        val stats = statsBySource[sourceId] ?: return null
        if (stats.completedCount == 0) return null

        val average = stats.waitingTimeSum / stats.completedCount
        return (stats.waitingTimeSquaredSum / stats.completedCount - average * average).coerceAtLeast(0.0)
    }

    fun getServiceTimeVariance(sourceId: Int): Double? {
        val stats = statsBySource[sourceId] ?: return null
        if (stats.completedCount == 0) return null

        val average = stats.serviceTimeSum / stats.completedCount
        return (stats.serviceTimeSquaredSum / stats.completedCount - average * average).coerceAtLeast(0.0)
    }

    fun getWorkerUtilization(workerId: Int, totalTime: Double): Double? {
        if (totalTime == 0.0) return null
        val busyTime = busyTimeByWorker[workerId] ?: return 0.0

        return busyTime / totalTime
    }

    private fun getOrCreateSourceStats(sourceId: Int) = statsBySource.getOrPut(sourceId) { SourceStats() }

    private class SourceStats {
        var generatedCount: Int = 0
        var rejectedCount: Int = 0
        var completedCount: Int = 0
        var waitingTimeSum: Double = 0.0
        var waitingTimeSquaredSum: Double = 0.0
        var serviceTimeSum: Double = 0.0
        var serviceTimeSquaredSum: Double = 0.0
    }
}
