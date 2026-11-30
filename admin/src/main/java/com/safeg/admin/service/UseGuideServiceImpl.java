package com.safeg.admin.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.safeg.admin.mapper.UseGuideMapper;
import com.safeg.admin.vo.AdminContentVO;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class UseGuideServiceImpl implements UseGuideService {

    @Autowired
    UseGuideMapper useGuideMapper;

    @Override
    public AdminContentVO useGuideSelect() throws Exception {
        // TODO Auto-generated method stub
        AdminContentVO useGuideSelect = useGuideMapper.useGuideSelect();
        return useGuideSelect; // 임시로 성공 반환
    }

    @Override
    public int useGuideInsert(AdminContentVO adminContentVO) throws Exception {
        // TODO Auto-generated method stub
        int result = useGuideMapper.useGuideInsert(adminContentVO);
        return result; // 임시로 성공 반환
    }

    @Override
    public int useGuideUpdate(AdminContentVO adminContentVO) throws Exception {
        // TODO Auto-generated method stub
        int result = useGuideMapper.useGuideUpdate(adminContentVO);
        return result; // 임시로 성공 반환
    }
}
