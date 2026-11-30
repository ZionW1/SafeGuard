package com.safeg.user.controller;

import java.security.Principal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.safeg.user.service.FileService;
import com.safeg.user.service.MyPageService;
import com.safeg.user.service.UserService;
import com.safeg.user.util.EncryptionUtil;
import com.safeg.user.vo.CalendarEventVO;
import com.safeg.user.vo.CustomUser;
import com.safeg.user.vo.FilesVO;
import com.safeg.user.vo.PointHistoryVO;
import com.safeg.user.vo.UserAddressVO;
import com.safeg.user.vo.UserCampaignVO;
import com.safeg.user.vo.UserVO;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Controller
@RequestMapping("/mypage")
@RequiredArgsConstructor
@Slf4j
public class MyPageController {

    @Autowired
    private MyPageService myPageService;

    @Autowired
    private FileService fileService;

    @Autowired
    UserService userService;

    @GetMapping("/calendarPage")
    public String getUserPage(Model model, HttpServletRequest request) throws Exception {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication.getPrincipal() instanceof CustomUser) {
            CustomUser customUser = (CustomUser) authentication.getPrincipal();
            Long userIdFromDb = customUser.getId(); // 실제 id 값
            String username = customUser.getUsername(); // 로그인 아이디 (userId)

            FilesVO file = fileService.getMypageImage(String.valueOf(userIdFromDb), "profile");

            model.addAttribute("currentURI", request.getRequestURI());
            model.addAttribute("userId", userIdFromDb); // 뷰에서 DB ID를 사용할 수 있도록 모델에 추가
            model.addAttribute("username", username); // 필요한 경우 username도 추가
            model.addAttribute("file", file); // 필요한 경우 username도 추가

        } else {
            model.addAttribute("userId", null);
            model.addAttribute("username", authentication.getName());
        }
        return "user/user04";
    }

    @GetMapping("/infoUpdate")
    public String mypage(@AuthenticationPrincipal CustomUser authUser, HttpServletRequest request, Model model) throws Exception {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if(authentication.getPrincipal() instanceof CustomUser){
            CustomUser customUser = (CustomUser) authentication.getPrincipal();
            Long userIdFromDb = customUser.getId(); // ⭐ users 테이블의 실제 id 값을 가져왔다! ⭐
            String username = customUser.getUsername(); // 로그인 아이디 (userId)

            FilesVO selectProfile = fileService.getMypageImage(String.valueOf(userIdFromDb), "profile");
            FilesVO getIdentity = fileService.getMypageImage(String.valueOf(userIdFromDb), "identification");
            FilesVO getCertificate = fileService.getMypageImage(String.valueOf(userIdFromDb), "certificate");

            UserVO userInfo = userService.select(username);
            UserAddressVO getAddress = myPageService.getAddress(userInfo.getId());

            model.addAttribute("currentURI", request.getRequestURI());
            model.addAttribute("userId", userIdFromDb); // 뷰에서 DB ID를 사용할 수 있도록 모델에 추가
            model.addAttribute("username", username); // 필요한 경우 username도 추가
            model.addAttribute("file", selectProfile); // 필요한 경우 username도 추가
            model.addAttribute("getCertificate", getCertificate); // 필요한 경우 username도 추가
            model.addAttribute("getIdentity", getIdentity); // 필요한 경우 username도 추가

            model.addAttribute("getAddress", getAddress);
            model.addAttribute("user", userInfo);
        }else{
            return "redirect:/";
        }

        return "user/user03";
    }

    @GetMapping("/changePasswordPage")
    public String changePasswordPage(HttpServletRequest request, Model model) throws Exception {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if(authentication.getPrincipal() instanceof CustomUser){
            CustomUser customUser = (CustomUser) authentication.getPrincipal();
            Long userIdFromDb = customUser.getId(); // ⭐ users 테이블의 실제 id 값을 가져왔다! ⭐
            String username = customUser.getUsername(); // 로그인 아이디 (userId)
            FilesVO file = fileService.getMypageImage(String.valueOf(userIdFromDb), "profile");

            model.addAttribute("userId", userIdFromDb); // 뷰에서 DB ID를 사용할 수 있도록 모델에 추가
            model.addAttribute("username", username); // 필요한 경우 username도 추가
            model.addAttribute("file", file); // 필요한 경우 username도 추가

            model.addAttribute("currentURI", request.getRequestURI());
            model.addAttribute("userId", userIdFromDb); // 뷰에서 DB ID를 사용할 수 있도록 모델에 추가
            model.addAttribute("username", username); // 필요한 경우 username도 추가
        }else{
            return "redirect:/";
        }

        return "mypage/changePasswordPage";
    }


    @PostMapping("/changePassword")
    @ResponseBody // JSON 응답을 위해 사용
    public ResponseEntity<Map<String, Object>> changePassword(@RequestParam("currentPassword") String currentPassword, @RequestParam("newPassword") String newPassword) throws Exception {
        Map<String, Object> response = new HashMap<>();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Long userId = null;

        if (authentication == null || !authentication.isAuthenticated()) {
            response.put("success", false);
            response.put("message", "로그인 상태가 아닙니다.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
        }
        if(authentication.getPrincipal() instanceof CustomUser){
            CustomUser customUser = (CustomUser) authentication.getPrincipal();
            userId = customUser.getId(); // ⭐ users 테이블의 실제 id 값을 가져왔다! ⭐
        }

        if (userId == null) {
            response.put("success", false);
            response.put("message", "사용자 정보를 찾을 수 없습니다.");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        }

        try {
            boolean isChanged = myPageService.changeUserPassword(userId, currentPassword, newPassword);
            if (isChanged) {
                response.put("success", true);
                response.put("message", "비밀번호가 성공적으로 변경되었습니다.");
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "현재 비밀번호가 일치하지 않거나 새 비밀번호를 변경할 수 없습니다.");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
            }
        } catch (IllegalArgumentException e) { // 서비스 계층에서 발생한 특정 예외 처리
            response.put("success", false);
            response.put("message", e.getMessage()); // 예를 들어 "새 비밀번호가 현재 비밀번호와 동일합니다."
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
        } catch (Exception e) {
            log.error("비밀번호 변경 중 서버 오류 발생: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "비밀번호 변경 중 오류가 발생했습니다.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @PostMapping("/applyBodyguard")
    @ResponseBody
    public Map<String, Object> applyBodyguard (@AuthenticationPrincipal CustomUser authUser, @ModelAttribute UserVO userVO, Model model) throws Exception {
        Map<String, Object> response = new HashMap<>();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        int result = 0;

        if(authentication.getPrincipal() instanceof CustomUser){
            CustomUser customUser = (CustomUser) authentication.getPrincipal();
            Long userIdFromDb = customUser.getId(); // ⭐ users 테이블의 실제 id 값을 가져왔다! ⭐

            try {
                result = myPageService.applyBodyguard(userIdFromDb, userVO.getGuardType());

                if(result > 0) {
                    // 경호원 신청 성공
                    response.put("success", true);
                    response.put("message", "사용자가 성공적으로 경호원 요청 되었습니다.");
                } else {
                    // 경호원 신청 실패
                    response.put("error", false);
                    response.put("message", "사용자 변경 중 오류가 발생했습니다.");
                }
            } catch (Exception e) {
                response.put("error", false);
                response.put("message", "사용자 변경 중 오류가 발생했습니다: " + e.getMessage());
                // 필요하다면 에러 코드 등 추가 정보 포함
            }
        } else {
            response.put("error", false);
            response.put("message", "사용자 인증 정보가 없습니다.");
        }
        return response;
    }

    @GetMapping("/calendar")
    @ResponseBody // 이 메서드만 데이터를 반환하게 함
    public List<CalendarEventVO> getCalendarEvents(
            @RequestParam("start") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start, @RequestParam("end") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end,
            Principal principal, @AuthenticationPrincipal CustomUser authUser) throws Exception {
        String userId = principal.getName();
        String userNo = "";

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if(authentication.getPrincipal() instanceof CustomUser){
            CustomUser customUser = (CustomUser) authentication.getPrincipal();
            Long userIdFromDb = customUser.getId(); // ⭐ users 테이블의 실제 id 값을 가져왔다! ⭐
            userNo = String.valueOf(userIdFromDb);
        }

        List<CalendarEventVO> getEventStatus = myPageService.getCompletedDatesForUser(userNo, start, end);

        // DB에서 가져온 신청 날짜 (예시)
        List<CalendarEventVO> events = ((Collection<CalendarEventVO>) getEventStatus).stream()
        .map(eventVO -> {
            // 매퍼에서 가져온 eventVO의 status 값을 확인
            String status = eventVO.getStatus();
            String displayTitle; // 화면에 보여줄 제목
            String color;        // 이벤트 색상
            String applyDate = eventVO.getApplyDate();

            switch (status) {
                case "0": // 'APPLIED' 상태일 때
                    displayTitle = "신청 중";
                    color = "#95a5a6"; // 파란색 계열
                    break;
                case "1": // 'COMPLETED' 상태일 때
                    displayTitle = "출근";
                    color = "#629eeb"; // 초록색 계열
                    break;
                // ⭐ 필요한 다른 상태에 대한 케이스 추가 ⭐
                case "2": // 예를 들어 '거절' 상태
                    displayTitle = "완료";
                    color = "#28a745"; // 붉은색 계열 (이전 추천 색상)
                    break;
                case "3": // 예를 들어 '취소' 상태
                    displayTitle = "지각";
                    color = "#8e44ad"; // 회색 계열 (이전 추천 색상)
                    break;
                case "4": // 예를 들어 '취소' 상태
                    displayTitle = "결근";
                    color = "#f39c12"; // 회색 계열 (이전 추천 색상)
                    break;
                case "5": // 예를 들어 '취소' 상태
                    displayTitle = "무단";
                    color = "#e74c3c"; // 회색 계열 (이전 추천 색상)
                    break;
                case "8": // 예를 들어 '취소' 상태
                    displayTitle = "신청중";
                    color = "#95a5a6"; // 회색 계열 (이전 추천 색상)
                    break;
                case "9": // 예를 들어 '취소' 상태
                    displayTitle = "완료";
                    color = "#28a745"; // 회색 계열 (이전 추천 색상)
                    break;
                default: // 그 외의 알 수 없는 상태일 때
                    displayTitle = "알 수 없음";
                    color = "#cccccc"; // 기본 회색
                    break;
            }
            eventVO.setTitle(displayTitle);
            // 여기서는 새로운 객체를 생성하는 방식 (더 안전함)으로 가정
            return new CalendarEventVO(eventVO.getTitle(), applyDate, applyDate, color, eventVO.getStatus(), eventVO.getApplyDate());
        }).collect(Collectors.toList());

        return events;
    }

    @PostMapping("/updateInfo")
    @ResponseBody
    public Map<String, Object> updateInfo(@AuthenticationPrincipal CustomUser authUser, UserVO userVO, BindingResult bindingResult, Model model) throws Exception{
        Map<String, Object> response = new HashMap<>();
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        int result = 0;

        if(authentication.getPrincipal() instanceof CustomUser){
            CustomUser customUser = (CustomUser) authentication.getPrincipal();
            Long userIdFromDb = customUser.getId(); // ⭐ users 테이블의 실제 id 값을 가져왔다! ⭐
            String username = customUser.getUsername(); // 로그인 아이디 (userId)

            userVO.setId(userIdFromDb);

            // 만약 userId(아이디 문자열)도 필요하다면 세팅
            userVO.setUserId(customUser.getUsername());
            try {
                // 일반 유저로 변경하는 서비스 로직 호출
                result = myPageService.updateInfo(userVO);

                if (result > 0) {
                    Authentication auth = SecurityContextHolder.getContext().getAuthentication();

                    customUser.getUserVo().setPhoneNum(userVO.getPhoneNum());
                    customUser.getUserVo().setBankNm(userVO.getBankNm());
                    customUser.getUserVo().setAccountNumber(userVO.getAccountNumber());
                    customUser.getUserVo().setDepositor(userVO.getDepositor());
                    customUser.getUserVo().setAddress(userVO.getAddress());
                    customUser.getUserVo().setDetailAddress(userVO.getDetailAddress());

                    // 새로운 인증 객체 생성
                    Authentication newAuth = new UsernamePasswordAuthenticationToken(
                        customUser,
                        auth.getCredentials(),
                        auth.getAuthorities()
                    );

                    // 세션 매니저에 새로운 인증 정보 덮어쓰기
                    SecurityContextHolder.getContext().setAuthentication(newAuth);

                    response.put("success", true);
                    response.put("message", "사용자의 정보가 성공적으로 변경되었습니다.");

                } else {
                    // 쿼리는 실행됐으나 수정된 행이 0개인 경우
                    response.put("success", false);
                    response.put("message", "수정된 정보가 없습니다. ID를 확인해주세요.");
                }
            } catch (Exception e) {
                response.put("success", false);
                response.put("message", "사용자 변경 중 오류가 발생했습니다: " + e.getMessage());
                // 필요하다면 에러 코드 등 추가 정보 포함
            }
        }

        return response;
    }

    @PostMapping("/uploadImage")
    @ResponseBody
    public String uploadImage(@AuthenticationPrincipal CustomUser authUser, UserVO userVO, Model model) throws Exception{
        if (userVO.getResidentNum() != null && !userVO.getResidentNum().trim().isEmpty()) {
            try {
                // 보내주신 EncryptionUtil의 encrypt 메서드 호출
                String encryptedData = EncryptionUtil.encrypt(userVO.getResidentNum());

                // 암호화된 텍스트(Base64 형태)를 다시 VO에 저장
                userVO.setResidentNum(encryptedData);

            } catch (Exception e) {
                log.error("::::: 주민등록번호 암호화 중 오류 발생 :::::", e);
                return "주민등록번호 암호화 중 오류 발생";
            }
        }

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        CustomUser customUser = (CustomUser) authentication.getPrincipal();
        Long userIdFromDb = customUser.getId();

        int result = myPageService.updateUserInfo(userIdFromDb, userVO);

        if(result > 0) {
            myPageService.uploadImage(userVO);
        } else {
            return "회원 프로필 업데이트 실패";
        }

        return "redirect:/mypage/infoUpdate";
    }

    @PostMapping("/markDeleted/{id}") // 👈 POST 메서드로 변경하고 URL 의미도 변경
    @ResponseBody
    public ResponseEntity<String> markFileAsDeleted(@PathVariable("id") String id) throws Exception {
        int result = fileService.delete(id);

        // 파일 상태 변경 성공
        if (result > 0) {
            return ResponseEntity.ok("SUCCESS"); // HTTP 200 OK와 함께 "SUCCESS" 반환
        }
        // 파일 상태 변경 실패
        return ResponseEntity.status(400).body("FAIL"); // HTTP 400 Bad Request와 함께 "FAIL" 반환 (삭제 실패가 500은 아닐 수 있으니 400으로 변경)
    }

    @SuppressWarnings("null")
    @GetMapping("/point")
    public String point (@AuthenticationPrincipal CustomUser authUser, HttpServletRequest request, Model model) throws Exception{
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication.getPrincipal() instanceof CustomUser) {
            CustomUser customUser = (CustomUser) authentication.getPrincipal();
            Long id = customUser.getId();
            String username = customUser.getUsername();

            FilesVO file = fileService.getMypageImage(String.valueOf(id), "profile");

            model.addAttribute("userId", id);
            model.addAttribute("username", username);
            model.addAttribute("file", file);

            List<UserCampaignVO> campaignIds = myPageService.campaignId(id);
            List<UserCampaignVO> pointList = myPageService.pointList(id);
            List<UserCampaignVO> referrerPayList = myPageService.referrerPayList(id);

            int workPoint = 0;
            if (pointList != null && !pointList.isEmpty()) {
                for (UserCampaignVO workPay : pointList) {
                    workPoint += workPay.getCampaignPay();
                }
                pointList.get(0).setTotalPoint(workPoint); // 총 포인트를 첫 번째 객체에 설정
            }

            int referrerPoint = 0;
            if (referrerPayList != null && !referrerPayList.isEmpty()) {
                for (UserCampaignVO referrerPay : referrerPayList) {
                    referrerPoint += referrerPay.getTotalAmount();
                }
            }

            List<UserCampaignVO> leaderPayList = null;
            String authCd = null;
            int leaderPoint = 0;

            if ((campaignIds != null && !campaignIds.isEmpty())&& "03".equals(campaignIds.get(0).getAuthCd())){
                authCd = campaignIds.get(0).getAuthCd();
                if ("03".equals(authCd)) {
                    leaderPayList = myPageService.leaderPayList(id, campaignIds);
                    if (leaderPayList != null && !leaderPayList.isEmpty()) {
                        for (UserCampaignVO leaderPay : leaderPayList) {
                            leaderPoint += leaderPay.getLeaderPoint();
                        }
                        leaderPayList.get(0).setTotalPoint(leaderPoint);
                        model.addAttribute("leaderPayList", leaderPayList);
                    } else {
                        model.addAttribute("leaderPayList", leaderPayList != null ? leaderPayList : Collections.emptyList());
                    }
                }
            }

            int pointFull = myPageService.pointFull(id);
            int totalPoint = workPoint + referrerPoint + leaderPoint;
            LocalDate today = LocalDate.now();

            String todayStr = today.format(DateTimeFormatter.ofPattern("yyyy-MM"));

            model.addAttribute("today", todayStr);
            model.addAttribute("pointList", pointList != null ? pointList : Collections.emptyList());
            model.addAttribute("authCd", authCd);
            model.addAttribute("referrerPayList", referrerPayList != null ? referrerPayList : Collections.emptyList());
            model.addAttribute("id", id);
            model.addAttribute("pointFull", pointFull);
            model.addAttribute("totalPoint", totalPoint);
            model.addAttribute("currentURI", request.getRequestURI());
        }
        return "mypage/point";
    }

    @GetMapping("/pointList")
    public String pointList(@AuthenticationPrincipal CustomUser authUser, HttpServletRequest request, Model model) throws Exception {
        // 1. 사용자 정보 확인 (SecurityContext 직접 접근 대신 매개변수 활용 권장)
        if (authUser == null) return "redirect:/user01";

        Long userNo = authUser.getId();
        String username = authUser.getUsername();

        // 프로필 이미지 및 기본 정보 설정
        FilesVO file = fileService.getMypageImage(String.valueOf(userNo), "profile");
        model.addAttribute("userId", userNo);
        model.addAttribute("username", username);
        model.addAttribute("file", file);
        model.addAttribute("id", userNo);
        model.addAttribute("currentURI", request.getRequestURI());

        // 2. 날짜 설정
        String targetMonth = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM"));

        // 3. 포인트 리스트 및 금액 조회 (기본 3종)
        List<PointHistoryVO> referrerList = myPageService.referrerList(userNo, targetMonth);
        List<PointHistoryVO> attendList = myPageService.attendList(userNo, targetMonth);
        List<PointHistoryVO> workList = myPageService.workList(userNo, targetMonth);
        List<PointHistoryVO> overPayList = myPageService.overPayList(userNo, targetMonth);

        // 금액 문자열을 안전하게 정수로 변환 (null이면 0)
        int rAmt = parseAmount(myPageService.referrerAmount(userNo, targetMonth));
        int aAmt = parseAmount(myPageService.attendAmount(userNo, targetMonth));
        int wAmt = parseAmount(myPageService.workAmount(userNo, targetMonth));
        int lAmt = 0; // 리더 금액 초기화
        int opAmt = parseAmount(myPageService.overPayAmount(userNo, targetMonth));

        // 4. 권한(authCd)에 따른 추가 로직 처리
        String userAuth = myPageService.getUserAuth(userNo);
        if (userAuth != null && !userAuth.isEmpty()) {
            model.addAttribute("authCd", userAuth);

            if ("03".equals(userAuth)) {
                List<PointHistoryVO> leaderList = myPageService.leaderList(userNo, targetMonth);

                lAmt = leaderList.stream().mapToInt(PointHistoryVO::getAmount).sum();

                model.addAttribute("leaderList", leaderList != null ? leaderList : Collections.emptyList());
                model.addAttribute("leaderAmount", lAmt);
                // model.addAttribute("leaderAmount", lAmt);
            }
        }

        // 5. 공통 Model 설정
        model.addAttribute("referrerList", referrerList != null ? referrerList : Collections.emptyList());
        model.addAttribute("attendList", attendList != null ? attendList : Collections.emptyList());
        model.addAttribute("workList", workList != null ? workList : Collections.emptyList());
        model.addAttribute("overPayList", overPayList != null ? overPayList : Collections.emptyList());

        model.addAttribute("referrerAmount", rAmt);
        model.addAttribute("attendAmount", aAmt);
        model.addAttribute("workAmount", wAmt);
        model.addAttribute("overPayAmount", opAmt);

        // 최종 합계 계산 (리더 금액 포함)
        model.addAttribute("totalPoint", rAmt + wAmt + lAmt + opAmt);

        return "mypage/pointList";
    }

    /**
     * String 금액을 안전하게 int로 변환하는 유틸리티 메서드
     */
    private int parseAmount(String amt) {
        if (amt == null || amt.trim().isEmpty()) return 0;
        try {
            return Integer.parseInt(amt);
        } catch (NumberFormatException e) {
            return 0; // 숫자가 아닌 형식이 올 경우 대비
        }
    }

    @PostMapping("/deleteImage")
    @ResponseBody
    public ResponseEntity<String> deleteImage(@AuthenticationPrincipal CustomUser authUser, UserVO userVO) throws Exception {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated() && authentication.getPrincipal() instanceof CustomUser) {
            CustomUser customUser = (CustomUser) authentication.getPrincipal();
            userVO.setId(customUser.getId());
            int result = fileService.deleteImage(userVO);
            if (result > 0) {
                return ResponseEntity.ok("SUCCESS");
            } else {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("FAIL");
            }
        }else{
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Unauthorized");
        }
    }

    @GetMapping("/guardApply")
    public String guardApply(@AuthenticationPrincipal CustomUser authUser, HttpServletRequest request, Model model) throws Exception {
        Long userIdFromDb = authUser.getUserVo().getId();
        String username = authUser.getUserVo().getUserId();
        UserVO userInfo = userService.select(username);
        String residentNum = userInfo.getResidentNum();

        if(residentNum == null){
            log.info("주민등록번호가 null입니다.");
        } else {
            String cleanNum = residentNum.replaceAll("-", "").trim();
            if (cleanNum.length() != 13) {
                log.info("주민등록번호가 13자리가 아닙니다.");
                // 주민등록번호가 13자리가 아닌 경우 처리 (예: 오류 메시지 반환)
                model.addAttribute("error", "주민등록번호가 올바르지 않습니다.");
                return "mypage/guardApply"; // 또는 다른 적절한 뷰로 리다이렉트
            } else {
                log.info("주민등록번호 13자리 확인 완료");
                // 3. 마스킹 처리 (예: 990101-1****** 형태로 변환)
                // 앞 6자리 + "-" + 성별자리(1자리) + 뒷자리 6자리를 '*'로 마스킹
                String maskedNum = cleanNum.substring(0, 6) + "-" + cleanNum.substring(6, 7) + "******";

                // 4. 모델이나 객체에 세팅
                userInfo.setResidentNum(maskedNum);
            }
        }

        FilesVO selectProfile = fileService.getMypageImage(String.valueOf(userIdFromDb), "profile");
        FilesVO getIdentity = fileService.getMypageImage(String.valueOf(userIdFromDb), "identification");
        FilesVO getCertificate = fileService.getMypageImage(String.valueOf(userIdFromDb), "certificate");

        model.addAttribute("currentURI", request.getRequestURI());
        model.addAttribute("userId", userIdFromDb); // 뷰에서 DB ID를 사용할 수 있도록 모델에 추가
        model.addAttribute("username", username); // 필요한 경우 username도 추가
        model.addAttribute("file", selectProfile); // 필요한 경우 username도 추가
        model.addAttribute("getIdentity", getIdentity); // 필요한 경우 username도 추가
        model.addAttribute("getCertificate", getCertificate); // 필요한 경우 username도 추가
        model.addAttribute("userInfo", userInfo);

        return "mypage/guardApply";
    }

    @GetMapping("/mypageMenu")
    public String mypageMenu(@AuthenticationPrincipal CustomUser authUser, HttpServletRequest request, Model model) throws Exception {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication.getPrincipal() instanceof CustomUser){
            CustomUser customUser = (CustomUser) authentication.getPrincipal();
            Long userIdFromDb = customUser.getId();
            String username = customUser.getUsername(); // 로그인 아이디 (userId)
            UserVO user = authUser.getUserVo();
            FilesVO selectProfile = fileService.getMypageImage(String.valueOf(userIdFromDb), "profile");

            int pointFull = myPageService.pointFull(userIdFromDb);

            model.addAttribute("currentURI", request.getRequestURI());
            model.addAttribute("userId", userIdFromDb);
            model.addAttribute("username", username);
            model.addAttribute("file", selectProfile);
            model.addAttribute("user", user);
            model.addAttribute("pointFull", pointFull);
        }
        return "mypage/mypageMenu";
    }
}