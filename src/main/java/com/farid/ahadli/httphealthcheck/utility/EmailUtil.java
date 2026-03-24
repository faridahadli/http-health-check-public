package com.farid.ahadli.httphealthcheck.utility;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class EmailUtil {

  JavaMailSender mailSender;
  String from;

  public EmailUtil(JavaMailSender mailSender, @Value("${spring.mail.from}") String from) {
    this.from = from;
    this.mailSender = mailSender;
  }

  public void sendMail(String subject, String body, String... to) {
    SimpleMailMessage mail = new SimpleMailMessage();
    mail.setFrom(from);
    mail.setTo(to);
    mail.setSubject(subject);
    mail.setText(body);
    mailSender.send(mail);
  }
}
