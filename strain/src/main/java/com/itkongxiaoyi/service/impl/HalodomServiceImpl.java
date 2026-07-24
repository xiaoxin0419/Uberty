package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.Halodom;
import com.itkongxiaoyi.mapper.HalodomMapper;
import com.itkongxiaoyi.service.HalodomService;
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
public class HalodomServiceImpl implements HalodomService {

    @Autowired
    private HalodomMapper halodomMapper;

    @Override
    public int importSpecies(MultipartFile file) {
        List<Halodom> halodomList = new ArrayList<>();
        try (InputStream is = file.getInputStream();
             Workbook workbook = new XSSFWorkbook(is)) {
            Sheet sheet = workbook.getSheetAt(0);
            int rowCount = sheet.getPhysicalNumberOfRows();
            for (int i = 1; i < rowCount; i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                String speciesValue = getCellValueAsString(row.getCell(2));
                if (speciesValue == null || speciesValue.isEmpty()) continue;
                speciesValue = speciesValue.replace('\u00A0', ' ').replaceAll("\\s+", " ").trim();
                Halodom halodom = new Halodom();
                halodom.setSpecies(speciesValue);
                halodomList.add(halodom);
            }
            return halodomMapper.batchInsert(halodomList);
        } catch (IOException e) {
            throw new RuntimeException("导入文件解析失败", e);
        }
    }

    @Override
    public void exportExcel(HttpServletResponse response, String type) {
        List<Halodom> list;
        String fileName;
        switch (type) {
            case "1":
                list = halodomMapper.findByIsYes(1);
                fileName = "已确认菌株.xlsx";
                break;
            case "0":
                list = halodomMapper.findByIsYes(0);
                fileName = "未确认菌株.xlsx";
                break;
            default:
                list = halodomMapper.findAll();
                fileName = "全部菌株.xlsx";
                break;
        }

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Halodom");

            // 表头样式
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

            // 表头
            Row headerRow = sheet.createRow(0);
            String[] headers = {"ID", "种名", "是否存在(1是/0否)"};
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // 数据行
            for (int i = 0; i < list.size(); i++) {
                Row row = sheet.createRow(i + 1);
                Halodom h = list.get(i);
                Cell cell0 = row.createCell(0);
                cell0.setCellValue(h.getId() != null ? h.getId() : 0);
                Cell cell1 = row.createCell(1);
                cell1.setCellValue(h.getSpecies() != null ? h.getSpecies() : "");
                Cell cell2 = row.createCell(2);
                if (h.getIsYes() != null) {
                    cell2.setCellValue(h.getIsYes());
                }
            }

            // 自动列宽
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
        if (cell == null) return null;
        CellType cellType = cell.getCellType();
        switch (cellType) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toString();
                } else {
                    return String.valueOf((int) cell.getNumericCellValue());
                }
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case BLANK:
                return null;
            default:
                return null;
        }
    }
}
