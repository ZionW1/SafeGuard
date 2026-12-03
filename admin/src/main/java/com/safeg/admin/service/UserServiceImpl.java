package com.safeg.admin.service;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.safeg.admin.mapper.UserMapper;
import com.safeg.admin.vo.Option;
import com.safeg.admin.vo.Page;
import com.safeg.admin.vo.UserAuth;
import com.safeg.admin.vo.UserVO;

import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class UserServiceImpl implements UserService{

    private final UserMapper userMapper; // User 저장 로직 (DB 접근)
    private final PasswordEncoder passwordEncoder; // BCryptPasswordEncoder가 주입될 거야

    // 생성자 주입
    public UserServiceImpl(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    // 유저 추가
    @Override
    @Transactional
    public int userJoin(UserVO userVO) throws Exception {
        // TODO Auto-generated method stub
        String id = userVO.getUserId();

        int result = userMapper.userJoin(userVO);

        if( result > 0 ) {
            // 회원 기본 권한 등록
            UserAuth userAuth = new UserAuth();
            userAuth.setId(userVO.getId());
            userAuth.setName(id);
            userAuth.setAuthCd("01");
            userAuth.setAuth("ROLE_ADMIN");

            result = userMapper.insertAuth(userAuth);
        }

        return result;
    }

    // userList 유저 리스트
    @Override
    public List<UserVO> userList(Option option, Page page) throws Exception {
        // TODO Auto-generated method stub
        int total = userCount(option);
        page.setTotal(total);
        List<UserVO> userList = userMapper.userList(option, page);

        for(int i = 0; i < userList.size(); i++) {
            String rawPhone = userList.get(i).getPhoneNum(); // ex: "01012345678"
            if (rawPhone != null) {
                // 10자리, 11자리 모두 자동으로 하이픈을 찌르는 정규식 적용
                String formattedPhone = rawPhone.replaceAll("[^0-9]", "").replaceFirst("(^02|[0-9]{3})([0-9]{3,4})([0-9]{4})$", "$1-$2-$3");
                userList.get(i).setPhoneNum(formattedPhone); // 하이픈이 포함된 값으로 세팅
            }
        }

        return userList;
    }

    // 유저 카운트
    public int userCount(Option option) throws Exception {
        // TODO Auto-generated method stub
        return userMapper.userCount(option);
    }

    // 유저 상세 페이지
    @Override
    public UserVO userSelect(String id) throws Exception {
        // TODO Auto-generated method stub
        UserVO userSelect = userMapper.userSelect(id);
        return userSelect;
    }

    // 유저 업데이트
    @Override
    public int userInfoUpdate(UserVO userVO) throws Exception {
        // TODO Auto-generated method stub
        int result = userMapper.userInfoUpdate(userVO);
        return result;
    }

    @Override
    public int userRemove(String id) throws Exception {
        // TODO Auto-generated method stub
        int result = userMapper.userRemove(id);
        return result;
    }

    @Override
    @Transactional
    // 01 = admin, 02 = user, 03 = leader
    // 02로 변경
    public int userUpdate(UserVO userVO) throws Exception{
        // TODO Auto-generated method stub
        String idStr = String.valueOf(userVO.getId());
        int result = userMapper.userUpdate(idStr, "ROLE_USER", "02");
        if( result > 0 ){
            int result1 = userMapper.userAuthUpdate(idStr, "ROLE_USER", "02");
        }
        return result;
    }

    @Override
    @Transactional
    // 01 = admin, 02 = user, 03 = leader
    // 03로 변경
    public int userLeaderUpdate(UserVO userVO) throws Exception{
        // TODO Auto-generated method stub
        String idStr = String.valueOf(userVO.getId());
        int result = userMapper.userUpdate(idStr, "ROLE_LEADER", "04");
        int result1 = 0;
        if( result > 0 ){
            result1 = userMapper.userAuthUpdate(idStr, "ROLE_LEADER", "04");
        }
        return result1;
    }

    @Override
    public int userStop(Long id) throws Exception{
        // TODO Auto-generated method stub
        String idStr = String.valueOf(id);

        int result = userMapper.userStop(idStr);
        return result;
    }

    @Override
    public int userUnstop(Long id) throws Exception{
        // TODO Auto-generated method stub
        String idStr = String.valueOf(id);

        int result = userMapper.userUnstop(idStr);
        return result;
    }

    @Override
    @Transactional
    public int resetAllUserPay() throws Exception {
        // TODO Auto-generated method stub
        int result = userMapper.resetAllUserPay();
        userMapper.resetPointHistory();

        return result;
    }

    @Override
    @Transactional
    public int resetAllUserApply() throws Exception {
        // TODO Auto-generated method stub
        int result = userMapper.resetPointHistory();
        userMapper.resetPointHistory();

        return result;
    }

    @Override
    public List<UserVO> userAddressList() throws Exception {
        // TODO Auto-generated method stub
        List<UserVO> userAddressList = userMapper.userAddressList();

        return userAddressList;
    }

    @Override
    public void guardTypeChange(UserVO userVO) throws Exception {
        // TODO Auto-generated method stub
        userMapper.guardTypeChange(userVO);
        userMapper.authChange(userVO);
    }

    @Override
    public Long referrerId(String referrerId) throws Exception {
        // TODO Auto-generated method stub
        Long referrerNo = userMapper.referrerId(referrerId);
        return referrerNo;
    }

    @Override
    @Transactional
    public int settlementAll() throws Exception{
        int insertedCount = userMapper.settlementAll();
        userMapper.resetAllUserApply();

        if (insertedCount > 0) {
            userMapper.resetAllUserPay();
        }

        return insertedCount;
    }

    public int updateUserInfo(UserVO userVO) throws Exception {
        int result = userMapper.updateUserInfo(userVO);

        return result;
    }

    @Override
    public List<UserVO> userInfoList(Long campaignId, Option option) throws Exception {
        List<UserVO> userInfoList = userMapper.userInfoList(campaignId, option);

        return userInfoList;
    }

    @Override
    public List<UserVO> userInfoDate(Long campaignId, String applyDate) throws Exception {
        List<UserVO> userInfoDate = userMapper.userInfoDate(campaignId, applyDate);

        return userInfoDate;
    }

    public void updateFcmToken(Long userId, String fcmToken) throws Exception {
        // userId를 기반으로 해당 사용자의 FCM 토큰을 업데이트
        int result = userMapper.updateFcmToken(userId, fcmToken);
        if (result == 0) {
            throw new Exception("FCM 토큰 업데이트 실패: 사용자 ID가 존재하지 않음");
        }
    }
}
