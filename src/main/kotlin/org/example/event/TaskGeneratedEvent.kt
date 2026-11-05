package org.example.event

import org.example.Source

class TaskGeneratedEvent(
    time: Double,
    val source: Source,
) : ScheduledEvent(time) {
    override val type: EventType = EventType.TASK_GENERATED
}