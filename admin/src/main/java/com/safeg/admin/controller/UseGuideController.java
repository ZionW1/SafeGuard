package com.safeg.admin.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import com.safeg.admin.service.UseGuideService;
import com.safeg.admin.vo.AdminContentVO;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Controller
@RequiredArgsConstructor
@Slf4j
public class UseGuideController {
    final UseGuideService useGuideService;

    @RequestMapping("/useGuide01")
    public String useGuide01(Model model) throws Exception {
        AdminContentVO useGuideSelect = useGuideService.useGuideSelect();

        model.addAttribute("useGuideSelect", useGuideSelect);
        return "useGuide/useGuide01";
    }

    // CKEditor에서 작성된 내용을 POST 요청으로 받아 데이터베이스에 저장
    @PostMapping("/useGuide02")
    public String saveContent(AdminContentVO adminContentVO) throws Exception{
        int result = 0;
        // 'content'는 HTML form의 textarea name="content"에서 넘어온 값
        if(adminContentVO.getAction().equals("I")){
            adminContentVO.setAuthor("Admin");
            result = useGuideService.useGuideInsert(adminContentVO);
        } else {
            adminContentVO.setAuthor("Admin");
            result = useGuideService.useGuideUpdate(adminContentVO);
        }

        System.out.println("DB 저장 결과: " + result);
        // ⭐️ 여기서 DB에 저장하는 로직을 구현해야 해. ⭐️
        // 1. Service 레이어를 호출하여 DB 트랜잭션 시작
        // 2. DAO/Repository를 통해 DB의 특정 테이블 컬럼에 `content` 문자열을 저장
        //    (예: 게시글 테이블의 'content' 컬럼, VARCHAR 또는 TEXT 타입)
        // 3. 성공 시 메시지 출력 또는 다른 페이지로 리다이렉트

        // 예시: 간단한 콘솔 출력 후 성공 페이지로 리다이렉트
        return "redirect:/useGuide01"; // 저장 성공 후 리다이렉트될 페이지 (예: 목록 페이지)
    }

}
