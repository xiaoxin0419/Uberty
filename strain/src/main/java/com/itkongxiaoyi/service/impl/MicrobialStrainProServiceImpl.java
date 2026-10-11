package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.MicrobialStrainPro;
import com.itkongxiaoyi.entity.StrainQueryParam;
import com.itkongxiaoyi.mapper.StrainMapper;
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
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class MicrobialStrainProServiceImpl implements MicrobialStrainProService {
    /**
     * Import/export workbook layout. The internal number, database id and DSM number
     * are intentionally not workbook columns.
     */
    private static final int COLUMN_COUNT = 28;
    private static final int BATCH_SIZE = 500;
    private static final Pattern DSM_NUMBER_PATTERN =
            Pattern.compile("(?i)(?:^|[\\s,;])DSM\\s*[-:]?\\s*(\\d+)");

    private static final String[] HEADERS = {
            "菌株名称", "其它数据库菌株编号",
            "域", "门", "纲", "目", "科", "属", "种",
            "最佳pH最小值", "最佳pH最大值", "生长pH最小值", "生长pH最大值",
            "最佳盐度最小值(%)", "最佳盐度最大值(%)",
            "生长盐度最小值(%)", "生长盐度最大值(%)",
            "IAA (μg/mL)", "解磷 (μg/mL)", "固氮 (μmol C2H4 / h / mg protein)",
            "EPS (mg/L)", "ACC (μmol α-KB / h / mg protein)",
            "一级来源", "二级来源", "三级来源",
            "INSDC登录号", "INSDC链接", "基因组组装水平"
    };

    @Autowired
    private MicrobialStrainProMapper microbialStrainProMapper;
    @Autowired
    private StrainMapper strainMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int importExcel(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择要导入的 Excel 文件");
        }

        DataFormatter formatter = new DataFormatter();
        int imported = 0;
        int nextNumber = microbialStrainProMapper.findMaxNumericNumber() + 1;
        List<MicrobialStrainPro> batch = new ArrayList<>(BATCH_SIZE);

        try (InputStream input = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(input)) {
            Sheet sheet = workbook.getSheetAt(0);
            validateTemplate(sheet.getRow(0), formatter);

            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null || isEmpty(row, formatter)) {
                    continue;
                }

                MicrobialStrainPro strain = readRow(row, formatter);
                strain.setNumber(String.valueOf(nextNumber++));
                strain.setDsmNumber(extractDsmNumber(
                        strain.getScientificName(),
                        strain.getStrainNumber()
                ));
                batch.add(strain);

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
            throw new RuntimeException(
                    "导入文件解析失败，请确认文件是有效的 Excel 文件",
                    e
            );
        } catch (NumberFormatException | ArithmeticException e) {
            throw new IllegalArgumentException(
                    "Excel 中存在格式错误的数值，请检查 pH、盐度及 PGPR 功能列",
                    e
            );
        }
    }

    @Override
    public void exportExcel(HttpServletResponse response, StrainQueryParam param) {
        // Reuse the search WHERE clauses, without starting PageHelper pagination.
        List<MicrobialStrainPro> strains = strainMapper.list(param);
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

            String fileName = URLEncoder.encode("Uberty菌株信息.xlsx", StandardCharsets.UTF_8);
            response.setContentType(
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            );
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setHeader(
                    "Content-Disposition",
                    "attachment; filename*=UTF-8''" + fileName
            );
            try (OutputStream output = response.getOutputStream()) {
                workbook.write(output);
            }
        } catch (IOException e) {
            throw new RuntimeException("导出 Excel 失败", e);
        }
    }

    private void validateTemplate(Row header, DataFormatter formatter) {
        if (header == null) {
            throw new IllegalArgumentException("Excel 缺少表头");
        }
        String firstHeader = formatter.formatCellValue(header.getCell(0)).trim();
        if (!firstHeader.contains("菌株") && !firstHeader.toLowerCase().contains("strain")) {
            throw new IllegalArgumentException(
                    "Excel 模板不匹配：A 列必须从“菌株名称”开始，不需要 number 列"
            );
        }
    }

    private MicrobialStrainPro readRow(Row row, DataFormatter formatter) {
        MicrobialStrainPro strain = new MicrobialStrainPro();
        strain.setScientificName(text(row, 0, formatter));
        strain.setStrainNumber(text(row, 1, formatter));
        strain.setDomain(text(row, 2, formatter));
        strain.setPhylum(text(row, 3, formatter));
        strain.setClassField(text(row, 4, formatter));
        strain.setOrder(text(row, 5, formatter));
        strain.setFamily(text(row, 6, formatter));
        strain.setGenus(text(row, 7, formatter));
        strain.setSpecies(text(row, 8, formatter));
        strain.setFullScientificName(strain.getSpecies());
        strain.setPhOptimumMin(decimal(row, 9, formatter));
        strain.setPhOptimumMax(decimal(row, 10, formatter));
        strain.setPhGrowthMin(decimal(row, 11, formatter));
        strain.setPhGrowthMax(decimal(row, 12, formatter));
        strain.setSaltOptimumMin(decimal(row, 13, formatter));
        strain.setSaltOptimumMax(decimal(row, 14, formatter));
        strain.setSaltGrowthMin(decimal(row, 15, formatter));
        strain.setSaltGrowthMax(decimal(row, 16, formatter));
        strain.setIaaProduction(decimal(row, 17, formatter));
        strain.setPhosphateSolubilization(decimal(row, 18, formatter));
        strain.setNitrogenFixation(decimal(row, 19, formatter));
        strain.setEpsProduction(decimal(row, 20, formatter));
        strain.setAccDeaminase(decimal(row, 21, formatter));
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
                strain.getScientificName(), strain.getStrainNumber(),
                strain.getDomain(), strain.getPhylum(), strain.getClassField(),
                strain.getOrder(), strain.getFamily(), strain.getGenus(),
                strain.getSpecies(),
                strain.getPhOptimumMin(), strain.getPhOptimumMax(),
                strain.getPhGrowthMin(), strain.getPhGrowthMax(),
                strain.getSaltOptimumMin(), strain.getSaltOptimumMax(),
                strain.getSaltGrowthMin(), strain.getSaltGrowthMax(),
                strain.getIaaProduction(),
                strain.getPhosphateSolubilization(), strain.getNitrogenFixation(),
                strain.getEpsProduction(), strain.getAccDeaminase(),
                strain.getIsolationSourceLevel1(), strain.getIsolationSourceLevel2(),
                strain.getIsolationSourceLevel3(),
                strain.getGenomeSequencesInsdcAccession(),
                strain.getInsdcAccessionLink(),
                strain.getGenomeSequencesAssemblyLevel()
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

    private Integer extractDsmNumber(String... candidates) {
        for (String candidate : candidates) {
            if (candidate == null) {
                continue;
            }
            Matcher matcher = DSM_NUMBER_PATTERN.matcher(candidate);
            if (matcher.find()) {
                return Integer.valueOf(matcher.group(1));
            }
        }
        return null;
    }

    private CellStyle createHeaderStyle(Workbook workbook) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.RED.getIndex());
        style.setFont(font);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private boolean isEmpty(Row row, DataFormatter formatter) {
        for (int i = 0; i < COLUMN_COUNT; i++) {
            if (text(row, i, formatter) != null) {
                return false;
            }
        }
        return true;
    }

    private String text(Row row, int index, DataFormatter formatter) {
        String value = formatter.formatCellValue(row.getCell(index)).trim();
        if (value.isEmpty()
                || value.equalsIgnoreCase("null")
                || value.equalsIgnoreCase("n/a")
                || value.equalsIgnoreCase("na")
                || value.equals("-")
                || value.equals("--")) {
            return null;
        }
        return value;
    }

    private BigDecimal decimal(Row row, int index, DataFormatter formatter) {
        String value = text(row, index, formatter);
        if (value == null) {
            return null;
        }
        return new BigDecimal(value.replace(",", ""));
    }
}
