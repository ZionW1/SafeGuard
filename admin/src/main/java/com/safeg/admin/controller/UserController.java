package com.safeg.admin.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;

import com.safeg.admin.service.FcmService;
import com.safeg.admin.service.FileService;
import com.safeg.admin.service.UserService;
import com.safeg.admin.util.EncryptionUtil;
import com.safeg.admin.vo.CustomUser;
import com.safeg.admin.vo.FilesVO;
import com.safeg.admin.vo.Option;
import com.safeg.admin.vo.Page;
import com.safeg.admin.vo.UserVO;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
@Slf4j
public class UserController {

    private final UserService userService;

    private final FileService fileService;

    private final FcmService fcmService;

    @GetMapping("/user01")
    public String user01(@AuthenticationPrincipal CustomUser authUser, Model model, Option option, Page page) throws Exception {
        if(authUser != null){
            UserVO user = authUser.getUserVo();
            // 1. URL은 원본 키워드를 유지 (사용자에게 보여지는 용도)
            String pageUrl = UriComponentsBuilder.fromPath("/user01")
                        //.queryParam("page", page.getPage())
                        .queryParam("keyword", option.getKeyword())
                        .queryParam("code", option.getCode())
                        // .queryParam("rows", page.getRows())
                        .queryParam("orderCode", option.getOrderCode())
                        .build()
                        .toUriString();
            // 2. DB 검색을 위한 파라미터 가공 (내부 로직)
            if(option.getCode() == "5" && option.getKeyword() != null) {
                // DB 조회용 객체에만 해시값을 담아서 서비스로 넘김
                option.setKeyword(EncryptionUtil.hash(option.getKeyword()));
            }

            if (option.getCode() == "6" && option.getKeyword() != null) {
                Map<String, String> typeMap = Map.of(
                    "스텝", "00",
                    "경호원 신청 중", "01",
                    "경호원", "02",
                    "수행", "03",
                    "인솔자", "04"
                );

                // 일치하는 한글 키워드가 있으면 코드값으로 변경, 없으면 원본 유지
                String codeValue = typeMap.get(option.getKeyword());
                if (codeValue != null) {
                    option.setKeyword(codeValue);
                }
            }

            List<UserVO> userList = userService.userList(option, page); // 해시된 키워드로 DB 조회
            if(userList != null){
                List<UserVO> userAddressList = userService.userAddressList();
                model.addAttribute("userAddressList", userAddressList);
            }

            // 3. 뷰로 보낼 때는 다시 원본 키워드로 복구 (검색창에 입력한 번호가 남도록)
            // 만약 위에서 option 객체를 직접 수정했다면, 다시 원본으로 바꿔주거나
            // 모델에 원본 키워드를 따로 담아서 보냅니다.
            model.addAttribute("user", user);
            model.addAttribute("pageUrl", pageUrl);
            model.addAttribute("userList", userList);
            model.addAttribute("option", option);
            model.addAttribute("rows", page.getRows());
            model.addAttribute("page", page);
            model.addAttribute("pageUrl", pageUrl);

        }
        return "user/user01";
    }

