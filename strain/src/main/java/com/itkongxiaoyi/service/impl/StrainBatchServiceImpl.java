package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.MicrobialStrainMax;
import com.itkongxiaoyi.mapper.StrainBatchMapper;
import com.itkongxiaoyi.service.StrainBatchService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
public class StrainBatchServiceImpl implements StrainBatchService {
    @Autowired
    private StrainBatchMapper strainBatchMapper;
    @Override
    public int importStrains(MultipartFile file) {
        List<MicrobialStrainMax> strainList = new ArrayList<>();
        try (InputStream is = file.getInputStream();
             Workbook workbook = new XSSFWorkbook(is)) {
            Sheet sheet = workbook.getSheetAt(0);
            int rowCount = sheet.getPhysicalNumberOfRows();
            for (int i = 1; i < rowCount; i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                MicrobialStrainMax strain = new MicrobialStrainMax();
                // 按照SQL表结构的字段顺序映射Excel列
                // 自动生成本库的菌株序列号
                String newNumber = "UBERTY-" + System.currentTimeMillis() + i; // 格式：UBERTY-时间戳-索引，确保不重复
                strain.setNumber(newNumber); // 自己本库存的菌株编号
                strain.setScientificName(getCellValueAsString(row.getCell(0))); // 菌株名称
                strain.setStrainNumber(getCellValueAsString(row.getCell(1))); // 其他重要库中的菌株编号
                strain.setTypeStrain(getCellValueAsInt(row.getCell(2))); // 是否为模式菌株
                strain.setDomain(getCellValueAsString(row.getCell(3))); // 域
                strain.setPhylum(getCellValueAsString(row.getCell(4))); // 门
                strain.setClassField(getCellValueAsString(row.getCell(5))); // 纲
                strain.setOrder(getCellValueAsString(row.getCell(6))); // 目
                strain.setFamily(getCellValueAsString(row.getCell(7))); // 科
                strain.setGenus(getCellValueAsString(row.getCell(8))); // 属
                strain.setSpecies(getCellValueAsString(row.getCell(9))); // 种
                strain.setFullScientificName(getCellValueAsString(row.getCell(10))); // 完整科学名称
                strain.setGramStain(getCellValueAsString(row.getCell(11))); // 革兰氏染色
                strain.setCellLengthMin(getCellValueAsDouble(row.getCell(12))); // 细胞长度最小值
                strain.setCellLengthMax(getCellValueAsDouble(row.getCell(13))); // 细胞长度最大值
                strain.setCellWidthMin(getCellValueAsDouble(row.getCell(14))); // 细胞宽度最小值
                strain.setCellWidthMax(getCellValueAsDouble(row.getCell(15))); // 细胞宽度最大值
                strain.setCellShape(getCellValueAsString(row.getCell(16))); // 细胞形状
                strain.setMotility(getCellValueAsInt(row.getCell(17))); // 运动能力
                strain.setMotilityConfidence(getCellValueAsDouble(row.getCell(18))); // 运动性置信度
                strain.setFlagellumArrangement(getCellValueAsString(row.getCell(19))); // 鞭毛排列方式
                strain.setColonySizeMin(getCellValueAsDouble(row.getCell(20))); // 菌落大小最小值
                strain.setColonySizeMax(getCellValueAsDouble(row.getCell(21))); // 菌落大小最大值
                strain.setColonyColor(getCellValueAsString(row.getCell(22))); // 菌落颜色
                strain.setColonyShape(getCellValueAsString(row.getCell(23))); // 菌落形状
                strain.setIncubationPeriod(getCellValueAsString(row.getCell(24))); // 培养时间
                strain.setMediumName(getCellValueAsString(row.getCell(25))); // 培养基全称
                strain.setMediumGrowth(getCellValueAsInt(row.getCell(26))); // 在该培养基上能否生长
                strain.setTempGrowth(getCellValueAsString(row.getCell(27))); // 生长状况
                strain.setTempOptimumMin(getCellValueAsDouble(row.getCell(28))); // 最佳生长温度最小值
                strain.setTempOptimumMax(getCellValueAsDouble(row.getCell(29))); // 最佳生长温度最大值
                strain.setTempGrowthMin(getCellValueAsDouble(row.getCell(30))); // 生长温度范围最小值
                strain.setTempGrowthMax(getCellValueAsDouble(row.getCell(31))); // 生长温度范围最大值
                strain.setPhAbility(getCellValueAsString(row.getCell(32))); // ph耐受能力
                strain.setPhOptimumMin(getCellValueAsDouble(row.getCell(33))); // 最佳pH最小值
                strain.setPhOptimumMax(getCellValueAsDouble(row.getCell(34))); // 最佳pH最大值
                strain.setPhGrowthMin(getCellValueAsDouble(row.getCell(35))); // 生长pH范围最小值
                strain.setPhGrowthMax(getCellValueAsDouble(row.getCell(36))); // 生长pH范围最大值
                strain.setPhRangeType(getCellValueAsString(row.getCell(37))); // pH耐受类型
                strain.setOxygenTolerance(getCellValueAsString(row.getCell(38))); // 氧耐受性
                strain.setOxygenToleranceConfidence(getCellValueAsDouble(row.getCell(39))); // 氧耐受性置信度
                strain.setSporeFormation(getCellValueAsInt(row.getCell(40))); // 是否形成芽孢
                strain.setSporeFormationConfidence(getCellValueAsDouble(row.getCell(41))); // 孢子是否形成置信度
                strain.setSaltType(getCellValueAsString(row.getCell(42))); // 盐类型
                strain.setSaltGrowth(getCellValueAsString(row.getCell(43))); // 盐耐受生长性
                strain.setSaltOptimumMin(getCellValueAsDouble(row.getCell(44))); // 最佳盐度最小值
                strain.setSaltOptimumMax(getCellValueAsDouble(row.getCell(45))); // 最佳盐度最大值
                strain.setSaltGrowthMin(getCellValueAsDouble(row.getCell(46))); // 生长盐度范围最小值
                strain.setSaltGrowthMax(getCellValueAsDouble(row.getCell(47))); // 生长盐度范围最大值
                strain.setIsolationSourceLevel1(getCellValueAsString(row.getCell(48))); // 一级分类来源
                strain.setIsolationSourceLevel2(getCellValueAsString(row.getCell(49))); // 二级分类来源
                strain.setIsolationSourceLevel3(getCellValueAsString(row.getCell(50))); // 三级分类来源
                strain.setSampleType(getCellValueAsString(row.getCell(51))); // 样品类型
                strain.setSamplingDate(getCellValueAsDate(row.getCell(52))); // 采样日期
                strain.setGeographicLocation(getCellValueAsString(row.getCell(53))); // 地理位置
                strain.setCountry(getCellValueAsString(row.getCell(54))); // 国家
                strain.setCountryIso3Code(getCellValueAsString(row.getCell(55))); // 国家 ISO 3 代码
                strain.setContinent(getCellValueAsString(row.getCell(56))); // 大陆
                strain.setLatitude(getCellValueAsDouble(row.getCell(57))); // 纬度
                strain.setLongitude(getCellValueAsDouble(row.getCell(58))); // 经度
                strain.setEnrichmentCulture(getCellValueAsString(row.getCell(59))); // 富集培养基
                strain.setEnrichmentCultureTemperature(getCellValueAsString(row.getCell(60))); // 富集培养温度
                strain.setIsolationProcedure(getCellValueAsString(row.getCell(61))); // 分离流程
                strain.setGenomeSequencesDescription(getCellValueAsString(row.getCell(62))); // 基因组序列描述
                strain.setGenomeSequencesAssemblyLevel(getCellValueAsString(row.getCell(63))); // 基因组组装水平
                strain.setGenomeSequencesInsdcAccession(getCellValueAsString(row.getCell(64))); // INSDC登录号
                strain.setInsdcAccessionLink(getCellValueAsString(row.getCell(65))); // INSDC登录号链接
                strain.setGenomeSequencesBvBrcAccession(getCellValueAsString(row.getCell(66))); // BV-BRC数据库登录号
                strain.setBvBrcAccessionLink(getCellValueAsString(row.getCell(67))); // BV-BRC登录号链接
                strain.setGenomeSequencesImgAccession(getCellValueAsString(row.getCell(68))); // IMG数据库登录号
                strain.setImgAccessionLink(getCellValueAsString(row.getCell(69))); // IMG登录号链接
                strain.setGenomeSequencesNcbiTaxId(getCellValueAsString(row.getCell(70))); // NCBI分类学ID
                strain.setNcbiTaxLinkGenome(getCellValueAsString(row.getCell(71))); // NCBI分类学链接
                strain.setSequencesDescription16s(getCellValueAsString(row.getCell(72))); // 16S rRNA序列描述
                strain.setSequencesAccession16s(getCellValueAsString(row.getCell(73))); // 16S序列登录号
                strain.setSequencesLength16s(getCellValueAsInt(row.getCell(74))); // 16S序列长度
                strain.setSequencesDatabase16s(getCellValueAsString(row.getCell(75))); // 16S序列数据库链接
                strain.setSequencesNcbiTaxId16s(getCellValueAsString(row.getCell(76))); // 16S序列对应的NCBI分类学ID
                strain.setNcbiTaxLink16s(getCellValueAsString(row.getCell(77))); // NCBI分类学链接
                strain.setGcContent(getCellValueAsDouble(row.getCell(78))); // GC含量
                strain.setGcContentMethod(getCellValueAsString(row.getCell(79))); // GC含量测定方法
                
                strainList.add(strain);
            }
            return strainBatchMapper.batchInsert(strainList);
        } catch (IOException e) {
            throw new RuntimeException("导入文件解析失败", e);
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

    private int getCellValueAsInt(Cell cell) {
        if (cell == null) {
            return 0; // 空单元格返回默认值0，可根据需求修改
        }

        CellType cellType = cell.getCellType();
        switch (cellType) {
            case NUMERIC:
                // 处理数值类型
                if (DateUtil.isCellDateFormatted(cell)) {
                    throw new IllegalArgumentException("日期格式的单元格无法转换为整数");
                }
                double numericValue = cell.getNumericCellValue();
                int intValue = (int) numericValue;

                // 检查是否有小数部分丢失（例如1.5会被截断为1）
                if (Math.abs(numericValue - intValue) > 0.000001) {
                    throw new IllegalArgumentException("小数部分被截断：" + numericValue);
                }
                return intValue;

            case STRING:
                // 处理字符串类型
                String strValue = cell.getStringCellValue().trim();
                if (strValue.isEmpty()) {
                    return 0; // 空字符串返回默认值0
                }
                try {
                    return Integer.parseInt(strValue);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("无法将字符串转换为整数：" + strValue, e);
                }

            case BOOLEAN:
                // 处理布尔类型（true→1，false→0）
                return cell.getBooleanCellValue() ? 1 : 0;


            default:
                return 0; // 其他类型返回默认值0
        }

    }



    private Date getCellValueAsDate(Cell cell) {
        if (cell == null) {
            return null; // 空单元格返回null
        }

        CellType cellType = cell.getCellType();
        switch (cellType) {
            case NUMERIC:
                // 处理数值类型（Excel中的日期存储为数值）
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue();
                }
                return null;

            case STRING:
                // 处理字符串类型的日期
                String strValue = cell.getStringCellValue().trim();
                if (strValue.isEmpty()) {
                    return null; // 空字符串返回null
                }
                // 尝试解析常见的日期格式
                try {
                    // 支持 yyyy/MM/dd 格式
                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd");
                    return sdf.parse(strValue);
                } catch (ParseException e) {
                    try {
                        // 支持 yyyy-MM-dd 格式
                        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                        return sdf.parse(strValue);
                    } catch (ParseException ex) {
                        try {
                            // 支持 yyyy-MM 格式
                            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM");
                            return sdf.parse(strValue);
                        } catch (ParseException ex2) {
                            try {
                                // 支持 yyyy/MM 格式
                                SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM");
                                return sdf.parse(strValue);
                            } catch (ParseException ex3) {
                                try {
                                    // 支持 yyyy 格式
                                    SimpleDateFormat sdf = new SimpleDateFormat("yyyy");
                                    return sdf.parse(strValue);
                                } catch (ParseException ex4) {
                                    throw new IllegalArgumentException("无法将字符串转换为日期：" + strValue, ex4);
                                }
                            }
                        }
                    }
                }

            default:
                return null; // 其他类型返回null
        }

    }

    private Double getCellValueAsDouble(Cell cell) {
        if (cell == null) {
            return null; // 空单元格返回null，可根据需求修改
        }

        CellType cellType = cell.getCellType();
        switch (cellType) {
            case NUMERIC:
                // 处理数值类型
                if (DateUtil.isCellDateFormatted(cell)) {
                    throw new IllegalArgumentException("日期格式的单元格无法转换为浮点数");
                }
                return cell.getNumericCellValue();

            case STRING:
                // 处理字符串类型
                String strValue = cell.getStringCellValue().trim();
                if (strValue.isEmpty()) {
                    return null; // 空字符串返回null
                }
                try {
                    return Double.parseDouble(strValue);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("无法将字符串转换为浮点数：" + strValue, e);
                }

            default:
                return null; // 其他类型返回null
        }
    }
}
