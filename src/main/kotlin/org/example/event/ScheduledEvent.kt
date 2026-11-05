package org.example.event

abstract class ScheduledEvent(val time: Double) {
    abstract val type: EventType
    var sequenceNumber: Int = -1
        internal set
}