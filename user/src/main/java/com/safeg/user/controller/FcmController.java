package com.safeg.user.controller;

import com.safeg.user.vo.TokenRequestVO;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.safeg.user.service.FcmService;
import com.safeg.user.service.UserService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

@Controller
@Slf4j
@RequiredArgsConstructor
public class FcmController {

    @Autowired
    private UserService userService;

    @Autowired
    private FcmService fcmService;

    // 테스트용 엔드포인트: /fcm/test?token=유저의토큰값
    @GetMapping("/fcm/test")
    @ResponseBody
    public String sendTestPush(@RequestParam("token") String token) {
        fcmService.sendMessage(token, "SafeGuard 알림 테스트", "푸시 알림이 정상적으로 도착했습니다!");
        return "푸시 발송 요청 완료!";
    }

    // 안드로이드 앱에서 토큰을 전송받아 user 테이블에 업데이트하는 API
    @PostMapping("/fcm/token")
    @ResponseBody
    public ResponseEntity<String> updateFcmToken(@RequestBody TokenRequestVO requestDto) {
        log.info("Received FCM token for userId: {}, token: {}", requestDto.getUserId(), requestDto.getFcmToken());
        try {
            fcmService.updateFcmToken(requestDto.getUserId(), requestDto.getFcmToken());
            return ResponseEntity.ok("FCM 토큰 저장 성공");
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("FCM 토큰 저장 실패: " + e.getMessage());
        }
    }

}