package ru.polytech.mediachat.data

internal data class DemoMessage(
    val author: String,
    val body: String,
    val kind: MessageKind = MessageKind.Text
)

internal data class DemoChat(val chat: Chat, val messages: List<DemoMessage>)

internal val demoChats = listOf(
    DemoChat(
        Chat(1, "Учебная группа", "УГ"),
        listOf(
            DemoMessage("Анна", "Всем привет! Собрала материалы для занятия с ребятами."),
            DemoMessage("Анна", "Снова в школу", MessageKind.Animation),
            DemoMessage("Анна", "Начнём с математики. Вот задание, которое покажем на экране."),
            DemoMessage("Анна", "Задание для занятия", MessageKind.Photo),
            DemoMessage("Михаил", "Если дети запутаются, покажем, как записать пример в столбик."),
            DemoMessage("Михаил", "Пример в столбик", MessageKind.Video),
            DemoMessage("Дарья", "А для урока русского у меня есть аудио. Послушайте перед занятием."),
            DemoMessage("Дарья", "Аудио для урока русского языка", MessageKind.Audio)
        )
    ),
    DemoChat(
        Chat(2, "Лабораторные", "ЛБ"),
        listOf(
            DemoMessage("Илья", "Сверим задания перед сдачей?"),
            DemoMessage("Анна", "Да, начнём с четвёртой лабораторной.")
        )
    ),
    DemoChat(
        Chat(3, "Курсовой проект", "КП"),
        listOf(
            DemoMessage("Михаил", "Добавил в план встречу на пятницу."),
            DemoMessage("Дарья", "Обсудим макет главного экрана.")
        )
    )
)
