package com.study.board.post;

import com.study.board.post.dto.PostResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
public class PostPermissionTest {

    @Autowired
    PostService postService;

    @Test
    void 남의_글은_수정할_수_없다(){
        // db의 첫번째 글 호출하려고 get(0)
        PostResponse post = postService.findAllWithAuthor().get(0);

        // 실행 + 확인(에러를 기대하고 테스트)
        // update는 update(id, memberId, title, content, imageName)
        // 이때 -1L을 쓰는 이유는 누구의 memberId와 겹치치 않게 Long 타입을 넣을라고 한것
        assertThrows(PostForbiddenException.class,
                () -> postService.update(
                        post.id(),
                        -1L,
                        "바꿀제목",
                        "바꿀내용",
                        null));
    }

    @Test
    void 본인_글은_수정된다(){
        // 준비
        PostResponse post = postService.findAllWithAuthor().get(0);

        // 실행 : 돌려받는 결과를 벼눗에 담기
        PostResponse result = postService.update(
                post.id(),
                post.memberId(),
                "롤백확인",
                "바꿀내용",
                post.imageName());
        assertEquals("롤백확인", result.title());
    }


}
