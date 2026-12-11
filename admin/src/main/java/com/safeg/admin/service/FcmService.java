package com.safeg.admin.service;

import java.util.List;

import org.springframework.stereotype.Service;

public interface FcmService {
    /**
     * 특정 기기 토큰정보를 DB에 업데이트합니다.
     * @param userId 유저 아이디
     * @param fcmToken 유저의 FCM 디바이스 토큰 (DB에 추가할 값)
     */
    public void updateFcmToken(String userId, String fcmToken) throws Exception;

    /**
     * 특정 기기 토큰으로 단건 푸시 알림을 전송합니다.
     * @param targetToken 유저의 FCM 디바이스 토큰 (DB에서 조회한 값)
     * @param title 알림 제목
     * @param body 알림 내용
     */
    public void sendMessage(String targetToken, String title, String body) throws Exception;

    /**
     * 모든 사용자들의 FCM 토큰을 가져옵니다.
     * @return FCM 토큰 리스트
     */
    public List<String> bringFcmToken() throws Exception;

    public List<String> specificFcmToken() throws Exception;

}
