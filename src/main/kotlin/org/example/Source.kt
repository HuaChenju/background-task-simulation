package org.example

import org.example.org.example.Task
import kotlin.random.Random

class Source(
    private val minInterval: Double,
    private val maxInterval: Double,
    val priority: Int,
    val id: Int,
) {
    init {
        require(0 < minInterval && minInterval < maxInterval)
    }

    fun generateTask(taskId: Int, time: Double) = Task(taskId, id, priority, time)

    fun getNextGenerationTime(time: Double) = Random.nextDouble(minInterval, maxInterval) + time

}