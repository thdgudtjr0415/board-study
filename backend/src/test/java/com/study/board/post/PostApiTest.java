package com.study.board.post;

import com.study.board.auth.JwtTokenProvider;
import com.study.board.post.dto.PostResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// MockMvc : 가짜 HTTP 요청을 보내서 응답을 확인한다 (Security -> Controller -> Service -> DB 는 진짜)
// andExpect 로 확인할 수 있는 것
//   status()                : 상태 코드          예) status().isUnauthorized()  -> 401
//   jsonPath("$.필드이름")    : JSON 본문의 값      예) jsonPath("$.posts").isArray()
//   content().string("글자") : 글자 본문
//   header()                : 응답 헤더
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
public class PostApiTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    PostService postService;
    @Autowired
    JwtTokenProvider jwtTokenProvider;

//    @Test
//    void 토큰_없이_삭제하면_401() throws Exception{
//        mockMvc.perform(get("/posts"))       ① 가짜로 GET /posts 요청을 보냄
//                .andExpect(status().isOk()); ② 돌아온 상태 코드가 200인지 확인
//    }
    @Test
    void 토큰_없이_삭제하면_401() throws Exception{
        mockMvc.perform(delete("/posts/999999")) // 가짜로 DELETE /posts/999999 는 없는 번호를 일부로 둠
                .andExpect(status().isUnauthorized());     // 돌아온 상태 코드 401, 인증 안됨을 봄
    }

    @Test
    void 남의_글을_삭제하면_403() throws Exception{
        PostResponse post = postService.findAllWithAuthor().get(0); // 첫번째 글
        String token = jwtTokenProvider.createToken(-1L); // -1에 해당하는 token 만들기
        mockMvc.perform(delete("/posts/{id}",post.id()) // perform 쓸때 안에 인자 쓰는건 , 쉼표로 쓰기
                .header("Authorization", "Bearer " + token)) // Bearer는 공백 뛰고 token 합치기
                .andExpect(status().isForbidden()); // forbidden 남의글 쓸때 뜨는 오류
    }

}
