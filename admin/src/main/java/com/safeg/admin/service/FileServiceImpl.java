package com.safeg.admin.service;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.FileCopyUtils;
import org.springframework.web.multipart.MultipartFile;

import com.safeg.admin.mapper.FileMapper;
import com.safeg.admin.vo.CommonData;
import com.safeg.admin.vo.FilesVO;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
public class FileServiceImpl implements FileService{

    @Autowired
    private FileMapper fileMapper;

    @Value("${upload.path}") // application.properties 에서 지정한 업로드 경로 가져옴
    private String uploadPath;

    // String uploadPath = CommonData.getUploadPath();

    @Override
    public List<FilesVO> list() throws Exception{
        List<FilesVO> fileList = fileMapper.list();
        return fileList;
    }

    @Override
    public FilesVO select(String id) throws Exception{
        String status = "campaign";
        FilesVO file = fileMapper.select(id, status);
        return file;
    }

    @Override
    public int insert(FilesVO file) throws Exception{
        int result = fileMapper.insert(file);
        return result;
    }

    @Override
    public int update(FilesVO file) throws Exception{
        int result = fileMapper.update(file);
        return result;
    }

    /**
     * 파일 삭제
     * 1. 파일 시스템의 파일 삭제
     * 2. DB 파일 정보 삭제
     */
    @Override
    public int delete(String id) throws Exception{
        int result = fileMapper.delete(id);
        return result;
    }

    @Override
    public boolean upload(FilesVO file) throws Exception {
        MultipartFile mf = file.getFile();
        String originalName = mf.getOriginalFilename();
        int lastDotIndex = originalName.lastIndexOf('.');
        String extension = originalName.substring(lastDotIndex + 1);
        long fileSize = mf.getSize();
        byte[] fileData = mf.getBytes();

        String uploadPath = CommonData.getUploadPath();

        // [수정 2] 업로드할 폴더가 없으면 자동으로 생성하는 로직 추가
        File targetDir = new File(uploadPath);
        if (!targetDir.exists()) {
            log.warn("업로드 폴더가 존재하지 않아 새로 생성합니다: " + uploadPath);
            targetDir.mkdirs(); // 하위 디렉토리까지 한 번에 생성
        }

        // 1. 파일 복사
        // 파일명 중복 방지 : UUID 활용
        String fileName = UUID.randomUUID().toString() + "_" + originalName;
        File uploadFile = new File(uploadPath, fileName);

        // FileCopyUtils.copy(파일데이터, 파일객체) -> 실제 파일 업로드 실행
        FileCopyUtils.copy(fileData, uploadFile);

        // 2. DB 등록을 위한 데이터 세팅
        file.setImage(fileName);
        file.setFilePath(uploadFile.getPath());
        file.setFileSize(fileSize);
        file.setFileExtension(extension);
        file.setOriginalName(originalName);
        file.setSavedName(fileName);

        // MyBatis를 통한 DB 인서트
        fileMapper.insert(file);

        return true;
    }

    @Override
    public List<FilesVO> listByParent(FilesVO file) throws Exception {
        List<FilesVO> fileList = fileMapper.listByParent(file);
        return fileList;
    }

    @Override
    public int deleteByParent(FilesVO file) throws Exception {
        List<FilesVO> deleteFileList = fileMapper.listByParent(file);

        // 파일 시스템 파일 삭제
        for(FilesVO f : deleteFileList){
            File deleteFile = new File(f.getFilePath());
            if(deleteFile.exists()){
                deleteFile.delete();
                // delete(f.getId());
            }
        }
        // 첨부된 파일 전체 한번에 삭제
        int result = fileMapper.deleteByParent(file);
        log.info(result + "건의 파일 정보가 삭제 되었습니다.");

        return result;
    }

    @Override
    public boolean bannerUpload(FilesVO file) throws Exception {
        // TODO Auto-generated method stub
        MultipartFile mf = file.getFile();
        String originalName = mf.getOriginalFilename();
        int lastDotIndex = originalName.lastIndexOf('.');
        String extension = originalName.substring(lastDotIndex + 1);
        long fileSize = mf.getSize();
        byte[] fileData = mf.getBytes();
        String uploadPath = CommonData.getUploadPath();

        // ⭐️ 파일 업로드
        // 1. 파일 데이터를 업로드 경로에 복사
        // 2. 업로드된 파일 정보를 DB에 등록

        // 1. 파일복사
        // 파일명 중복 방지 : 파일명 뒤에 날짜데이터 또는 UID를 붙여준다.
        String fileName = UUID.randomUUID().toString() + "_" + originalName;
        File uploadFile = new File(uploadPath, fileName);
        // 파일 경로 : /Users/pieck/Documents/upload/UID_파일명.png
        // FileCopyUtils.copy(파일데이터, 파일객체)
        FileCopyUtils.copy(fileData, uploadFile); // 파일 업로드

        // 2. DB 등록
        file.setImage(fileName);
        file.setFilePath(uploadFile.getPath());
        file.setFileSize(fileSize);
        file.setFileExtension(extension);
        file.setOriginalName(originalName);
        file.setSavedName(fileName);

        fileMapper.bannerInsert(file);

        return true;
    }

