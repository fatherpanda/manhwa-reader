package com.fnthero.manhwa.service;

import com.fnthero.manhwa.models.Member;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LoginService implements UserDetailsService {
    private final MemberService memberService;

    @Override
    public Member loadUserByUsername(String username) throws UsernameNotFoundException {
        Member member = memberService.view(username);
        if (member == null) {
            throw new UsernameNotFoundException("User not found: " + username);
        }
        return member;
    }

}
