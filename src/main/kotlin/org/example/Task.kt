package org.example.org.example

import org.example.TaskStatus

class Task(
    val id: Int,
    val sourceId: Int,
    val priority: Int,
    val createdAt: Double,
) {
    var status = TaskStatus.CREATED
        private set

    var bufferEnteredAt: Double? = null
        private set

    var serviceStartedAt: Double? = null
        private set

    var completedAt: Double? = null
        private set

    var rejectedAt: Double? = null
        private set

    fun markBuffered(time: Double) {
        check(status == TaskStatus.CREATED) {
            "Поместить в буфер можно только созданную задачу"
        }
        bufferEnteredAt = time
        status = TaskStatus.IN_BUFFER
    }

    fun markProcessing(time: Double) {
        check(status == TaskStatus.IN_BUFFER) {
            "Начать обработку можно только для задачи в буфере"
        }
        serviceStartedAt = time
        status = TaskStatus.PROCESSING
    }

    fun markCompleted(time: Double) {
        check(status == TaskStatus.PROCESSING) {
            "Завершить обработку можно только для задачи в исполнении"
        }
        completedAt = time
        status = TaskStatus.COMPLETED
    }

    fun markRejected(time: Double) {
        check(status == TaskStatus.IN_BUFFER) {
            "Отменить обработку можно только для задачи в буфере"
        }
        rejectedAt = time
        status = TaskStatus.REJECTED
    }
}