    public FilesVO bannerSelect(Long id) throws Exception {
        // TODO Auto-generated method stub
        FilesVO fileBanner = new FilesVO();
        fileBanner.setTargetType("banner");
        fileBanner.setTargetId(id);

        fileBanner = fileMapper.bannerSelect(id);
        return fileBanner;
    }

    @Override
    public boolean bannerUpdate(FilesVO file) throws Exception {
        // TODO Auto-generated method stub
        MultipartFile mf = file.getFile();
        String originalName = mf.getOriginalFilename();
        int lastDotIndex = originalName.lastIndexOf('.');
        String extension = originalName.substring(lastDotIndex + 1);
        long fileSize = mf.getSize();
        byte[] fileData = mf.getBytes();
        String uploadPath = CommonData.getUploadPath();

        // ⭐️ 파일 업로드
        // 1. 파일 데이터를 업로드 경로에 복사
        // 2. 업로드된 파일 정보를 DB에 등록

        // 1. 파일복사
        // 파일명 중복 방지 : 파일명 뒤에 날짜데이터 또는 UID를 붙여준다.
        String fileName = UUID.randomUUID().toString() + "_" + originalName;
        File uploadFile = new File(uploadPath, fileName);
        // 파일 경로 : /Users/pieck/Documents/upload/UID_파일명.png
        // FileCopyUtils.copy(파일데이터, 파일객체)
        FileCopyUtils.copy(fileData, uploadFile); // 파일 업로드

        file.setImage(fileName);
        file.setFilePath(uploadFile.getPath());
        file.setFileSize(fileSize);
        file.setFileExtension(extension);
        file.setOriginalName(originalName);
        file.setSavedName(fileName);

        fileMapper.bannerUpdate(file);

        return true;
    }

    @Override
    public int bannerRemoveFile(String id) throws Exception {
        // TODO Auto-generated method stub
        int result = fileMapper.bannerRemoveFile(id);

        return result;
    }

    public List<FilesVO> userImageFile(String id) throws Exception{
        List<FilesVO> image = fileMapper.userImageFile(id);

        return image;
    }

    @Override
    public FilesVO getMypageImage(String id, String targetType) throws Exception {
        FilesVO file = fileMapper.getMypageImage(id, targetType);

        return file;
    }

    @Override
    public FilesVO getInfoImage(String id, String fileType, String targetType) throws Exception {
        FilesVO file = fileMapper.getInfoImage(id, fileType, targetType);

        return file;
    }

    @Override
    public int updateFileCampaign() throws Exception {
        int result = fileMapper.updateFileCampaign();

        return result;
    }

    @Override
    public Resource identificationFile(String fileType, String targetType) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        // 1. 압축 스트림 열기
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            Set<Long> processedFileIds = new HashSet<>();

            // 🚨 중요: 나중에 꼭 파라미터를 넘겨서 해당 캠페인 것만 조회하도록 mapper 메서드를 수정하시는 걸 추천합니다!
            List<Long> fileIdsForUser = fileMapper.identFileList(fileType, targetType);

            for (Long fileId : fileIdsForUser) {
                if (!processedFileIds.add(fileId)) {
                    log.warn("File ID {} 는 이미 ZIP에 추가되었거나 중복 조회되었습니다. 건너뜝니다.", fileId);
                    continue;
                }

                FilesVO fileInfo = getInfoImage(String.valueOf(fileId), fileType, targetType);

                if (fileInfo == null) {
                    log.warn("File ID {} 에 대한 파일 정보를 찾을 수 없습니다. ZIP에서 제외합니다.", fileId);
                    continue;
                }

                Path filePath = Paths.get(fileInfo.getFilePath());
                if (!Files.exists(filePath) || !Files.isReadable(filePath)) {
                    log.warn("경로 {} 의 파일 {} 을(를) 찾을 수 없거나 읽을 수 없습니다. ZIP에서 제외합니다.", filePath.toString(), fileInfo.getOriginalName());
                    continue;
                }

                // ✨ 압축 파일 내 파일명 중복을 방지하기 위해 파일ID를 접두사로 붙임
                String safeFileName = fileId + "_" + fileInfo.getOriginalName();
                ZipEntry zipEntry = new ZipEntry(safeFileName);
                zos.putNextEntry(zipEntry);

                // 실제 파일 데이터를 ZIP에 복사
                Files.copy(filePath, zos);
                zos.closeEntry();
            }

            // ✨ 이 블록이 끝나면서 zos.close()가 호출되어 완벽한 ZIP 포맷 파일이 완성됩니다.
        }

        // ✨ [버그 수정 2] zos가 확실하게 close 완료된 '이 위치'에서 데이터를 꺼내 반환해야 안 깨집니다!
        return new ByteArrayResource(baos.toByteArray());
    }

}
