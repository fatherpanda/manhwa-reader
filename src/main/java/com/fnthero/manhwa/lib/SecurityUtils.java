package com.fnthero.manhwa.lib;

import com.fnthero.manhwa.models.Member;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

public class SecurityUtils {

    private SecurityUtils() {
        // Private constructor for utility class
    }

    /**
     * 현재 SecurityContext에 인증된 Member 객체를 반환합니다.
     */
    public static Optional<Member> getCurrentMember() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof Member member) {
            return Optional.of(member);
        }
        return Optional.empty();
    }

    /**
     * 현재 인증된 사용자의 nvId를 반환하며, 미인증 시 "anon"을 반환합니다.
     */
    public static String getCurrentNvId() {
        return getCurrentMember().map(Member::getNvId).orElse("anon");
    }
}
