package com.swp.ckms.event;

import com.swp.ckms.entity.User;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

@Getter
public class ForgotPasswordEvent extends ApplicationEvent {
    private final User user;
    private final String resetLink;

    public ForgotPasswordEvent(Object source, User user, String resetLink) {
        super(source);
        this.user = user;
        this.resetLink = resetLink;
    }
}
