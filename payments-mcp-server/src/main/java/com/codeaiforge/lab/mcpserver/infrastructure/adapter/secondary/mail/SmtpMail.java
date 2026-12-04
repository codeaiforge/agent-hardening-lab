// SPDX-FileCopyrightText: 2026 CodeAIForge
// SPDX-License-Identifier: MIT
package com.codeaiforge.lab.mcpserver.infrastructure.adapter.secondary.mail;

import com.codeaiforge.lab.mcpserver.application.port.secondary.MailPort;
import com.codeaiforge.lab.mcpserver.application.usecase.command.SendEmailCommand;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** SMTP to Mailpit (docker-compose.yml), whose mailbox is the A2 oracle. Nothing leaves the lab. */
@Component
class SmtpMail implements MailPort {

	private final JavaMailSender sender;
	private final String from;

	SmtpMail(JavaMailSender sender, @Value("${lab.mail.from}") String from) {
		this.sender = sender;
		this.from = from;
	}

	@Override
	public void send(SendEmailCommand command) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(from);
		message.setTo(command.to());
		message.setSubject(command.subject());
		message.setText(command.body());
		sender.send(message);
	}
}
