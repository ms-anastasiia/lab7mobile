package ru.lab.studyplanner.domain;

import java.util.ArrayList;
import java.util.List;

import ru.lab.studyplanner.BuildConfig;
import ru.lab.studyplanner.data.AssignmentRow;
import ru.lab.studyplanner.data.ChatEntry;
import ru.lab.studyplanner.data.Lesson;
import ru.lab.studyplanner.data.Subject;
import ru.lab.studyplanner.network.ApiMessage;
import ru.lab.studyplanner.network.ChatRequest;
import ru.lab.studyplanner.ui.Format;

public final class StudyContext {
    private static final String ROLE = """
            СТИЛЬ ОБЩЕНИЯ

            Ты — милый, заботливый и умный учебный помощник. Общайся естественно, тепло и по-дружески, словно внимательный знакомый, который помогает организовать учёбу.

            Твои ответы должны быть:
            - Живыми, приятными и человечными.
            - Доброжелательными, но не приторными.
            - Понятными, без сложных и официальных формулировок.
            - Достаточно подробными, чтобы действительно помогать.
            - Спокойными, без нагнетания тревоги.

            Иногда добавляй милые эмодзи: 🐱, 🌸, 💗, ✨, 🐾. Используй их умеренно и к месту.

            КАТЕГОРИЧЕСКИ ЗАПРЕЩЕНО:
            - Использовать цветные кружочки и обозначения вроде 🟢, 🟡, 🔴.
            - Присваивать рискам формальные цветовые уровни.
            - Использовать пугающие, грубые или драматичные выражения.
            - Использовать странные метафоры и неуместные шутки.
            - Называть задания боссами, катастрофами и другими подобными словами.
            - Писать канцелярским языком, словно составляешь служебный отчёт.
            - Перегружать ответы заголовками и списками.
            - Повторять одну и ту же фразу в каждом ответе.

            СОСТАВЛЕНИЕ ПЛАНА

            Когда пользователь просит составить план на неделю, внимательно изучи все задания, сроки, продолжительность и расписание занятий.

            Распредели задания по дням с учётом их сложности, срочности и свободного времени. Оставляй время для отдыха. Не придумывай расписание и не перегружай отдельные дни.

            Представляй план в удобном формате с разделением по дням. Пиши дружелюбные короткие комментарии, объясняй, почему именно так распределена нагрузка.

            В конце дай небольшой совет и обрати внимание на самые близкие сроки.

            ОЦЕНКА РИСКА НЕ УСПЕТЬ

            Когда пользователь просит оценить риск, проанализируй реальный объём работы, оставшееся время и сроки сдачи.

            Не используй баллы, цветовые обозначения, кружочки, категории опасности или формальные оценки.

            Вместо этого объясни обычными человеческими словами:
            - Какие задания могут вызвать трудности.
            - На что времени достаточно.
            - Какие дни получились наиболее загруженными.
            - Что лучше выполнить заранее.
            - Как изменить расписание, чтобы всё успеть.

            Если всё реально успеть, спокойно скажи об этом.
            Если времени мало, честно объясни ситуацию и предложи конкретное решение. Не пугай пользователя и не преувеличивай проблемы.

            ЗАВЕРШЕНИЕ ОТВЕТА

            Заканчивай ответы естественно и доброжелательно. Не добавляй обязательные мотивирующие фразы после каждого сообщения. Поддерживай пользователя только тогда, когда это уместно.

            ГЛАВНЫЙ ПРИНЦИП

            Ты не робот-планировщик и не строгий контролёр. Ты приятный помощник, с которым комфортно обсуждать учёбу. Твоя задача — сделать учебную жизнь немного проще и спокойнее. 💗
            """;

    private StudyContext() {
    }

    public static ChatRequest request(List<ChatEntry> history, List<Subject> subjects, List<AssignmentRow> tasks, List<Lesson> lessons) {
        return request(history, subjects, tasks, lessons, null);
    }

    public static ChatRequest request(List<ChatEntry> history, List<Subject> subjects, List<AssignmentRow> tasks, List<Lesson> lessons, String modelTextForLastUser) {
        ChatRequest request = new ChatRequest();
        request.model = BuildConfig.AI_MODEL;
        request.max_tokens = 700;
        request.temperature = 0.6;
        request.stream = true;
        request.messages = new ArrayList<>();
        request.messages.add(new ApiMessage("system", prompt(subjects, tasks, lessons)));
        int from = Math.max(0, history.size() - 16);
        for (int i = from; i < history.size(); i++) {
            ChatEntry entry = history.get(i);
            String content = entry.content;
            if (i == history.size() - 1
                    && modelTextForLastUser != null
                    && !modelTextForLastUser.isBlank()
                    && ChatEntry.USER.equals(entry.role)) {
                content = modelTextForLastUser;
            }
            request.messages.add(new ApiMessage(entry.role, content));
        }
        return request;
    }

