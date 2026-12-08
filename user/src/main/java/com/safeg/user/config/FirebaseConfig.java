package com.safeg.user.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import java.io.InputStream;

@Configuration
public class FirebaseConfig {

    @PostConstruct
    public void initialize() {
            System.out.println("FirebaseConfig initialize().");
        try {
            // resources 폴더에 넣어둔 JSON 파일 이름으로 스트림을 엽니다.
            InputStream serviceAccount = getClass()
                    .getClassLoader()
                    .getResourceAsStream("firebase-service-account.json");

            if (serviceAccount == null) {
                System.out.println("Firebase service account file not found in resources.");
                return;
            }

            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                    .build();

            // 이미 초기화되어 있지 않은 경우에만 초기화 진행
            if (FirebaseApp.getApps().isEmpty()) {
                FirebaseApp.initializeApp(options);
                System.out.println("Firebase Admin SDK 초기화 성공!");
            }

        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("Firebase Admin SDK 초기화 실패: " + e.getMessage());
        }
    }
}