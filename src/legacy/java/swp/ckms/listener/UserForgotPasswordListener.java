package com.swp.ckms.listener;

import com.swp.ckms.event.ForgotPasswordEvent;
import com.swp.ckms.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class UserForgotPasswordListener {

    private final EmailService emailService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleForgotPasswordEvent(ForgotPasswordEvent event) {
        log.info("Handling ForgotPasswordEvent for user: {}", event.getUser().getEmail());
        emailService.sendResetPasswordEmail(
                event.getUser().getEmail(), 
                event.getUser().getFullName(), 
                event.getResetLink()
        );
    }
}
