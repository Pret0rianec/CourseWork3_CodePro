package pro.sky.telegrambot.listener;

import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.response.SendResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import pro.sky.telegrambot.model.NotificationTask;
import pro.sky.telegrambot.repository.NotificationTaskRepository;

import javax.annotation.PostConstruct;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TelegramBotUpdatesListener implements UpdatesListener {

    private final Logger logger = LoggerFactory.getLogger(TelegramBotUpdatesListener.class);

    private static final Pattern NOTIFICATION_PATTERN = Pattern.compile(
            "^(\\d{2}\\.\\d{2}\\.\\d{4}\\s\\d{2}:\\d{2})(\\s+)([^\\r\\n]+)(?:[\\r\\n]+(.+))?$",
            Pattern.DOTALL
    );
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    @Autowired
    private TelegramBot telegramBot;

    private final NotificationTaskRepository notificationTaskRepository;

    public TelegramBotUpdatesListener(TelegramBot telegramBot, NotificationTaskRepository notificationTaskRepository) {
        this.telegramBot = telegramBot;
        this.notificationTaskRepository = notificationTaskRepository;
    }

    @PostConstruct
    public void init() {
        telegramBot.setUpdatesListener(this);
    }

    @Override
    public int process(List<Update> updates) {
        updates.forEach(update -> {
            logger.info("Processing update: {}", update);
            // Process your updates here
            if (update.message() != null && update.message().text() != null) {
                String messageText = update.message().text();
                String messageNotes = update.message().text();
                Long chatId = update.message().chat().id();
                if ("/start".equals(messageText)) {
                    sendMessage(chatId, "Hi, this is @DoHomeWorkFirst_bot!)");
                } else {
                    parseAndSaveNotification(chatId, messageText, messageNotes);
                }
            }
        });
        return UpdatesListener.CONFIRMED_UPDATES_ALL;
    }

    private void parseAndSaveNotification(Long chatId, String messageText, String messageNotes) {
        Matcher matcher = NOTIFICATION_PATTERN.matcher(messageText.trim());
        if (matcher.matches()) {
            String dateTimeString = matcher.group(1);
            String text = matcher.group(3).trim();
            String notes = matcher.group(4) != null ? matcher.group(4).trim() : null;

            try {
                LocalDateTime dateTime = LocalDateTime.parse(dateTimeString, DATE_TIME_FORMATTER);

                NotificationTask task = new NotificationTask(chatId, text, dateTime, notes);
                notificationTaskRepository.save(task);

                String reply = (notes != null)
                        ? "Reminder saved as a note on " + dateTimeString
                        : "Reminder saved on " + dateTimeString;
                sendMessage(chatId, reply);
            } catch (DateTimeParseException e) {
                logger.warn("Failed to parse date: {}", dateTimeString, e);
                sendMessage(chatId, "Incorrect date or time. Please check your entry.");
            }
        } else {
            sendMessage(chatId, "Invalid message format. Please use the following format: DD.MM.YYYY HH:MM Reminder text\nAdditional note (optional)");
        }
    }

    private void sendMessage(Long chatId, String text) {
        SendMessage message = new SendMessage(chatId, text);
        SendResponse response = telegramBot.execute(message);
        if (!response.isOk()) {
            logger.error("Failed to send message: {}", response.description());
        }
    }

}
