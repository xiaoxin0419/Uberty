package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.Text;
import com.itkongxiaoyi.mapper.TextMapper;
import com.itkongxiaoyi.service.TextService;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
public class TextServiceImpl implements TextService {

    @Autowired
    private TextMapper textMapper;

    private static final String[] HEADERS = {
            "菌株编号", "菌株名称", "DSM编号", "其他库菌株编号", "模式菌株",
            "域", "门", "纲", "目", "科", "属", "种",
            "完整科学名称", "最佳pH最小值", "最佳pH最大值", "生长pH最小值", "生长pH最大值",
            "pH类型", "最佳盐度最小值(%)", "最佳盐度最大值(%)", "生长盐度最小值(%)", "生长盐度最大值(%)",
            "一级来源", "二级来源", "三级来源",
            "INSDC登录号", "INSDC链接", "基因组组装水平"
    };

    @Override
    public void exportExcel(HttpServletResponse response) {
        List<Text> list = textMapper.findAll();

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("菌株信息");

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

            // 表头行
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < HEADERS.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(HEADERS[i]);
                cell.setCellStyle(headerStyle);
            }

            // 数据行
            for (int i = 0; i < list.size(); i++) {
                Row row = sheet.createRow(i + 1);
                Text t = list.get(i);
                int col = 0;
                setCellValue(row, col++, t.getNumber());
                setCellValue(row, col++, t.getScientificName());
                setCellValue(row, col++, t.getDsmNumber());
                setCellValue(row, col++, t.getStrainNumber());
                setCellValue(row, col++, t.getTypeStrain());
                setCellValue(row, col++, t.getDomain());
                setCellValue(row, col++, t.getPhylum());
                setCellValue(row, col++, t.getClassField());
                setCellValue(row, col++, t.getOrder());
                setCellValue(row, col++, t.getFamily());
                setCellValue(row, col++, t.getGenus());
                setCellValue(row, col++, t.getSpecies());
                setCellValue(row, col++, t.getFullScientificName());
                setCellValue(row, col++, t.getPhOptimumMin());
                setCellValue(row, col++, t.getPhOptimumMax());
                setCellValue(row, col++, t.getPhGrowthMin());
                setCellValue(row, col++, t.getPhGrowthMax());
                setCellValue(row, col++, t.getPhRangeType());
                setCellValue(row, col++, t.getSaltOptimumMin());
                setCellValue(row, col++, t.getSaltOptimumMax());
                setCellValue(row, col++, t.getSaltGrowthMin());
                setCellValue(row, col++, t.getSaltGrowthMax());
                setCellValue(row, col++, t.getIsolationSourceLevel1());
                setCellValue(row, col++, t.getIsolationSourceLevel2());
                setCellValue(row, col++, t.getIsolationSourceLevel3());
                setCellValue(row, col++, t.getGenomeSequencesInsdcAccession());
                setCellValue(row, col++, t.getInsdcAccessionLink());
                setCellValue(row, col++, t.getGenomeSequencesAssemblyLevel());
            }

            // 自动列宽
            for (int i = 0; i < HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
            }

            // 响应头
            String fileName = URLEncoder.encode("菌株信息导出.xlsx", StandardCharsets.UTF_8);
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding("UTF-8");
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + fileName);

            try (OutputStream os = response.getOutputStream()) {
                workbook.write(os);
                os.flush();
            }
        } catch (IOException e) {
            throw new RuntimeException("导出Excel失败", e);
        }
    }

    private void setCellValue(Row row, int col, String value) {
        Cell cell = row.createCell(col);
        if (value != null) {
            cell.setCellValue(value);
        }
    }

    private void setCellValue(Row row, int col, Integer value) {
        Cell cell = row.createCell(col);
        if (value != null) {
            cell.setCellValue(value);
        }
    }

    private void setCellValue(Row row, int col, java.math.BigDecimal value) {
        Cell cell = row.createCell(col);
        if (value != null) {
            cell.setCellValue(value.doubleValue());
        }
    }
}
