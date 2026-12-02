package com.fnthero.manhwa;

import com.fnthero.manhwa.jwt.JwtTokenUtil;
import com.fnthero.manhwa.models.Member;
import com.fnthero.manhwa.repositories.MemberRepositories;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Manhwa2ApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenUtil jwtTokenUtil;

    @Autowired
    private MemberRepositories memberRepositories;

    @Test
    void contextLoads() {
    }

    @Test
    void bookManagementRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/book/reload"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void groupManagementRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/group/create")
                        .contentType("application/json")
                        .content("{\"name\":\"blocked\",\"description\":\"blocked\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void firstRunCheckRemainsPublic() throws Exception {
        mockMvc.perform(get("/api/isFirst"))
                .andExpect(status().isOk());
    }

    @Test
    void publicRegistrationClosesAfterFirstAdministrator() throws Exception {
        String firstAdmin = "{\"idx\":99,\"nvId\":\"first-admin\",\"nvPass\":\"safe-password\","
                + "\"nvName\":\"First Admin\",\"auth\":\"USER\"}";
        mockMvc.perform(post("/api/member/join")
                        .contentType("application/json")
                        .content(firstAdmin))
                .andExpect(status().isCreated());

        String unauthorizedAdmin = "{\"nvId\":\"second-admin\",\"nvPass\":\"safe-password\","
                + "\"nvName\":\"Second Admin\",\"auth\":\"USER,ADMIN\"}";
        mockMvc.perform(post("/api/member/join")
                        .contentType("application/json")
                        .content(unauthorizedAdmin))
                .andExpect(status().isForbidden());
    }

    @Test
    void websocketRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/ws"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidLoginReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/member/login")
                        .contentType("application/json")
                        .content("{\"nvId\":\"nobody\",\"nvPass\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deletedUserJwtReturnsUnauthorizedInsteadOfNpe() throws Exception {
        Member ghost = new Member();
        ghost.setNvId("ghost-user");
        String token = jwtTokenUtil.generateToken(ghost);

        mockMvc.perform(get("/api/member/check")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void memberCheckDoesNotExposePasswordHash() throws Exception {
        Member saved = new Member();
        saved.setNvId("check-user");
        saved.setNvPass("$2a$10$dummyencodedhashvalueforchecking");
        saved.setNvName("Check User");
        saved.setAuth("USER");
        saved = memberRepositories.save(saved);

        try {
            String token = jwtTokenUtil.generateToken(saved);

            mockMvc.perform(get("/api/member/check")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.nvPass").doesNotExist())
                    .andExpect(jsonPath("$.data.password").doesNotExist());
        } finally {
            memberRepositories.delete(saved);
        }
    }
}
