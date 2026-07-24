package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.BacdiveId;
import com.itkongxiaoyi.mapper.BacdiveIdMapper;
import com.itkongxiaoyi.service.BacdiveIdService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Service
public class BacdiveIdServiceImpl implements BacdiveIdService {

    @Autowired
    private BacdiveIdMapper bacdiveIdMapper;

    @Override
    public int importBacdiveIds(MultipartFile file) {
        List<BacdiveId> bacdiveIdList = new ArrayList<>();
        try (InputStream is = file.getInputStream();
             Workbook workbook = new XSSFWorkbook(is)) {
            Sheet sheet = workbook.getSheetAt(0);
            int rowCount = sheet.getPhysicalNumberOfRows();
            for (int i = 0; i < rowCount; i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                Integer bacdiveValue = getCellValueAsInt(row.getCell(0));
                if (bacdiveValue == null) continue; // 跳过空单元格
                BacdiveId bacdiveId = new BacdiveId();
                bacdiveId.setBacdiveId(bacdiveValue);
                bacdiveIdList.add(bacdiveId);
            }
            return bacdiveIdMapper.batchInsert(bacdiveIdList);
        } catch (IOException e) {
            throw new RuntimeException("导入文件解析失败", e);
        }
    }

    /**
     * 读取单元格的整数值，空单元格返回 null
     */
    private Integer getCellValueAsInt(Cell cell) {
        if (cell == null) {
            return null;
        }
        CellType cellType = cell.getCellType();
        switch (cellType) {
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return null;
                }
                return (int) cell.getNumericCellValue();
            case STRING:
                String strValue = cell.getStringCellValue().trim();
                if (strValue.isEmpty()) {
                    return null;
                }
                try {
                    return Integer.parseInt(strValue);
                } catch (NumberFormatException e) {
                    return null; // 非数字跳过
                }
            case BLANK:
                return null;
            default:
                return null;
        }
    }
}
