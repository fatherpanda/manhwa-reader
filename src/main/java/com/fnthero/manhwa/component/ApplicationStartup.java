package com.fnthero.manhwa.component;

import com.fnthero.manhwa.models.Member;
import com.fnthero.manhwa.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ApplicationStartup {
    private boolean isFirstRun = true;
    private final MemberService memberService;

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        if (isFirstRun) {
            Member member=memberService.getAuth("ADMIN");
            if(member!=null) {
                isFirstRun = false;
            }
        }
    }

    public void setFirstRun(boolean isRun) {
        isFirstRun = isRun;
    }
    public boolean getFirstRun() {
        return isFirstRun;
    }

}
