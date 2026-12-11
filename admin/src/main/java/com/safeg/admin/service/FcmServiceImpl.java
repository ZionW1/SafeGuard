package com.safeg.admin.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import com.safeg.admin.mapper.FcmMapper;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class FcmServiceImpl implements FcmService {

    @Autowired
    private FcmMapper fcmMapper;

    @Override
    public void updateFcmToken(String userId, String fcmToken) throws Exception {
        // userId를 기반으로 해당 사용자의 FCM 토큰을 업데이트
        int result = fcmMapper.updateFcmToken(userId, fcmToken);
        if (result == 0) {
            throw new Exception("FCM 토큰 업데이트 실패: 사용자 ID가 존재하지 않음");
        }
    }

    @Override
    public void sendMessage(String targetToken, String title, String body) {
        // 실제 FCM 메시지 전송 로직을 구현해야 합니다.
        // 예를 들어, Firebase Admin SDK를 사용하여 메시지를 전송할 수 있습니다.
        try {
            if (targetToken == null || targetToken.isEmpty()) {
                log.info("FCM 토큰이 유효하지 않습니다.");
                return;
            }

            // 푸시 메시지 구성
            Message message = Message.builder()
                    .setToken(targetToken)
                    .setNotification(Notification.builder()
                            .setTitle(title)
                            .setBody(body)
                            .build())
                    // 필요에 따라 data 페이로드를 추가하여 앱에서 커스텀 데이터를 받을 수 있습니다.
                    .putData("click_action", "FLUTTER_NOTIFICATION_CLICK")
                    .build();

            // FirebaseMessaging을 통해 전송
            String response = FirebaseMessaging.getInstance().send(message);
            log.info("Successfully sent message: " + response);

        } catch (Exception e) {
            e.printStackTrace();
            log.error("FCM 메시지 전송 실패: " + e.getMessage());
        }
    }

    public List<String> bringFcmToken() throws Exception {
        // 모든 사용자들의 FCM 토큰을 가져오는 로직을 구현해야 합니다.
        // 예를 들어, 데이터베이스에서 모든 FCM 토큰을 조회할 수 있습니다.
        List<String> updateFcmUser = fcmMapper.bringFcmToken();
        if (updateFcmUser == null || updateFcmUser.isEmpty()) {
            throw new Exception("FCM 토큰 조회 실패: FCM 토큰이 존재하지 않음");
        }
        return updateFcmUser;
    }

    public List<String> specificFcmToken() throws Exception {
        // 특정 조건에 맞는 사용자들의 FCM 토큰을 가져오는 로직을 구현해야 합니다.
        // 예를 들어, 데이터베이스에서 특정 조건(예: 역할, 상태 등)에 맞는 FCM 토큰을 조회할 수 있습니다.
        List<String> specificFcmUser = fcmMapper.specificFcmToken();
        if (specificFcmUser == null || specificFcmUser.isEmpty()) {
            throw new Exception("특정 FCM 토큰 조회 실패: 조건에 맞는 FCM 토큰이 존재하지 않음");
        }
        return specificFcmUser;
    }

}
