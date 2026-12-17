package com.stayflow.stayflow.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    @Autowired(required = false)
    private JavaMailSender mailSender;

    public boolean sendEmail(String toEmail, String subject, String body) {
        if (toEmail == null || toEmail.trim().isEmpty()) {
            return false;
        }
        try {
            if (mailSender != null) {
                SimpleMailMessage msg = new SimpleMailMessage();
                msg.setTo(toEmail.trim());
                msg.setSubject(subject);
                msg.setText(body);
                mailSender.send(msg);
                System.out.println("📧 Real Email sent to: " + toEmail);
                return true;
            }
        } catch (Exception e) {
            System.out.println("⚠️ Email SMTP not configured yet (" + e.getMessage() + "). Simulated log:");
        }
        System.out.println("📩 [EMAIL ALERT LOG] To: " + toEmail + " | Subject: " + subject + "\n" + body);
        return false;
    }
}