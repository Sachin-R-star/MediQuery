package com.mediqueue.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final boolean twilioEnabled;
    private final String twilioAccountSid;
    private final String twilioAuthToken;
    private final String twilioFromNumber;
    private final boolean mailEnabled;
    private final String mailUsername;
    private final String clinicName;
    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final HttpClient httpClient = HttpClient.newHttpClient();

    public NotificationService(
            @Value("${app.twilio.enabled:false}") boolean twilioEnabled,
            @Value("${app.twilio.account-sid:}") String twilioAccountSid,
            @Value("${app.twilio.auth-token:}") String twilioAuthToken,
            @Value("${app.twilio.from-number:}") String twilioFromNumber,
            @Value("${app.mail.enabled:false}") boolean mailEnabled,
            @Value("${spring.mail.username:}") String mailUsername,
            @Value("${app.clinic.name:MediQueue Care Clinic}") String clinicName,
            ObjectProvider<JavaMailSender> mailSenderProvider
    ) {
        this.twilioEnabled = twilioEnabled;
        this.twilioAccountSid = twilioAccountSid;
        this.twilioAuthToken = twilioAuthToken;
        this.twilioFromNumber = twilioFromNumber;
        this.mailEnabled = mailEnabled;
        this.mailUsername = mailUsername;
        this.clinicName = clinicName;
        this.mailSenderProvider = mailSenderProvider;
    }

    public void sendSmsAlert(String toPhone, String message) {
        if (!twilioEnabled || twilioAccountSid.isBlank() || twilioAuthToken.isBlank() || twilioFromNumber.isBlank()) {
            log.info("[SMS Simulation] To={} | Message={}", toPhone, message);
            return;
        }
        try {
            String form = "To=" + encode(toPhone) + "&From=" + encode(twilioFromNumber) + "&Body=" + encode(message);
            String auth = Base64.getEncoder().encodeToString((twilioAccountSid + ":" + twilioAuthToken).getBytes(StandardCharsets.UTF_8));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.twilio.com/2010-04-01/Accounts/" + twilioAccountSid + "/Messages.json"))
                    .header("Authorization", "Basic " + auth)
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(form))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 300) {
                log.warn("Twilio SMS failed with status {}: {}", response.statusCode(), response.body());
            }
        } catch (Exception ex) {
            log.warn("Failed to send Twilio SMS to {}: {}", toPhone, ex.getMessage());
        }
    }

    public void sendEmailAlert(String toEmail, String subject, String body) {
        if (toEmail == null || toEmail.isBlank()) {
            return;
        }
        JavaMailSender sender = mailSenderProvider.getIfAvailable();
        if (!mailEnabled || sender == null || mailUsername.isBlank()) {
            log.info("[Email Simulation] To={} | Subject={} | Body={}", toEmail, subject, body);
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(mailUsername);
            msg.setTo(toEmail);
            msg.setSubject("[" + clinicName + "] " + subject);
            msg.setText(body);
            sender.send(msg);
        } catch (Exception ex) {
            log.warn("Failed to send email to {}: {}", toEmail, ex.getMessage());
        }
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
