package org.example

import org.example.org.example.Task

interface SimulationObserver {
    fun onTaskPlaced(task: Task, slot: Int, displaced: Task?)
    fun onTaskSelected(task: Task, slot: Int)
    fun onServiceStarted(task: Task, worker: Worker)
}
