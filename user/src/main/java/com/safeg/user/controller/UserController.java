package com.safeg.user.controller;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.safeg.user.vo.CustomUser;
import com.safeg.user.vo.PointHistoryVO;
import com.safeg.user.vo.UserVO;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import com.safeg.user.service.UserService;
import com.safeg.user.util.EncryptionUtil;

import lombok.extern.slf4j.Slf4j;

@Controller
@Slf4j
public class UserController {
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public UserController(UserService userService, PasswordEncoder passwordEncoder) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
    }

    /**
    * 로그인 화면
    * @return
    */
    @GetMapping("/user01")
    public String login(HttpServletRequest request, @RequestParam(value = "target", required = false) String target, @CookieValue(value="remember-id", required = false) Cookie cookie, Model model ) {
        String username = "";
        boolean rememberId = false;
        if( cookie != null ) {
            username = cookie.getValue();
            rememberId = true;
        }

        // 💡 [핵심] 주소창에 target(?target=/review03/54)이 실려왔다면 세션 대기실에 넣어둡니다.
        if (target != null && !target.isEmpty()) {
            request.getSession().setAttribute("prevPage", target);
            log.info("🎯 로그인 완료 후 갈 목적지 세션 저장: {}", target);
        }

        // 세션 대신 타임리프 화면으로 target 주소를 그대로 전달
        model.addAttribute("target", target);
        model.addAttribute("username", username);
        model.addAttribute("rememberId", rememberId);
        return "user/user01"; // 로그인 화면 열기
    }

    @GetMapping("/user02")
    public String join(Model model) {
        model.addAttribute("userVO", new UserVO());

        return "user/user02";
    }

    /**
     * 회원 가입 처리
     * 🔗 [POST] - /join
     * ➡   ⭕ /login
     *      ❌ /join?error
     * @param user
     * @return
     * @throws Exception
     */
    @PostMapping("/user02")
    @ResponseBody
    public ResponseEntity<?> joinPost(@Valid @ModelAttribute("userVO") UserVO userVO, BindingResult bindingResult, HttpServletRequest request) throws Exception {
        // 1. 비밀번호 일치 확인
        if (!userVO.isPasswordConfirmed()) {
            bindingResult.rejectValue("passwordConfirm", "password.mismatch", "비밀번호가 일치하지 않습니다.");
        }

        // 2. 유효성 검사 에러 처리
        if (bindingResult.hasErrors()) {
            // 모든 에러 메시지를 수집하여 반환
            List<String> errors = bindingResult.getFieldErrors().stream()
                    .map(e -> e.getDefaultMessage())
                    .collect(Collectors.toList());
            return ResponseEntity.badRequest().body(Map.of("success", false, "errors", errors));
        }

        String hashedPhone = EncryptionUtil.hash(userVO.getPhoneNum());

        // 2. 중복 체크 (DB의 phone_hash 컬럼과 비교)
        if (userService.phoneDuplicate(hashedPhone)) {
            // throw new RuntimeException("이미 사용 중인 번호입니다.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(Map.of("success", false, "message", "휴대폰 번호가 이미 사용 중 입니다."));
        }

        userVO.setPhoneHash(hashedPhone);

        // 3. 비밀번호 암호화 및 저장
        String rawPassword = userVO.getPassword();
        userVO.setPassword(passwordEncoder.encode(rawPassword));

        if("on".equals(userVO.getPrivAgree())) {
            userVO.setPrivAgree("Y");
        }

        int result = userService.join(userVO);

        if (result > 0) {
            // 4. 자동 로그인 시도
            UserVO loginUser = new UserVO();
            loginUser.setUserId(userVO.getUserId());
            loginUser.setPassword(rawPassword);

            boolean loginResult = userService.login(loginUser, request);

            if (loginResult) {
                return ResponseEntity.ok(Map.of("success", true, "url", "/"));
            }
        }

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("success", false, "message", "회원가입 처리 중 오류가 발생했습니다."));
    }

    @GetMapping("/mypage")
    public String mypage(@AuthenticationPrincipal CustomUser authUser, Model model) throws Exception {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication.getPrincipal() instanceof CustomUser) {
            CustomUser customUser = (CustomUser) authentication.getPrincipal();
            Long userIdFromDb = customUser.getId();
            String usernameFormDb = customUser.getUsername();

            model.addAttribute("userId", userIdFromDb);
            model.addAttribute("username", usernameFormDb);
        } else {
            model.addAttribute("userId", null);
            model.addAttribute("username", authentication.getName());
        }

        if(authUser != null){
            UserVO user = authUser.getUserVo();
            model.addAttribute("user", user);
        }else{
            return "redirect:/";
        }

        return "user/user03";
    }

    @PostMapping("/updateProfile")
    @ResponseBody // 비동기 응답을 위해 추가
    public ResponseEntity<String> updateProfile(@AuthenticationPrincipal CustomUser authUser, UserVO userVo, Model model) throws Exception{
        boolean result = false;

        try {
            // 이미지 저장 로직 실행 (Service 호출)
            result = userService.updateProfile(userVo);
            return ResponseEntity.ok("success");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("fail");
        }
    }

    @GetMapping("/addressCode")
    public String getPopupFragment() throws Exception {
        return "/popup/addressPopup :: popupBody"; // Fragment 이름 지정
    }

    @GetMapping("/bestAgent")
    public String bestAgent(@AuthenticationPrincipal CustomUser authUser, HttpServletRequest request, Model model) throws Exception{

       // 캠페인 상세 정보 조회
        List<UserVO> bestAgentList = userService.bestAgentList();
        List<PointHistoryVO> bestPayList = userService.bestPayList();

        model.addAttribute("bestAgentList", bestAgentList);
        model.addAttribute("bestPayList", bestPayList);
        model.addAttribute("currentURI", request.getRequestURI());

        return "user/user05";

    }

    @GetMapping("/findId")
    public String findId(Model model) {
        model.addAttribute("userVO", new UserVO());

        return "user/user06";
    }

    @PostMapping("/findId")
    @ResponseBody
    public ResponseEntity<?> findIdPost(@RequestParam("userNm") String userNm, @RequestParam("phoneNum") String phoneNumber, HttpServletRequest request) throws Exception {
        // 2. 유효성 검사 에러 처리
        String userId = userService.findUserId(userNm, phoneNumber);

        if (userId != null) {
                return ResponseEntity.ok(Map.of("success", true, "userId", userId));
        }

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                            .body(Map.of("success", false, "message", "아이디 찾는 중 오류가 발생했습니다."));
    }

    @GetMapping("/findPassword")
    public String findPassword(Model model) {
        model.addAttribute("userVO", new UserVO());

        return "user/user07";
    }

    @PostMapping("/reRegPw")
    @ResponseBody
    public ResponseEntity<?> reRegPw(@Valid @ModelAttribute("userVO") UserVO userVO, BindingResult bindingResult, HttpServletRequest request) throws Exception {
        // 1. 비밀번호 일치 확인
        if (!userVO.isPasswordConfirmed()) {
            bindingResult.rejectValue("passwordConfirm", "password.mismatch", "비밀번호가 일치하지 않습니다.");
        }

        // 2. 유효성 검사 에러 처리
        if (bindingResult.hasErrors()) {
            // 모든 에러 메시지를 수집하여 반환
            List<String> errors = bindingResult.getFieldErrors().stream()
                    .map(e -> e.getDefaultMessage())
                    .collect(Collectors.toList());
            return ResponseEntity.badRequest().body(Map.of("success", false, "errors", errors));
        }

        // 3. 비밀번호 암호화 및 저장
        String rawPassword = userVO.getPassword();
        userVO.setPassword(passwordEncoder.encode(rawPassword));
        int result = userService.reRegPw(userVO);

        if (result > 0) {
                return ResponseEntity.ok(Map.of("success", true));
        }

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("success", false, "message", "패스워드 변경 처리 중 오류가 발생했습니다."));
    }

    public String inquiryPhoneNum(String inquiryPhoneNum) throws Exception{
        String phoneNUm = userService.inquiryPhoneNum(inquiryPhoneNum);

        return phoneNUm;
    }

    @GetMapping("/check-id")
    @ResponseBody
    public ResponseEntity<Boolean> checkId(@RequestParam("userId") String userId) throws Exception {
        // DB에서 해당 ID가 존재하는지 확인 (count 조회)
        boolean checkId = userService.checkId(userId);
        return ResponseEntity.ok(checkId);
    }

    @GetMapping("/employeeJoin")
    public String employeeJoin(Model model) {
        model.addAttribute("userVO", new UserVO());

        return "user/user10";
    }

    @PostMapping("/employeeJoin")
    @ResponseBody // JSON 응답을 위해 추가
    public ResponseEntity<?> employeeJoinPost(@Valid @ModelAttribute("userVO") UserVO userVO, BindingResult bindingResult, HttpServletRequest request) throws Exception {
        if(userVO.getUserId() == null || userVO.getUserId().isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "아이디를 입력해주세요."));
        }

        // 1. 비밀번호 일치 확인
        if (!userVO.isPasswordConfirmed()) {
            bindingResult.rejectValue("passwordConfirm", "password.mismatch", "비밀번호가 일치하지 않습니다.");
        }

        // 2. 유효성 검사 에러 처리
        if (bindingResult.hasErrors()) {
            // 모든 에러 메시지를 수집하여 반환
            List<String> errors = bindingResult.getFieldErrors().stream()
                    .map(e -> e.getDefaultMessage())
                    .collect(Collectors.toList());
            return ResponseEntity.badRequest().body(Map.of("success", false, "errors", errors));
        }

        String hashedPhone = EncryptionUtil.hash(userVO.getPhoneNum());
        // 2. 중복 체크 (DB의 phone_hash 컬럼과 비교)
        if (userService.phoneDuplicate(hashedPhone)) {
            // throw new RuntimeException("이미 사용 중인 번호입니다.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("success", false, "message", "휴대폰 번호가 이미 사용 중 입니다."));
        }

        userVO.setPhoneHash(hashedPhone);

        // 3. 비밀번호 암호화 및 저장
        String rawPassword = userVO.getPassword();
        userVO.setPassword(passwordEncoder.encode(rawPassword));

        if("on".equals(userVO.getPrivAgree())) {
            userVO.setPrivAgree("Y");
        }

        int result = userService.employeeJoin(userVO);

        if (result > 0) {
            // 4. 자동 로그인 시도
            UserVO loginUser = new UserVO();
            loginUser.setUserId(userVO.getUserId());
            loginUser.setPassword(rawPassword);

            boolean loginResult = userService.login(loginUser, request);

            if (loginResult) {
                return ResponseEntity.ok(Map.of("success", true, "url", "/"));
            }
        }

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of("success", false, "message", "회원가입 처리 중 오류가 발생했습니다."));
    }
}