    @GetMapping("/user02")
    public String user02(@AuthenticationPrincipal CustomUser authUser, Model model, @RequestParam("id") String id) throws Exception {
        UserVO userSelect = userService.userSelect(id);
        FilesVO file = fileService.select(id);
        List<FilesVO> profileImage = fileService.userImageFile(id);

        String rawPhone = userSelect.getPhoneNum(); // ex: "01012345678"
        if (rawPhone != null) {
            // 10자리, 11자리 모두 자동으로 하이픈을 찌르는 정규식 적용
            String formattedPhone = rawPhone.replaceAll("[^0-9]", "")
                                            .replaceFirst("(^02|[0-9]{3})([0-9]{3,4})([0-9]{4})$", "$1-$2-$3");
            userSelect.setPhoneNum(formattedPhone); // 하이픈이 포함된 값으로 세팅
        }

        String residentNum = userSelect.getResidentNum();
        String rrn = "";
        // 1. 먼저 null 및 빈값 체크를 수행하여 안전성 확보
        if (residentNum != null && !residentNum.trim().isEmpty()) {
            try {
                // 2. 먼저 암호화된 주민번호를 평문(순수 숫자)으로 복호화
                String decryptRrn = EncryptionUtil.decrypt(residentNum);
                // 3. 복호화된 결과물에서 숫자만 추출
                rrn = decryptRrn.replaceAll("[^0-9]", "");

                // 4. 정상적으로 13자리라면 6글자 뒤에 "-" 삽입
                rrn = rrn.substring(0, 6) + "-" + rrn.substring(6);
                String rrnSubstring = rrn.substring(8); // ""
                userSelect.setResidentNum(rrn.substring(0, 8) + rrnSubstring.replaceAll(".", "*"));
                // userSelect.setResidentNum(rrn);
            }
            catch (Exception e) {
                log.error("주민등록번호 복호화 실패: {}", residentNum, e);
                rrn = "복호화 실패";
            }
        } else {
            // 5. 원래 값이 null이거나 비어있었다면 공백 처리
            rrn = "";
        }

        if(profileImage.size() == 0){
            model.addAttribute("profile", "N");
            model.addAttribute("identification", "N");
            model.addAttribute("certificate", "N");
        } else if(profileImage.size() == 1) {
            if("profile".equals(profileImage.get(0).getTargetType())) {
                model.addAttribute("profile", "Y");
                model.addAttribute("identification", "N");
                model.addAttribute("certificate", "N");
            } else if("identification".equals(profileImage.get(0).getTargetType())) {
                model.addAttribute("profile", "N");
                model.addAttribute("identification", "Y");
                model.addAttribute("certificate", "N");
            } else if("certificate".equals(profileImage.get(0).getTargetType())) {
                model.addAttribute("profile", "N");
                model.addAttribute("identification", "N");
                model.addAttribute("certificate", "Y");
            }
        } else if(profileImage.size() == 2) {
            if ("profile".equals(profileImage.get(0).getTargetType()) && "identification".equals(profileImage.get(1).getTargetType())) {
                model.addAttribute("profile", "Y");
                model.addAttribute("identification", "Y");
                model.addAttribute("certificate", "N");
            } else if ("profile".equals(profileImage.get(0).getTargetType()) && "certificate".equals(profileImage.get(1).getTargetType())){
                model.addAttribute("profile", "Y");
                model.addAttribute("identification", "N");
                model.addAttribute("certificate", "Y");
            } else if ("identification".equals(profileImage.get(0).getTargetType()) && "certificate".equals(profileImage.get(1).getTargetType())){
                model.addAttribute("profile", "N");
                model.addAttribute("identification", "Y");
                model.addAttribute("certificate", "Y");
            }

        } else if(profileImage.size() == 3) {
            model.addAttribute("profile", "Y");
            model.addAttribute("identification", "Y");
            model.addAttribute("certificate", "Y");
        }
            // if(i == 0 || i == 1 || i == 2 && profileImage.get(i).getTargetType() != null){
            //     model.addAttribute("" + profileImage.get(i).getTargetType(), "Y");
            // }
            // if(i == 0 && "profile".equals(profileImage.get(i).getTargetType())) {
            //     if(i == 1 && profileImage.get(i).getTargetType() == null){
            //         model.addAttribute("identification", "N");
            //     } else if (i == 2 && profileImage.get(i).getTargetType() == null) {
            //         model.addAttribute("certificate", "N");
            //     }
            // } else if(i == 0 && "identification".equals(profileImage.get(i).getTargetType())) {
            //     if(i == 1 && profileImage.get(i).getTargetType() == null){
            //         model.addAttribute("profile", "N");
            //         model.addAttribute("certificate", "N");
            //     }
            // } else if(i == 0 && "certificate".equals(profileImage.get(i).getTargetType())) {
            //     if(i == 1 && profileImage.get(i).getTargetType() == null){
            //         model.addAttribute("profile", "N");
            //         model.addAttribute("identification", "N");
            //     }
            // }
            for(int i = 0; i < profileImage.size(); i++) {

            }

        model.addAttribute("userSelect", userSelect);
        if(file != null){
            model.addAttribute("file", file);
        }
        return "user/user02";
    }
    @PostMapping("/user03")
    public String user03(@AuthenticationPrincipal CustomUser authUser, Model model, UserVO userVO,
        @RequestParam(value="keyword", required=false) String keyword,
        @RequestParam(value="code", required=false, defaultValue="0") int code,
        @RequestParam(value="orderCode", required=false, defaultValue="0") int orderCode,
        @RequestParam(value="page", defaultValue="1") int page
    ) throws Exception {
        Long referrerNo = 0L;
        String userId = String.valueOf(userVO.getId());

        if(userVO.getReferrerId() != null && !userVO.getReferrerId().isEmpty()) {
            referrerNo = userService.referrerId(userVO.getReferrerId());
            userVO.setReferrerNo(referrerNo);
        }

        if ("on".equals(userVO.getPrivAgree())) {
            userVO.setPrivAgree("Y");
        }

        if (userVO.getResidentNum() != null && !userVO.getResidentNum().trim().isEmpty()) {
            try {
                // 보내주신 EncryptionUtil의 encrypt 메서드 호출
                String encryptedData = EncryptionUtil.encrypt(userVO.getResidentNum());

                // 암호화된 텍스트(Base64 형태)를 다시 VO에 저장
                userVO.setResidentNum(encryptedData);
            } catch (Exception e) {
                return "주민등록번호 암호화 중 오류 발생";
            }
        }

        int result = userService.userInfoUpdate(userVO);

        FilesVO file = fileService.select(userId);

        if(file != null){
            model.addAttribute("file", file);
        }
        // if(result > 0){
        //     model.addAttribute("msg", "");
        // } else {
        //     model.addAttribute("msg", "");
        // }
        return "redirect:/user01?page=" + page ;
    }

