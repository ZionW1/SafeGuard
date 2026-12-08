package com.safeg.admin.controller;

import com.safeg.admin.vo.TokenRequestVO;
import com.safeg.admin.service.FcmService;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class FcmController {

    // @Autowired
    // private FcmService fcmService;

    @Autowired
    private FcmService fcmService;

    // 안드로이드 앱에서 토큰을 전송받아 user 테이블에 업데이트하는 API
    @PostMapping("/fcm/token")
    public ResponseEntity<String> saveToken(@RequestBody TokenRequestVO requestDto) {
        try {
            fcmService.updateFcmToken(requestDto.getUserId(), requestDto.getFcmToken());
            return ResponseEntity.ok("FCM 토큰 저장 성공");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("FCM 토큰 저장 실패: " + e.getMessage());
        }
    }
}