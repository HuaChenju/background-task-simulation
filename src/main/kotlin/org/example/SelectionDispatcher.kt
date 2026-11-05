package org.example

import org.example.event.EventCalendar
import org.example.event.WorkerReleasedEvent
import org.example.org.example.Buffer

class SelectionDispatcher(
    private val buffer: Buffer,
    private val workers: List<Worker>,
    private val eventCalendar: EventCalendar,
    private val observer: SimulationObserver? = null,
) {
    var workerPointer = 0
        private set
    private var workersCnt: Int

    init {
        require(workers.isNotEmpty()) {
            "Воркеры должны быть"
        }

        workersCnt = workers.size
    }

    fun dispatchAvailableTasks(time: Double) {
        while (true) {
            val workerInd = findFreeWorkerInd() ?: return
            val task = buffer.extractHighestPriority() ?: return

            val worker = workers[workerInd]
            val endTime = worker.startProcessing(task, time)

            workerPointer = (workerInd + 1) % workersCnt

            eventCalendar.add(
                WorkerReleasedEvent(endTime, worker, task)
            )
            observer?.onServiceStarted(task, worker)
        }
    }

    private fun findFreeWorkerInd(): Int? {
        for (offset in workers.indices) {
            if (workers[(offset + workerPointer) % workersCnt].isFree()) {
                return (offset + workerPointer) % workersCnt
            }
        }

        return null
    }
}
