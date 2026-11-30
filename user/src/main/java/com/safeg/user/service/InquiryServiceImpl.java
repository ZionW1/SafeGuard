package com.safeg.user.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.safeg.user.mapper.InquiryMapper;
import com.safeg.user.vo.InquiryVO;

import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class InquiryServiceImpl implements InquiryService {

    @Autowired
    private InquiryMapper supportMapper;

    @Autowired
    private AligoSmsService aligoSmsService;

    @Override
    @Transactional
    public int inquiryInsert(InquiryVO inquiryVO) throws Exception {
        // TODO Auto-generated method stub
            // DB 저장 로직 구현 (예: supportMapper.insertSupport(supportVO))
            // 예시로 로그 출력
            int result = supportMapper.inquiryInsert(inquiryVO);

            if("01".equals(inquiryVO.getInquiryType())) {
                inquiryVO.setInquiryType("진행");
            } else if("02".equals(inquiryVO.getInquiryType())) {
                inquiryVO.setInquiryType("경호");
            } else {
                inquiryVO.setInquiryType("수행");
            }

            aligoSmsService.inquiryAsync(inquiryVO);

            return result;
    }

}
