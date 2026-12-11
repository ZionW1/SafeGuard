package com.safeg.admin.mapper;

import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface FcmMapper {
    /**
     * 특정 사용자의 FCM 토큰을 업데이트합니다.
     * @param userId 유저 아이디
     * @param fcmToken 유저의 FCM 디바이스 토큰 (DB에 추가할 값)
     * @return 업데이트된 행 수 (0이면 해당 userId가 존재하지 않음)
     */
    public int updateFcmToken(@Param("userId") String userId, @Param("fcmToken") String fcmToken) throws Exception;

    public List<String> bringFcmToken() throws Exception;

    public List<String> specificFcmToken() throws Exception;
}
