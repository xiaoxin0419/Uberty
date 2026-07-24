package com.itkongxiaoyi.service.impl;

import com.itkongxiaoyi.entity.NcbiData;
import com.itkongxiaoyi.mapper.NcbiDataMapper;
import com.itkongxiaoyi.service.NcbiDataService;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Service
public class NcbiDataServiceImpl implements NcbiDataService {

    private static final int BATCH_SIZE = 500;

    @Autowired
    private NcbiDataMapper ncbiDataMapper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int importNcbiData(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("上传的Excel文件不能为空");
        }

        List<NcbiData> batch = new ArrayList<>(BATCH_SIZE);
        int importedCount = 0;

        try (InputStream inputStream = file.getInputStream();
             Workbook workbook = WorkbookFactory.create(inputStream)) {
            if (workbook.getNumberOfSheets() == 0) {
                return 0;
            }

            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();

            // 第0行是表头，从第1行开始读取。A列下标为0，C列下标为2。
            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null) {
                    continue;
                }

                String assemblyAccession =
                        formatter.formatCellValue(row.getCell(0), evaluator).trim();
                String strainDepositNumber =
                        formatter.formatCellValue(row.getCell(2), evaluator).trim();

                // 登录号为空的行没有导入意义，直接跳过；菌种保藏编号允许为空。
                if (assemblyAccession.isEmpty()) {
                    continue;
                }

                NcbiData ncbiData = new NcbiData();
                ncbiData.setAssemblyAccession(assemblyAccession);
                ncbiData.setStrainDepositNumber(
                        strainDepositNumber.isEmpty() ? null : strainDepositNumber);
                batch.add(ncbiData);

                if (batch.size() == BATCH_SIZE) {
                    importedCount += ncbiDataMapper.batchInsert(batch);
                    batch.clear();
                }
            }

            if (!batch.isEmpty()) {
                importedCount += ncbiDataMapper.batchInsert(batch);
            }
            return importedCount;
        } catch (IOException e) {
            throw new RuntimeException("导入文件解析失败，请确认文件是有效的Excel文件", e);
        }
    }
}
