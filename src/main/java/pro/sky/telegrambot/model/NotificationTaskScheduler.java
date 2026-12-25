package pro.sky.telegrambot.model;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.response.SendResponse;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import pro.sky.telegrambot.repository.NotificationTaskRepository;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;

@Service
public class NotificationTaskScheduler {
    private final Logger logger = (Logger) LoggerFactory.getLogger(NotificationTaskScheduler.class);
    private final NotificationTaskRepository notificationTaskRepository;
    private final TelegramBot telegramBot;

    public NotificationTaskScheduler(NotificationTaskRepository notificationTaskRepository, TelegramBot telegramBot) {
        this.notificationTaskRepository = notificationTaskRepository;
        this.telegramBot = telegramBot;
    }

    @Scheduled(cron = "0 0/1 * * * *")
    public void checkNotifications() {
        LocalDateTime currentMinute = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        List<NotificationTask> tasks = notificationTaskRepository.findAllByDateTime(currentMinute);

        logger.info("Checking notifications for {}: tasks found — {} ", currentMinute, tasks.size());
        for (NotificationTask task : tasks) {
            String messageText = buildNotificationText(task);
            SendMessage message = new SendMessage(task.getChatId(), messageText);

            SendResponse response = telegramBot.execute(message);
            if (response.isOk()) {
                logger.info("Notification (key={}) successfully sent to chat {}", task.getKey(), task.getChatId());
                notificationTaskRepository.delete(task);
            } else {
                logger.error("Error sending notification (key={}): {}", task.getKey(), response.description());
            }
        }
    }

    private String buildNotificationText(NotificationTask task) {
        if (task.getNotes() != null && !task.getNotes().isBlank()) {
            return task.getText() + "\n\nNotes: " + task.getNotes();
        }
        return task.getText();
    }

}
