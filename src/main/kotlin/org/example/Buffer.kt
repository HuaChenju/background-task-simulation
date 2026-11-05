package org.example.org.example

import org.example.SimulationObserver

class Buffer(private val capacity: Int, private val observer: SimulationObserver? = null) {
    init {
        require(capacity > 0) {
            "Емкость буфера должна быть положительным числом"
        }
    }

    private val slots = MutableList<Task?>(capacity) { null}
    var putPointer: Int = 0
        private set

    fun put(task: Task, time: Double): Task? {
        for (offset in 0..<capacity) {
            val slot = (putPointer + offset) % capacity
            if (slots[slot] == null) {
                task.markBuffered(time)
                slots[slot] = task
                putPointer = (slot + 1) % capacity
                observer?.onTaskPlaced(task, slot, displaced = null)
                return null
            }
        }

        return replaceUnderPointer(task, time)
    }

    fun extractHighestPriority(): Task? {
        var indBestTask = -1;
        for ((index, task) in slots.withIndex()) {
            if (task == null) {
                continue
            }

            if (indBestTask == -1 || taskComparator.compare(task, slots[indBestTask]) < 0) {
                indBestTask = index
            }
        }

        if (indBestTask == -1) {
            return null
        }

        val taskExtract = checkNotNull(slots[indBestTask])
        slots[indBestTask] = null
        observer?.onTaskSelected(taskExtract, indBestTask)

        return taskExtract
    }

    fun snapshot() = slots.toList()

    private fun replaceUnderPointer(task: Task, time: Double): Task {
        val slot = putPointer
        val displacedTask = slots[slot]!!
        task.markBuffered(time)
        displacedTask.markRejected(time)
        slots[slot] = task
        putPointer = (slot + 1) % capacity
        observer?.onTaskPlaced(task, slot, displacedTask)

        return displacedTask
    }

    private val taskComparator: Comparator<Task> =
        compareBy<Task> { it.priority}
            .thenBy { checkNotNull(it.bufferEnteredAt) }
            .thenBy { it.id }
}
