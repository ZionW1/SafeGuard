package com.safeg.admin.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class TokenRequestVO {
    private String userId;     // 사용자 ID (user 테이블의 PK)
    private String fcmToken; // FCM 토큰

}
