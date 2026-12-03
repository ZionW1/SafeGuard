package com.safeg.user.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.safeg.user.vo.FilesVO;
import com.safeg.user.vo.PointHistoryVO;
import com.safeg.user.vo.UserAuth;
import com.safeg.user.vo.UserVO;
import com.safeg.user.vo.Users;
import com.safeg.user.mapper.UserMapper;
import com.safeg.user.util.EncryptionUtil;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private FileService fileService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Override
    public boolean login(UserVO userVo, HttpServletRequest request) throws Exception {
        // TODO Auto-generated method stub
        // 💍 토큰 생성
        String username = userVo.getUserId();    // 아이디
        String password = userVo.getPassword();    // 암호화되지 않은 비밀번호
        UsernamePasswordAuthenticationToken token = new UsernamePasswordAuthenticationToken(username, password);
        Authentication authentication = null;

        try {
            authentication = authenticationManager.authenticate(token);
            boolean result = authentication.isAuthenticated();

            if (result) {
                SecurityContextHolder.getContext().setAuthentication(authentication);
                HttpSession session = request.getSession(true);
                session.setAttribute("SPRING_SECURITY_CONTEXT", SecurityContextHolder.getContext());
                log.info("세션에 SPRING_SECURITY_CONTEXT 설정 완료");
            }

            return result;
        } catch (Exception ex) {
            log.error("로그인 실패: " + ex.getMessage(), ex);
            return false;
        }
    }

    @Override
    public UserVO select(String username) throws Exception {
        // TODO Auto-generated method stub
        UserVO user = userMapper.select(username);
        return user;
    }

    @Override
    @Transactional
    public int join(UserVO userVo) throws Exception {
        // TODO Auto-generated method stub
        String id = userVo.getUserId();
        String name = userVo.getName();
        Long referrerNo = userMapper.getReferrerNo(userVo);
        if (referrerNo == null || referrerNo == 0) {
            userVo.setReferrerNo(null); // DB에 NULL 저장
        } else {
            userVo.setReferrerNo(referrerNo); // 유효한 추천인의 id(BIGINT) 저장
        }

        // 회원 등록
        int result = userMapper.join(userVo);

        if( result > 0 ) {
            // 회원 기본 권한 등록
            UserAuth userAuth = new UserAuth();
            userAuth.setId(userVo.getId());
            userAuth.setName(id);
            userAuth.setAuthCd("02");
            userAuth.setAuth("ROLE_USER");

            result = userMapper.insertAuth(userAuth);
        }
        return result;
    }

    @Override
    @Transactional // 트랜잭션 처리를 설정 (회원정보, 회원권한)
    public int employeeJoin(UserVO userVo) throws Exception {
        // TODO Auto-generated method stub
        String id = userVo.getUserId();
        String name = userVo.getName();
        Long referrerNo = userMapper.getReferrerNo(userVo);

        if (referrerNo == null || referrerNo == 0) {
            userVo.setReferrerNo(null); // DB에 NULL 저장
        } else {
            userVo.setReferrerNo(referrerNo); // 유효한 추천인의 id(BIGINT) 저장
        }

        // 회원 등록
        int result = userMapper.join(userVo);

        if( result > 0 ) {
            // 회원 기본 권한 등록
            UserAuth userAuth = new UserAuth();
            userAuth.setId(userVo.getId());
            userAuth.setName(id);
            userAuth.setAuthCd("02");
            userAuth.setAuth("ROLE_USER");

            result = userMapper.insertAuth(userAuth);
        }
        return result;
    }

    @Override
    public int update(Users user) throws Exception {
        // TODO Auto-generated method stub
        int result = userMapper.update(user);
        return result;
    }

    @Override
    public int insertAuth(UserAuth userAuth) throws Exception {
        // TODO Auto-generated method stub
        int result = userMapper.insertAuth(userAuth);
        return result;
    }

    @Override
    public boolean updateProfile(UserVO userVo) throws Exception {
        // TODO Auto-generated method stub
        MultipartFile file = userVo.getImage();
        if (userVo.getId() == null) {
            // 캠페인 ID를 가져오지 못했다면 예외 처리
            throw new RuntimeException("프로필 사진 등록 실패: 유저의 ID를 가져올 수 없습니다.");
        }
        boolean result = false;
        if(file != null){
            FilesVO uploadFile = new FilesVO();
            uploadFile.setFile(file);
            uploadFile.setFileSize(file.getSize());
            uploadFile.setFileType("user_File");
            uploadFile.setTargetType("profile");
            uploadFile.setTargetId(userVo.getId());
            uploadFile.setUserId(userVo.getUserId());
            uploadFile.setMimeType("");

            result = fileService.upload(uploadFile);
        }

        return result;
    }

    @Override
    public int totalUser() throws Exception {
        // TODO Auto-generated method stub
        int result = userMapper.totalUser();

        return result;
    }

    @Override
    public int totalGuard() throws Exception {
        // TODO Auto-generated method stub
        int result = userMapper.totalGuard();

        return result;
    }

    @Override
    public List<UserVO> bestAgentList() throws Exception {
        // TODO Auto-generated method stub
        List<UserVO> bestAgentList = userMapper.bestAgentList();

        return bestAgentList;
    }

    @Override
    public List<PointHistoryVO> bestPayList() throws Exception {
        // TODO Auto-generated method stub
        List<PointHistoryVO> bestPayList = userMapper.bestPayList();

        return bestPayList;
    }

    @Override
    public boolean phoneDuplicate(String phoneNumber) throws Exception{
        // TODO Auto-generated method stub
        // DB에서 해당 번호로 가입된 유저가 있는지 확인
        boolean isDuplicate = userMapper.phoneDuplicate(phoneNumber);

        return isDuplicate;
    }

    public String findUserId(String userNm, String phoneNum) throws Exception{
        // TODO Auto-generated method stub
        // DB에서 해당 번호로 가입된 유저가 있는지 확인 (count나 select)
        String hashedPhone = EncryptionUtil.hash(phoneNum);
        String findUserId = userMapper.findUserId(userNm, hashedPhone);

        return findUserId;
    }

    @Override
    @Transactional // 트랜잭션 처리를 설정 (회원정보, 회원권한)
    public int reRegPw(UserVO userVo) throws Exception {
        // TODO Auto-generated method stub
        String phoneNum = userVo.getPhoneNum();
        String hashedPhone = EncryptionUtil.hash(phoneNum);

        userVo.setPhoneHash(hashedPhone);
        // 회원 패스워드 재 등록
        int result = 0;
        try {
            result= userMapper.reRegPw(userVo);
        } catch (Exception e) {
            // TODO: handle exception
            log.error("비밀번호 재설정 중 에러 발생: ", e);
        }
        return result;
    }

    public String inquiryPhoneNum(String inquiryPhoneNum) throws Exception {
        // TODO Auto-generated method stub
        String result = userMapper.inquiryPhoneNum(inquiryPhoneNum);

        return result;
    }

    public boolean checkId(String userId) throws Exception {
        // TODO Auto-generated method stub
        boolean checkId = userMapper.checkId(userId);

        return checkId;
    }

    @Override
    public void updateFcmToken(String userId, String fcmToken) throws Exception {
        // userId를 기반으로 해당 사용자의 FCM 토큰을 업데이트
        log.info("userId + " + userId);
        log.info("fcmToken + " + fcmToken);

        int result = userMapper.updateFcmToken(userId, fcmToken);
        if (result == 0) {
            throw new Exception("FCM 토큰 업데이트 실패: 사용자 ID가 존재하지 않음");
        }
    }
}
