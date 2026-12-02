package com.fnthero.manhwa.service;


import com.fnthero.manhwa.models.Member;
import com.fnthero.manhwa.repositories.MemberRepositories;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

@Service
public class MemberService {
    @Autowired
    MemberRepositories memberRepositories;


    public Member view(String nv_id) {
        return memberRepositories.findMemberByNvId(nv_id);
    }

//    public Member viewByAdmin(String nv_id) {
//        Member memberVO = view(nv_id);
//        if (memberVO.getNv_level() != 10)
//            memberVO = null;
//        return memberVO;
//    }

    public Page<Member> list(Pageable pageable) {
        return memberRepositories.list(pageable);
    }
    public List<Member> list() {
        return memberRepositories.findAll();
    }
    public boolean update(Member member) {
        boolean isResult=true;
        try {
            memberRepositories.save(member);
        } catch (Exception e) {
            isResult=false;
        }
        return isResult;
    }


    public boolean delete(String nv_id) {
        boolean isResult=true;
        try {
            Member member=memberRepositories.findMemberByNvId(nv_id);
            memberRepositories.delete(member);
        } catch (Exception ex) {
            // 저장 실패
            isResult=false;
        }
        return isResult;


    }


    public void delete(String nv_idArr[]) {
        for (String nv_id : nv_idArr) {
            delete(nv_id);
        }
    }
    public boolean isExistId(String nvId) {
        boolean result = false;
        Member member = memberRepositories.findMemberByNvId(nvId);
        if (member != null) {
            result = true;
        }
        return result;
    }

    public boolean isExistName(String nvName) {
        boolean result = false;
        Member member = memberRepositories.findMemberByNvName(nvName);
        if (member != null) {
            result = true;
        }
        return result;
    }
//    public List<MemberVO> list(int page, int psize, List<SearchBean> searchList) {
//        return memberDao.list(page, psize, "", searchList);
//    }
//
//    public List<MemberVO> list(int page, int psize, String ca_id, List<SearchBean> searchList) {
//        return memberDao.list(page, psize, ca_id, searchList);
//    }
//
//    public List<MemberVO> listByAdmin(int page, int psize) {
//        return memberDao.listByAdmin(page, psize);
//    }
//
//    public List<MemberVO> listByGroupIdx(int groupIdx) {
//        return memberDao.list(groupIdx);
//    }

    public boolean insert(Member member) {
        boolean isResult=false;
        String resultMsg = "";
        Date date = new Date();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS");
        String dbDate = sdf.format(date);


        String passwordEncrypt = "";
        BCryptPasswordEncoder bCryptPasswordEncoder = new BCryptPasswordEncoder();
        if (!member.getNvPass().isEmpty()) {
            passwordEncrypt = bCryptPasswordEncoder.encode(member.getNvPass());
        }

        String nvId = member.getNvId();
        nvId = nvId.replaceAll(" ", "");
        nvId = nvId.replaceAll("\\p{Z}", "");

        if (nvId.equals("")) {
            isResult=false;
        }

        member.setNvId(nvId);
        member.setNvPass(passwordEncrypt);
        member.setNvRegdate(date);

        Member memberOri = memberRepositories.findMemberByNvId(member.getNvId());
//        if (sessionInfo.getMemberVO().getNv_level() <= 3 || sessionInfo.getNvId().equals(memberVO.getNv_id())) {
//            memberVO.setNv_level(memberOri.getNv_level());
//        } else {
//            memberVO.setNv_level(nv_level);
//        }
        if (member.getIdx() == 0) {
            if (isExistId(nvId)) {
                return false;
            }
            if (memberOri != null) {
                return false;
            }
//            if (memberVO.getNv_intercept_date().equals(""))
//                memberVO.setNv_intercept_date(null);
//            if (sessionInfo.getMemberVO().getNv_level() > 3) {
//                if (memberVO.getNv_intercept() == 1 && sessionInfo.getMemberVO().getNv_level() < 10)
//                    memberVO.setNv_intercept_date(dbDate);
//            } else {
//                memberVO.setNv_level(1);
//            }
            member=memberRepositories.saveAndFlush(member);
            if (member.getIdx()==0) {
                return false;
            }
            isResult=true;
        } else {
            if (passwordEncrypt.isEmpty())
                member.setNvPass(memberOri.getNvPass());

//            member.setNv_intercept_date(null);
//            if (sessionInfo.getMemberVO().getNv_level() > 3 && sessionInfo.getMemberVO().getNv_level() <= 10) {
//                if (memberVO.getNv_intercept() == 1)
//                    memberVO.setNv_intercept_date(dbDate);
//            }
//            if (sessionInfo.getMemberVO().getNv_level() <= 3 && sessionInfo.getMemberVO().getNv_level() == 10) {
//                memberVO.setNv_level(memberOri.getNv_level());
//            }
            try {
                memberRepositories.save(member);
                // 저장이 성공적으로 이루어짐
                isResult=true;
            } catch (Exception ex) {
                // 저장 실패
                isResult=false;
            }
        }
        return isResult;
    }

    public Member getAuth(String auth)
    {
        return memberRepositories.findFirstByAuthContains(auth);
    }



}
