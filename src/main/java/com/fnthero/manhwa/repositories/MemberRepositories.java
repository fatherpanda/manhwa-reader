package com.fnthero.manhwa.repositories;

import com.fnthero.manhwa.models.Member;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MemberRepositories extends JpaRepository<Member, Integer>, MemberRepositoriesCustom{
    public Member findMemberByNvId(String nvId);
    public Member findMemberByNvName(String nvName);
    public Member findFirstByAuthContains(String auth);
}
