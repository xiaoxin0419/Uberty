package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.MicrobialStrainPro;
import com.itkongxiaoyi.mapper.MicrobialStrainProMapper;
import com.itkongxiaoyi.service.MicrobialStrainProService;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class MicrobialStrainProServiceImpl implements MicrobialStrainProService {
    private static final int COLUMN_COUNT = 28;
    private static final int BATCH_SIZE = 500;
    private static final String[] HEADERS = {
            "菌株编号", "菌株名称", "DSM编号", "其他库菌株编号", "模式菌株",
            "域", "门", "纲", "目", "科", "属", "种", "完整科学名称",
            "最佳pH最小值", "最佳pH最大值", "生长pH最小值", "生长pH最大值", "pH类型",
            "最佳盐度最小值(%)", "最佳盐度最大值(%)", "生长盐度最小值(%)", "生长盐度最大值(%)",
            "一级来源", "二级来源", "三级来源", "INSDC登录号", "INSDC链接", "基因组组装水平"
    };

    @Autowired
    private MicrobialStrainProMapper microbialStrainProMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int importExcel(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择要导入的 Excel 文件");
        }

        DataFormatter formatter = new DataFormatter();
        int imported = 0;
        List<MicrobialStrainPro> batch = new ArrayList<>(BATCH_SIZE);
        try (InputStream input = file.getInputStream(); Workbook workbook = WorkbookFactory.create(input)) {
            Sheet sheet = workbook.getSheetAt(0);
            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null || isEmpty(row, formatter)) {
                    continue;
                }
                batch.add(readRow(row, formatter));
                if (batch.size() == BATCH_SIZE) {
                    imported += microbialStrainProMapper.batchInsert(batch);
                    batch.clear();
                }
            }
            if (!batch.isEmpty()) {
                imported += microbialStrainProMapper.batchInsert(batch);
            }
            return imported;
        } catch (IOException e) {
            throw new RuntimeException("导入文件解析失败，请确认文件是有效的 Excel 文件", e);
        }
    }

    @Override
    public void exportExcel(HttpServletResponse response) {
        List<MicrobialStrainPro> strains = microbialStrainProMapper.findAll();
        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("菌株信息");
            CellStyle headerStyle = createHeaderStyle(workbook);
            Row header = sheet.createRow(0);
            for (int i = 0; i < HEADERS.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(HEADERS[i]);
                cell.setCellStyle(headerStyle);
            }

            for (int i = 0; i < strains.size(); i++) {
                writeRow(sheet.createRow(i + 1), strains.get(i));
            }
            for (int i = 0; i < HEADERS.length; i++) {
                sheet.autoSizeColumn(i);
            }

            String fileName = URLEncoder.encode("菌株信息导出.xlsx", StandardCharsets.UTF_8);
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + fileName);
            try (OutputStream output = response.getOutputStream()) {
                workbook.write(output);
            }
        } catch (IOException e) {
            throw new RuntimeException("导出 Excel 失败", e);
        }
    }

    private MicrobialStrainPro readRow(Row row, DataFormatter formatter) {
        MicrobialStrainPro strain = new MicrobialStrainPro();
        strain.setNumber(text(row, 0, formatter));
        strain.setScientificName(text(row, 1, formatter));
        strain.setDsmNumber(integer(row, 2, formatter));
        strain.setStrainNumber(text(row, 3, formatter));
        strain.setTypeStrain(integer(row, 4, formatter));
        strain.setDomain(text(row, 5, formatter));
        strain.setPhylum(text(row, 6, formatter));
        strain.setClassField(text(row, 7, formatter));
        strain.setOrder(text(row, 8, formatter));
        strain.setFamily(text(row, 9, formatter));
        strain.setGenus(text(row, 10, formatter));
        strain.setSpecies(text(row, 11, formatter));
        strain.setFullScientificName(text(row, 12, formatter));
        strain.setPhOptimumMin(decimal(row, 13, formatter));
        strain.setPhOptimumMax(decimal(row, 14, formatter));
        strain.setPhGrowthMin(decimal(row, 15, formatter));
        strain.setPhGrowthMax(decimal(row, 16, formatter));
        strain.setPhRangeType(text(row, 17, formatter));
        strain.setSaltOptimumMin(decimal(row, 18, formatter));
        strain.setSaltOptimumMax(decimal(row, 19, formatter));
        strain.setSaltGrowthMin(decimal(row, 20, formatter));
        strain.setSaltGrowthMax(decimal(row, 21, formatter));
        strain.setIsolationSourceLevel1(text(row, 22, formatter));
        strain.setIsolationSourceLevel2(text(row, 23, formatter));
        strain.setIsolationSourceLevel3(text(row, 24, formatter));
        strain.setGenomeSequencesInsdcAccession(text(row, 25, formatter));
        strain.setInsdcAccessionLink(text(row, 26, formatter));
        strain.setGenomeSequencesAssemblyLevel(text(row, 27, formatter));
        return strain;
    }

    private void writeRow(Row row, MicrobialStrainPro strain) {
        Object[] values = {
                strain.getNumber(), strain.getScientificName(), strain.getDsmNumber(),
                strain.getStrainNumber(), strain.getTypeStrain(), strain.getDomain(),
                strain.getPhylum(), strain.getClassField(), strain.getOrder(), strain.getFamily(),
                strain.getGenus(), strain.getSpecies(), strain.getFullScientificName(),
                strain.getPhOptimumMin(), strain.getPhOptimumMax(), strain.getPhGrowthMin(),
                strain.getPhGrowthMax(), strain.getPhRangeType(), strain.getSaltOptimumMin(),
                strain.getSaltOptimumMax(), strain.getSaltGrowthMin(), strain.getSaltGrowthMax(),
                strain.getIsolationSourceLevel1(), strain.getIsolationSourceLevel2(),
                strain.getIsolationSourceLevel3(), strain.getGenomeSequencesInsdcAccession(),
                strain.getInsdcAccessionLink(), strain.getGenomeSequencesAssemblyLevel()
        };
        for (int i = 0; i < values.length; i++) {
            Cell cell = row.createCell(i);
            Object value = values[i];
            if (value instanceof Number number) {
                cell.setCellValue(number.doubleValue());
            } else if (value != null) {
                cell.setCellValue(value.toString());
            }
        }
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private boolean isEmpty(Row row, DataFormatter formatter) {
        for (int i = 0; i < COLUMN_COUNT; i++) {
            if (!formatter.formatCellValue(row.getCell(i)).trim().isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private String text(Row row, int index, DataFormatter formatter) {
        String value = formatter.formatCellValue(row.getCell(index)).trim();
        return value.isEmpty() ? null : value;
    }

    private Integer integer(Row row, int index, DataFormatter formatter) {
        String value = text(row, index, formatter);
        return value == null ? null : new BigDecimal(value).intValueExact();
    }

    private BigDecimal decimal(Row row, int index, DataFormatter formatter) {
        String value = text(row, index, formatter);
        return value == null ? null : new BigDecimal(value);
    }
}
