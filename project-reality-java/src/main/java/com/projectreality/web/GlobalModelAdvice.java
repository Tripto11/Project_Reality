package com.projectreality.web;

import com.projectreality.service.CurrentUserService;
import com.projectreality.service.ProjectService;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.math.BigDecimal;

@ControllerAdvice
public class GlobalModelAdvice {

    private final CurrentUserService currentUser;

    public GlobalModelAdvice(CurrentUserService currentUser) {
        this.currentUser = currentUser;
    }

    @ModelAttribute("me")
    public Object me() {
        return currentUser.current().orElse(null);
    }

    /** Money formatter usable from templates: ${@fmt.money(view.expenditure())} */
    @ModelAttribute("fmt")
    public Formatter formatter() {
        return new Formatter();
    }

    public static class Formatter {
        public String money(BigDecimal taka) {
            return ProjectService.money(taka);
        }
        public String pct(double v) {
            return (v == Math.floor(v) ? String.valueOf((long) v)
                    : String.format("%.1f", v)) + "%";
        }
    }
}
