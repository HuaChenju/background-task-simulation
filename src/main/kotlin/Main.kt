package org.example

import org.example.event.EventCalendar
import org.example.event.ScheduledEvent
import org.example.event.TaskGeneratedEvent
import org.example.event.WorkerReleasedEvent
import org.example.org.example.Buffer
import org.example.org.example.Task

fun main() {
    println("1 — обычный режим")
    println("2 — пошаговый режим")

    val mode = readln().trim()
    require(mode == "1" || mode == "2") { "Неизвестный режим" }

    val taskLimit = if (mode == "1") 1000 else 20

    val sources = listOf(
        Source(id = 1, priority = 1, minInterval = 2.0, maxInterval = 4.0),
        Source(id = 2, priority = 2, minInterval = 3.0, maxInterval = 5.0),
    )

    val workers = listOf(
        Worker(id = 1, meanServiceTime = 2.0),
        Worker(id = 2, meanServiceTime = 2.0),
        Worker(id = 3, meanServiceTime = 2.0),
        Worker(id = 4, meanServiceTime = 2.0),
        Worker(id = 5, meanServiceTime = 2.0),
    )

    val stepLog = if (mode == "2") StepLog() else null
    val buffer = Buffer(capacity = 3, observer = stepLog)
    val calendar = EventCalendar()
    val statistics = StatisticsCollector()

    val selectionDispatcher = SelectionDispatcher(
        buffer = buffer,
        workers = workers,
        eventCalendar = calendar,
        observer = stepLog,
    )

    val placementDispatcher = PlacementDispatcher(
        buffer = buffer,
        selectionDispatcher = selectionDispatcher,
        statistics = statistics,
    )

    val engine = SimulationEngine(
        sources = sources,
        eventCalendar = calendar,
        placementDispatcher = placementDispatcher,
        selectionDispatcher = selectionDispatcher,
        statistics = statistics,
        taskLimit = taskLimit,
    )

    if (stepLog == null) {
        runAutomatic(engine)
    } else {
        runStepByStep(engine, calendar, buffer, workers, selectionDispatcher, sources, statistics, stepLog)
    }

    println("Моделирование завершено. Время: ${engine.currentTime}")
    printStatistics(statistics, sources, workers, engine.currentTime)
}

private fun printStatistics(
    statistics: StatisticsCollector,
    sources: List<Source>,
    workers: List<Worker>,
    currentTime: Double,
) {
    for (source in sources) {
        val id = source.id
        println()
        println("Источник $id")
        println("  Создано: ${statistics.getGeneratedCount(id)}")
        println("  Обработано: ${statistics.getCompletedCount(id)}")
        println("  Отказов: ${statistics.getRejectedCount(id)}")
        println("  Отказы, %: ${percentageLabel(statistics.getRejectProbability(id))}")
        println("  Среднее ожидание: ${statistics.getAverageWaitingTime(id) ?: "нет данных"}")
        println("  Среднее обслуживание: ${statistics.getAverageServiceTime(id) ?: "нет данных"}")
        println("  Среднее пребывание: ${statistics.getAverageSystemTime(id) ?: "нет данных"}")
        println("  Дисперсия ожидания: ${statistics.getWaitingTimeVariance(id) ?: "нет данных"}")
        println("  Дисперсия обслуживания: ${statistics.getServiceTimeVariance(id) ?: "нет данных"}")
    }

    println()
    for (worker in workers) {
        val currentTaskBusyTime = worker.currentTask?.let { task ->
            currentTime - checkNotNull(task.serviceStartedAt)
        } ?: 0.0

        // Коллектор уже учитывает завершённые задачи; добавляем только текущую.
        val utilization = statistics.getWorkerUtilization(worker.id, currentTime)?.let {
            it + currentTaskBusyTime / currentTime
        }
        println("Загрузка worker ${worker.id}: ${percentageLabel(utilization)}")
    }
}

private fun runAutomatic(engine: SimulationEngine) {
    engine.run()
}

private fun runStepByStep(
    engine: SimulationEngine,
    calendar: EventCalendar,
    buffer: Buffer,
    workers: List<Worker>,
    selectionDispatcher: SelectionDispatcher,
    sources: List<Source>,
    statistics: StatisticsCollector,
    stepLog: StepLog,
) {
    var stepNumber = 0

    while (true) {
        val event = engine.step() ?: break
        stepNumber++

        println()
        println("Шаг $stepNumber")
        println("Время: ${engine.currentTime}")
        println("Обработано: ${eventLabel(event)}")
        stepLog.printActions()

        println("Буфер: указатель записи = ${buffer.putPointer}")
        buffer.snapshot().forEachIndexed { index, task ->
            println("  [$index] ${taskLabel(task)}")
        }

        println("Worker: указатель выбора = ${selectionDispatcher.workerPointer}")
        workers.forEachIndexed { index, worker ->
            println("  [$index] Worker ${worker.id}: ${taskLabel(worker.currentTask)}")
        }

        println("Будущие события:")
        println("Время\tСобытие\t№ события")
        for (scheduled in calendar.snapshot()) {
            println(
                "${scheduled.time}\t${eventLabel(scheduled)}\t${scheduled.sequenceNumber}"
            )
        }

        printStatistics(statistics, sources, workers, engine.currentTime)
        println()
        print("Enter — следующий шаг")
        readln()
    }
}

private class StepLog : SimulationObserver {
    private val actions = mutableListOf<String>()

    override fun onTaskPlaced(task: Task, slot: Int, displaced: Task?) {
        actions.add("Создана заявка ${taskNumber(task)}")
        if (displaced != null) {
            actions.add("Отказ: ${taskNumber(displaced)} вытеснена из ячейки [$slot] под указателем")
        }
        actions.add("${taskNumber(task)} помещена в ячейку [$slot]")
    }

    override fun onTaskSelected(task: Task, slot: Int) {
        actions.add("${taskNumber(task)} выбрана из ячейки [$slot], приоритет ${task.priority}")
    }

    override fun onServiceStarted(task: Task, worker: Worker) {
        actions.add("${taskNumber(task)} передана на Worker ${worker.id}")
    }

    fun printActions() {
        for (action in actions) println("  $action")
        actions.clear()
    }
}

private fun taskNumber(task: Task) = "И${task.sourceId}/№${task.id}"

private fun eventLabel(event: ScheduledEvent): String = when (event) {
    is TaskGeneratedEvent -> "Источник ${event.source.id}: генерация задачи"
    is WorkerReleasedEvent ->
        "Worker ${event.worker.id}: завершение задачи №${event.task.id} (источник ${event.task.sourceId})"
    else -> event.type.name
}

private fun percentageLabel(value: Double?): String =
    value?.let { "%.2f%%".format(it * 100) } ?: "нет данных"

private fun taskLabel(task: Task?): String {
    return if (task == null) {
        "пусто"
    } else {
        "${taskNumber(task)}, приоритет ${task.priority}, ${task.status}"
    }
}
