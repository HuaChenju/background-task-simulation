package org.example

import org.example.org.example.Task
import kotlin.math.ln
import kotlin.random.Random

class Worker(
    private val meanServiceTime: Double,
    val id: Int
) {
    init {
        require(meanServiceTime > 0) {
            "Средняя продолжительность обслуживания должна быть положительная"
        }
    }

    var currentTask: Task? = null
        private set

    fun isFree() = currentTask == null

    fun finishProcessing(time: Double): Task {
        val task = currentTask ?: throw IllegalStateException("Нельзя вершить обработку для свободного воркера")

        task.markCompleted(time)
        currentTask = null

        return task
    }

    fun startProcessing(task: Task, time: Double): Double {
        check(currentTask == null) {
            "нельзя назначить задачу занятому воркеру"
        }

        task.markProcessing(time)
        currentTask = task

        return time + generateServiceDuration()
    }

    private fun generateServiceDuration(): Double {
        val u = Random.nextDouble()
        return -meanServiceTime * ln(1 - u)
    }

}