package com.pnu.quitvape.telegram;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;

@Slf4j
@Component
public class QuitVapeBot extends TelegramLongPollingBot {

    private final String username;

    public QuitVapeBot(@Value("${app.telegram.bot-username}") String username,
                       @Value("${app.telegram.bot-token}") String token) {
        super(token);
        this.username = username;
    }

    @Override
    public String getBotUsername() {
        return username;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) return;

        String text = update.getMessage().getText();
        Long chatId = update.getMessage().getChatId();

        String reply = switch (text) {
            case "/start"     -> "Вітаю! Я допоможу вам кинути вейп. Введіть /link <код> для зв'язку з акаунтом.";
            case "/streak"    -> "Ваша поточна серія днів без вейпу: ...";
            case "/checkin"   -> "Як пройшов сьогоднішній день? /clean або /slipped";
            default            -> "Невідома команда. Спробуйте /start";
        };

        try {
            execute(SendMessage.builder().chatId(chatId).text(reply).build());
        } catch (TelegramApiException e) {
            log.error("Telegram send failed", e);
        }
    }
}
