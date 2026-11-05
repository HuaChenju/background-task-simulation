package org.example.event

import java.util.PriorityQueue

class EventCalendar {
    private val eventComparator: Comparator<ScheduledEvent> =
        compareBy<ScheduledEvent> { it.time }
            .thenBy { it.type }
            .thenBy { it.sequenceNumber }

    private val events = PriorityQueue<ScheduledEvent>(eventComparator)
    private var nextSequenceNumber: Int = 0

    fun add(event: ScheduledEvent) {
        check(event.sequenceNumber == -1) {
            "событие уже было добавлено в календарь"
        }

        event.sequenceNumber = nextSequenceNumber
        nextSequenceNumber++

        events.add(event)
    }

    fun next(): ScheduledEvent? = events.poll()

    fun cancelTaskGeneration() = events.removeIf { it.type == EventType.TASK_GENERATED }

    fun snapshot() = events.sortedWith(eventComparator)
}