    @PostMapping("/user04")
    public String user04(@RequestParam("id") String id) throws Exception {
        int result = userService.userRemove(id);

        return "redirect:/user01";
    }

    // 리더자로 변경
    @PostMapping("/user05")
    @ResponseBody
    public Map<String, Object> user05(@ModelAttribute UserVO userVO) throws Exception {
        Map<String, Object> response = new HashMap<>();
        try {
            // 일반 유저로 변경하는 서비스 로직 호출
            int result = userService.userUpdate(userVO); // 또는 userVO를 넘겨서 처리

            if (result <= 0) {
                response.put("success", false);
                response.put("message", "사용자 변경 실패: DB 업데이트 실패");
                return response;
            } else {
                List<String> specificFcmToken = fcmService.specificFcmToken(); // 예: 역할/상태 조건 추가 가능
                if(specificFcmToken != null && !specificFcmToken.isEmpty()) {
                    for (String token : specificFcmToken) {
                        String updateUserNm = String.valueOf(userVO.getUserNm());
                        fcmService.sendMessage(token, "일반 유저 변경", updateUserNm+"님이 일반유저로 변경 되었습니다.");
                    }
                    response.put("success", true);
                    response.put("message", "사용자가 성공적으로 변경되었습니다.");
                } else {
                    log.info("FCM 토큰이 존재하지 않아 알림 전송 실패");

                    response.put("success", true);
                    response.put("message", "사용자가 성공적으로 변경되었습니다.");
                }
            }
            response.put("success", true);
            response.put("message", "사용자가 성공적으로 일반 유저로 변경되었습니다.");
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "사용자 변경 중 오류가 발생했습니다: " + e.getMessage());
            // 필요하다면 에러 코드 등 추가 정보 포함
        }
        return response;
    }

    @PostMapping("/user06")
    @ResponseBody
    public Map<String, Object> user06(@ModelAttribute UserVO userVO) throws Exception {
        log.info("user06 update : " + userVO.toString());
        Map<String, Object> response = new HashMap<>();

        try {
            // 일반 유저로 변경하는 서비스 로직 호출
            int result = userService.userLeaderUpdate(userVO); // 또는 userVO를 넘겨서 처리

            if(result <= 0) {
                response.put("success", false);
                response.put("message", "사용자 리더자 변경 실패: DB 업데이트 실패");
                return response;
            } else {
                List<String> specificFcmToken = fcmService.specificFcmToken(); // 예: 역할/상태 조건 추가 가능
                if(specificFcmToken != null && !specificFcmToken.isEmpty()) {
                    for (String token : specificFcmToken) {
                        String updateUserNm = String.valueOf(userVO.getUserNm());
                        fcmService.sendMessage(token, "인솔자 변경", updateUserNm+"님이 인솔자로 변경 되었습니다.");
                    }
                    response.put("success", true);
                    response.put("message", "사용자가 성공적으로 리더자로 변경되었습니다.");
                } else {
                    log.info("FCM 토큰이 존재하지 않아 알림 전송 실패");

                    response.put("success", true);
                    response.put("message", "사용자가 성공적으로 리더자로 변경되었습니다.");
                }
            }
            // response.put("success", true);
            // response.put("message", "사용자가 성공적으로 일반 유저로 변경되었습니다.");
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "사용자 변경 중 오류가 발생했습니다: " + e.getMessage());
            // 필요하다면 에러 코드 등 추가 정보 포함
        }
        return response;
    }

    @PostMapping("/user07")
    @ResponseBody
    public Map<String, Object> user07(@ModelAttribute UserVO userVO) throws Exception {
        Map<String, Object> response = new HashMap<>();
        try {
            // 일반 유저로 변경하는 서비스 로직 호출
            int result = userService.userStop(userVO.getId()); // 또는 userVO를 넘겨서 처리

            if (result <= 0) {
                response.put("success", false);
                response.put("message", "사용자 변경 실패: DB 업데이트 실패");
                return response;
            } else {
                List<String> specificFcmToken = fcmService.specificFcmToken(); // 예: 역할/상태 조건 추가 가능
                if(specificFcmToken != null && !specificFcmToken.isEmpty()) {
                    for (String token : specificFcmToken) {
                        String updateUserNm = String.valueOf(userVO.getUserNm());
                        fcmService.sendMessage(token, "유저 변경", updateUserNm+"님이 정지 상태로 변경 되었습니다.");
                    }
                    response.put("success", true);
                    response.put("message", "사용자가 성공적으로 변경되었습니다.");
                } else {
                    log.info("FCM 토큰이 존재하지 않아 알림 전송 실패");

                    response.put("success", true);
                    response.put("message", "사용자가 성공적으로 변경되었습니다.");
                }
            }
            response.put("success", true);
            response.put("message", "사용자가 성공적으로 정지 상태로 변경되었습니다.");
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "사용자 변경 중 오류가 발생했습니다: " + e.getMessage());
            // 필요하다면 에러 코드 등 추가 정보 포함
        }
        return response;
    }

    @PostMapping("/user08")
    @ResponseBody
    public Map<String, Object> user08(@ModelAttribute UserVO userVO) throws Exception {
        Map<String, Object> response = new HashMap<>();
        try {
            // 일반 유저로 변경하는 서비스 로직 호출
            int result = userService.userUnstop(userVO.getId()); // 또는 userVO를 넘겨서 처리

            if (result <= 0) {
                response.put("success", false);
                response.put("message", "사용자 변경 실패: DB 업데이트 실패");
                return response;
            } else {
                List<String> specificFcmToken = fcmService.specificFcmToken(); // 예: 역할/상태 조건 추가 가능
                if(specificFcmToken != null && !specificFcmToken.isEmpty()) {
                    for (String token : specificFcmToken) {
                        String updateUserNm = String.valueOf(userVO.getUserNm());
                        fcmService.sendMessage(token, "유저 변경", updateUserNm+"님이 정지 해제 되었습니다.");
                    }
                    response.put("success", true);
                    response.put("message", "사용자가 성공적으로 변경되었습니다.");
                } else {
                    log.info("FCM 토큰이 존재하지 않아 알림 전송 실패");

                    response.put("success", true);
                    response.put("message", "사용자가 성공적으로 변경되었습니다.");
                }
            }
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "사용자 변경 중 오류가 발생했습니다: " + e.getMessage());
            // 필요하다면 에러 코드 등 추가 정보 포함
        }
        return response;
    }

    @PostMapping("/user09")
    @ResponseBody
    public Map<String, Object> user09(@ModelAttribute UserVO userVO) throws Exception {
        log.info("user09 update : " + userVO.toString());
        Map<String, Object> response = new HashMap<>();

        try {
            // 일반 유저로 변경하는 서비스 로직 호출
            int result = userService.guardTypeChange(userVO); // 또는 userVO를 넘겨서 처리

            if (result <= 0) {
                response.put("success", false);
                response.put("message", "사용자 변경 실패: DB 업데이트 실패");
                return response;
            } else {
                List<String> specificFcmToken = fcmService.specificFcmToken(); // 예: 역할/상태 조건 추가 가능
                if(specificFcmToken != null && !specificFcmToken.isEmpty()) {
                    for (String token : specificFcmToken) {
                        String updateUserNm = String.valueOf(userVO.getUserNm());
                        fcmService.sendMessage(token, "인솔자 변경", updateUserNm+"님이 " + userVO.getRoleNm() + "(으)로 변경 되었습니다.");
                    }
                    response.put("success", true);
                    response.put("message", "사용자가 성공적으로 변경되었습니다.");
                } else {
                    log.info("FCM 토큰이 존재하지 않아 알림 전송 실패");

                    response.put("success", true);
                    response.put("message", "사용자가 성공적으로 변경되었습니다.");
                }
            }
            response.put("success", true);
            response.put("message", "사용자가 성공적으로 변경되었습니다.");
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "사용자 변경 중 오류가 발생했습니다: " + e.getMessage());
            // 필요하다면 에러 코드 등 추가 정보 포함
        }

        return response;
    }

    @PostMapping("/user/resetPoint")
    @ResponseBody
    public String resetPoint(@RequestParam("userNo") int userNo) throws Exception{
        try {
            userService.resetAllUserPay();
            userService.resetAllUserApply();
            return "success";
        } catch (Exception e) {
            return "error: " + e.getMessage();
        }
    }

    @PostMapping("/settlementAll")
    @ResponseBody
    public Map<String, Object> settlementAll() throws Exception{
        Map<String, Object> result = new HashMap<>();
        try {
            // Service를 호출해서 실제 DB 작업을 수행합니다.
            int count = userService.settlementAll();
            result.put("success", true);
            result.put("count", count);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result; // 이 데이터가 다시 JS의 'result'로 돌아갑니다.
    }

    @PostMapping("/updateUserInfo")
    @ResponseBody
    public Map<String, Object> updateUserInfo(UserVO userVO) throws Exception{
        Map<String, Object> resultMap = new HashMap<>();

        String encryptedData = EncryptionUtil.encrypt(userVO.getResidentNum());
        // 암호화된 텍스트(Base64 형태)를 다시 VO에 저장
        userVO.setResidentNum(encryptedData);

        if ("on".equals(userVO.getPrivAgree())) {
            userVO.setPrivAgree("Y");
        } else {
            userVO.setPrivAgree("N"); // 체크박스가 해제되어 null로 넘어왔을 때 방어 코드
            resultMap.put("error", false);
            resultMap.put("message", "사용자 변경 중 오류가 발생했습니다");
            return resultMap;
        }

        try {
            int result = userService.updateUserInfo(userVO);
            if(result > 0) {
                resultMap.put("success", true);
            } else {
                resultMap.put("success", false);
            }

        } catch (Exception e) {
            resultMap.put("failed", false);
        }

        return resultMap;
    }
}
