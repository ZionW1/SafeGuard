package com.safeg.user.controller;

import com.safeg.user.vo.TokenRequestVO;
import com.safeg.user.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@Controller
public class FcmController {

    @Autowired
    private UserService userService;

    // 안드로이드 앱에서 토큰을 전송받아 user 테이블에 업데이트하는 API
    @PostMapping("/fcm/token")
    @ResponseBody
    public ResponseEntity<String> saveToken(@RequestBody TokenRequestVO requestDto) {
        try {
            userService.updateFcmToken(requestDto.getUserId(), requestDto.getFcmToken());
            return ResponseEntity.ok("FCM 토큰 저장 성공");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("FCM 토큰 저장 실패: " + e.getMessage());
        }
    }
}