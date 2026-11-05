package org.example

import org.example.org.example.Buffer
import org.example.org.example.Task

class PlacementDispatcher(
    private val buffer: Buffer,
    private val selectionDispatcher: SelectionDispatcher,
    private val statistics: StatisticsCollector
) {
    fun placeTask(task: Task, time: Double) {
        val displacedTask = buffer.put(task, time)

        if (displacedTask != null) {
            statistics.recordRejected(displacedTask)
        }

        selectionDispatcher.dispatchAvailableTasks(time)
    }
}