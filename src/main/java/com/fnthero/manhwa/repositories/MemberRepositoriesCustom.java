package com.fnthero.manhwa.repositories;

import com.fnthero.manhwa.models.Member;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface MemberRepositoriesCustom {
    public Page<Member> list(Pageable pageable);

}
