package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.StrainInfo;
import com.itkongxiaoyi.mapper.StrainInfoMapper;
import com.itkongxiaoyi.service.StrainInfoService;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class StrainInfoServiceImpl implements StrainInfoService {

    @Autowired
    private StrainInfoMapper strainInfoMapper;

    @Override
    public int importStrainInfo(MultipartFile file) {
        List<StrainInfo> list = new ArrayList<>();
        try (InputStream is = file.getInputStream();
             Workbook workbook = new XSSFWorkbook(is)) {
            Sheet sheet = workbook.getSheetAt(0);
            int rowCount = sheet.getPhysicalNumberOfRows();
            for (int i = 1; i < rowCount; i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                String designation = getCellValueAsString(row.getCell(1));
                if (designation == null || designation.trim().isEmpty()) continue;
                StrainInfo strainInfo = new StrainInfo();
                strainInfo.setDesignation(designation.trim());
                list.add(strainInfo);
            }
            if (list.isEmpty()) {
                return 0;
            }
            return strainInfoMapper.batchInsert(list);
        } catch (IOException e) {
            throw new RuntimeException("导入文件解析失败", e);
        }
    }

    @Override
    public void exportExcel(HttpServletResponse response, String type) {
        List<StrainInfo> list;
        String fileName;
        switch (type) {
            case "1":
                list = strainInfoMapper.findByIsYes(1);
                fileName = "已查到菌株.xlsx";
                break;
            case "0":
                list = strainInfoMapper.findByIsYes(0);
                fileName = "未查到菌株.xlsx";
                break;
            default:
                list = strainInfoMapper.findAll();
                fileName = "全部菌株编号.xlsx";
                break;
        }

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("StrainInfo");

            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);

            Row headerRow = sheet.createRow(0);
            String[] headers = {"ID", "菌株编号", "是否查到(1是/0否)"};
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            for (int i = 0; i < list.size(); i++) {
                Row row = sheet.createRow(i + 1);
                StrainInfo s = list.get(i);
                Cell cell0 = row.createCell(0);
                cell0.setCellValue(s.getId() != null ? s.getId() : 0);
                Cell cell1 = row.createCell(1);
                cell1.setCellValue(s.getDesignation() != null ? s.getDesignation() : "");
                Cell cell2 = row.createCell(2);
                if (s.getIsYes() != null) {
                    cell2.setCellValue(s.getIsYes());
                }
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            String encodedFileName = URLEncoder.encode(fileName, StandardCharsets.UTF_8);
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + encodedFileName);

            try (OutputStream os = response.getOutputStream()) {
                workbook.write(os);
                os.flush();
            }
        } catch (IOException e) {
            throw new RuntimeException("导出Excel失败", e);
        }
    }

    private String getCellValueAsString(Cell cell) {
        if (cell == null) return "";
        CellType cellType = cell.getCellType();
        switch (cellType) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toString();
                } else {
                    return String.valueOf((int) cell.getNumericCellValue());
                }
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                return cell.getCellFormula();
            default:
                return "";
        }
    }
}
