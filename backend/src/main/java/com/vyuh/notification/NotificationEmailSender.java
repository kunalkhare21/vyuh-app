package com.vyuh.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class NotificationEmailSender {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(NotificationEmailSender.class);

    private final ObjectProvider<JavaMailSender> senderProvider;
    private final boolean enabled;
    private final String fromAddress;
    private final String frontendUrl;

    public NotificationEmailSender(
            ObjectProvider<JavaMailSender> senderProvider,
            @Value("${vyuh.notifications.email.enabled:false}") boolean enabled,
            @Value("${vyuh.notifications.email.from:no-reply@vyuh.local}")
            String fromAddress,
            @Value("${vyuh.notifications.frontend-url:http://localhost:5173}")
            String frontendUrl) {
        this.senderProvider = senderProvider;
        this.enabled = enabled;
        this.fromAddress = fromAddress;
        this.frontendUrl = frontendUrl;
    }

    public boolean isDeliveryAvailable() {
        return enabled && senderProvider.getIfAvailable() != null;
    }

    public void send(Notification notification, String recipientEmail) {
        if (!enabled) {
            return;
        }
        JavaMailSender sender = senderProvider.getIfAvailable();
        if (sender == null) {
            LOGGER.warn(
                    "Email notification delivery is enabled but SMTP is not configured");
            return;
        }

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipientEmail);
        message.setSubject(notification.getTitle());
        message.setText(notification.getMessage()
                + "\n\nOpen Vyuh: " + frontendUrl);
        try {
            sender.send(message);
        } catch (MailException exception) {
            LOGGER.error(
                    "Could not deliver notification email id={}",
                    notification.getId(),
                    exception);
        }
    }
}
