package org.example.event

import org.example.Worker
import org.example.org.example.Task

class WorkerReleasedEvent(
    time: Double,
    val worker: Worker,
    val task: Task,
) : ScheduledEvent(time) {
    override val type: EventType = EventType.WORKER_RELEASED
}