package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.MicrobialStrainPro;
import com.itkongxiaoyi.mapper.MicrobialStrainProMapper;
import com.itkongxiaoyi.service.MicrobialStrainProService;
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
public class MicrobialStrainProServiceImpl implements MicrobialStrainProService {

    @Autowired
    private MicrobialStrainProMapper microbialStrainProMapper;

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
        List<MicrobialStrainPro> list = microbialStrainProMapper.findAll();

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("菌株信息");

            // 创建表头样式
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

            // 创建表头行
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < HEADERS.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(HEADERS[i]);
                cell.setCellStyle(headerStyle);
            }

            // 填充数据行
            for (int i = 0; i < list.size(); i++) {
                Row row = sheet.createRow(i + 1);
                MicrobialStrainPro strain = list.get(i);
                int col = 0;
                setCellValue(row, col++, strain.getNumber());
                setCellValue(row, col++, strain.getScientificName());
                setCellValue(row, col++, strain.getDsmNumber());
                setCellValue(row, col++, strain.getStrainNumber());
                setCellValue(row, col++, strain.getTypeStrain());
                setCellValue(row, col++, strain.getDomain());
                setCellValue(row, col++, strain.getPhylum());
                setCellValue(row, col++, strain.getClassField());
                setCellValue(row, col++, strain.getOrder());
                setCellValue(row, col++, strain.getFamily());
                setCellValue(row, col++, strain.getGenus());
                setCellValue(row, col++, strain.getSpecies());
                setCellValue(row, col++, strain.getFullScientificName());
                setCellValue(row, col++, strain.getPhOptimumMin());
                setCellValue(row, col++, strain.getPhOptimumMax());
                setCellValue(row, col++, strain.getPhGrowthMin());
                setCellValue(row, col++, strain.getPhGrowthMax());
                setCellValue(row, col++, strain.getPhRangeType());
                setCellValue(row, col++, strain.getSaltOptimumMin());
                setCellValue(row, col++, strain.getSaltOptimumMax());
                setCellValue(row, col++, strain.getSaltGrowthMin());
                setCellValue(row, col++, strain.getSaltGrowthMax());
                setCellValue(row, col++, strain.getIsolationSourceLevel1());
                setCellValue(row, col++, strain.getIsolationSourceLevel2());
                setCellValue(row, col++, strain.getIsolationSourceLevel3());
                setCellValue(row, col++, strain.getGenomeSequencesInsdcAccession());
                setCellValue(row, col++, strain.getInsdcAccessionLink());
                setCellValue(row, col++, strain.getGenomeSequencesAssemblyLevel());
            }

            // 自动调整列宽
            for (int i = 0; i < HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
            }

            // 设置响应头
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