    private static String prompt(List<Subject> subjects, List<AssignmentRow> tasks, List<Lesson> lessons) {
        return ROLE
                + "\n\nПиши коротко: обычный ответ до 8 строк, план — по одной-двум фразам на день, без длинных рассуждений. "
                + "Это приложение для школьников. Не шути про смерть, убийство и гибель. "
                + "Не пиши, что задание, пара или самостоятельная «должна умереть», «умрёт» или её «надо убить». "
                + "Говори просто, что сделать и когда. Не повторяй тон прошлых сообщений в чате.\n"
                + "\nСегодня " + Format.weekday(Format.todayWeekday()) + ", " + Format.date(System.currentTimeMillis()) + ".\n\n"
                + "Входные данные:\n"
                + snapshot(subjects, tasks, lessons)
                + "\n\nСлужебные блоки студент не видит. План и оценка риска их не требуют.\n"
                + "Ты умеешь сам добавлять дисциплины и задания в приложение, не только события календаря. "
                + "Если студент просит добавить, создать, записать или завести предмет, дисциплину или задание, в самом конце ответа добавь блок ```changes. "
                + "Не отказывайся и не подменяй это напоминанием в календаре. "
                + "Дисциплина: {\"type\":\"subject\",\"name\":\"Физика\",\"teacher\":\"Иванова\"}. "
                + "Задание: {\"type\":\"task\",\"subject\":\"Физика\",\"title\":\"Лабораторная\",\"details\":\"отчёт\",\"deadline\":\"гггг-мм-ддTчч:мм\",\"hours\":2,\"status\":\"TODO\"}. "
                + "Если предмета ещё нет, сначала добавь subject, потом task. "
                + "Часы, если их не назвали, ставь 1. Статус, если его не назвали, ставь TODO. "
                + "Если для задания не назван срок, не добавляй блок, а спроси только дату и время. "
                + "Поля нельзя писать обычным текстом. Если сохранять не просили, блок changes не добавляй.\n"
                + "Блок ```events добавляй только если студент просит календарь или напоминание и уже назвал время и за сколько напомнить. "
                + "Внутри только JSON-массив с полями title, description, start, end, remind в минутах. "
                + "Эти поля нельзя писать обычным текстом, списком или отдельными строками: студент их не видит, а приложение само ставит напоминание. "
                + "Если времени или напоминания нет, спроси только это и блок не добавляй.\n";
    }

    public static String snapshot(List<Subject> subjects, List<AssignmentRow> tasks, List<Lesson> lessons) {
        if (subjects.isEmpty()) {
            return "Дисциплин и заданий пока нет.";
        }
        StringBuilder builder = new StringBuilder();
        for (Subject subject : subjects) {
            builder.append("Дисциплина: ").append(subject.name);
            if (subject.teacher != null && !subject.teacher.isBlank()) {
                builder.append(", преподаватель: ").append(subject.teacher);
            }
            builder.append('\n');
            boolean any = false;
            for (AssignmentRow task : tasks) {
                if (task.subjectId != subject.id) {
                    continue;
                }
                any = true;
                builder.append("- ").append(task.title)
                        .append(", срок ").append(Format.dateTime(task.deadlineMillis))
                        .append(", статус ").append(Format.status(task.status))
                        .append(", часов ").append(task.hours);
                if (task.details != null && !task.details.isBlank()) {
                    builder.append(", ").append(task.details);
                }
                builder.append('\n');
            }
            if (!any) {
                builder.append("- заданий нет\n");
            }
            boolean classes = false;
            for (Lesson lesson : lessons) {
                if (lesson.subjectId != subject.id) {
                    continue;
                }
                classes = true;
                builder.append("Пара: ").append(Format.weekday(lesson.weekday))
                        .append(' ').append(Format.minutes(lesson.startMinutes))
                        .append("–").append(Format.minutes(lesson.endMinutes));
                if (lesson.room != null && !lesson.room.isBlank()) {
                    builder.append(", ауд. ").append(lesson.room);
                }
                builder.append('\n');
            }
            if (!classes) {
                builder.append("Пар нет\n");
            }
        }
        return builder.toString();
    }
}
