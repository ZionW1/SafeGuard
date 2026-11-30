package com.safeg.admin.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.safeg.admin.vo.BannerVO;
import com.safeg.admin.vo.FilesVO;
import com.safeg.admin.vo.Option;
import com.safeg.admin.vo.Page;
import com.safeg.admin.mapper.BannerMapper;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class BannerServiceImpl implements BannerService{

    private final BannerMapper bannerMapper;

    final FileService fileService;

    BannerServiceImpl(BannerMapper bannerMapper, FileService fileService) {
        this.bannerMapper = bannerMapper;
        this.fileService = fileService;
    }

    @Override
    public List<BannerVO> bannerList(Option option, Page page) throws Exception {
        // TODO Auto-generated method stub
        int total = count(option);
        if(total > 3){
            // page.setCount(total);
        }
        List<BannerVO> bannerList = bannerMapper.bannerList(option, page);

        return bannerList;
    }

    @Override
    public int count(Option option) throws Exception {
        // TODO Auto-generated method stub
        return bannerMapper.count(option);
    }

    @Override
    public BannerVO bannerSelect(Long id) throws Exception {
        // TODO Auto-generated method stub
        BannerVO bannerSelect = bannerMapper.bannerSelect(id);
        return bannerSelect;
    }


    @Override
    public int bannerUpdate(BannerVO bannerVO) throws Exception {
        // TODO Auto-generated method stub
        int result = bannerMapper.bannerUpdate(bannerVO);

        MultipartFile file = bannerVO.getFile();

        if(file != null){
            FilesVO uploadFile = new FilesVO();

            uploadFile.setFile(file);
            uploadFile.setFileSize(file.getSize());
            uploadFile.setStatus("BANNER");

            uploadFile.setFile(file);
            uploadFile.setFileSize(file.getSize());
            uploadFile.setFileType("banner_File");
            uploadFile.setTargetType("banner");
            uploadFile.setTargetId(bannerVO.getBannerId());
            uploadFile.setMimeType("");

            fileService.bannerUpload(uploadFile);
        }

        return result;
    }

    @Override
    public int bannerInsert(BannerVO bannerVO) throws Exception {
        // TODO Auto-generated method stub
        int result = bannerMapper.bannerInsert(bannerVO);

        MultipartFile file = bannerVO.getFile();

        if(result > 0 && file != null){
            FilesVO uploadFile = new FilesVO();

            uploadFile.setFile(file);
            uploadFile.setFileSize(file.getSize());
            uploadFile.setFileType("banner_File");
            uploadFile.setTargetType("banner");
            uploadFile.setTargetId(bannerVO.getBannerId());
            uploadFile.setMimeType("");
            uploadFile.setId(bannerVO.getBannerId());
            uploadFile.setStatusId(bannerVO.getBannerId());
            uploadFile.setStatus("banner");

            fileService.bannerUpload(uploadFile);
        }
        int total = count(new Option());

        if(total > 3){
            int oldRemove = bannerMapper.bannerOldRemove();
        }
        return result;
    }
}