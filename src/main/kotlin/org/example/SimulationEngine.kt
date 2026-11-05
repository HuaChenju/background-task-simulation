package org.example

import org.example.event.EventCalendar
import org.example.event.ScheduledEvent
import org.example.event.TaskGeneratedEvent
import org.example.event.WorkerReleasedEvent

class SimulationEngine(
    private val sources: List<Source>,
    private val eventCalendar: EventCalendar,
    private val placementDispatcher: PlacementDispatcher,
    private val selectionDispatcher: SelectionDispatcher,
    private val statistics: StatisticsCollector,
    private val taskLimit: Int,
) {
    var currentTime: Double = 0.0
        private set
    private var generatedTaskCount: Int = 0

    init {
        require(taskLimit > 0) { "Количество задач должно быть положительным число" }
        require(sources.isNotEmpty()) { "Источники должны быть" }

        sources.forEach {
            eventCalendar.add(
                TaskGeneratedEvent(it.getNextGenerationTime(0.0), it)
            )
        }
    }

    fun step(): ScheduledEvent? {
        val event = eventCalendar.next() ?: return null

        currentTime = event.time
        when (event) {
            is TaskGeneratedEvent -> processTaskGenerated(event)
            is WorkerReleasedEvent -> processWorkerReleased(event)
        }

        return event
    }

    fun run() {
        var flag = step()

        while (flag != null) {
            flag = step()
        }
    }

    private fun processTaskGenerated(event: TaskGeneratedEvent) {
        val task = event.source.generateTask(++generatedTaskCount, currentTime)
        statistics.recordGenerated(task)

        if (generatedTaskCount < taskLimit) {
            eventCalendar.add(
                TaskGeneratedEvent(event.source.getNextGenerationTime(currentTime), event.source)
            )
        } else {
            eventCalendar.cancelTaskGeneration()
        }

        placementDispatcher.placeTask(task, currentTime)
    }

    private fun processWorkerReleased(event: WorkerReleasedEvent) {
        val task = event.worker.finishProcessing(currentTime)
        statistics.recordCompleted(task, event.worker)
        selectionDispatcher.dispatchAvailableTasks(currentTime)
    }
}