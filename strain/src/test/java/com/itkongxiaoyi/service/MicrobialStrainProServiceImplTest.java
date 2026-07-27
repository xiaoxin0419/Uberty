package com.itkongxiaoyi.service;

import com.itkongxiaoyi.entity.MicrobialStrainPro;
import com.itkongxiaoyi.mapper.MicrobialStrainProMapper;
import com.itkongxiaoyi.service.impl.MicrobialStrainProServiceImpl;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MicrobialStrainProServiceImplTest {
    @Mock
    private MicrobialStrainProMapper mapper;

    @InjectMocks
    private MicrobialStrainProServiceImpl service;

    @Test
    void importsThirtyColumnTemplateAndGeneratesNumber() throws Exception {
        byte[] workbookBytes;
        try (XSSFWorkbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Sheet1");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("菌株名称");
            header.createCell(1).setCellValue("其它数据库菌株编号");
            header.createCell(17).setCellValue("IAA（μg/mL）");
            header.createCell(18).setCellValue("解磷（μg/mL）");
            header.createCell(19).setCellValue("固氮（μmol C₂H₄ / h / mg protein）");
            header.createCell(20).setCellValue("EPS（mg/L）");
            header.createCell(21).setCellValue("ACC（μmol α-KB / h / mg protein）");
            header.createCell(22).setCellValue("一级来源");

            Row row = sheet.createRow(1);
            row.createCell(0).setCellValue("Bacillus subtilis DSM 10");
            row.createCell(1).setCellValue("DSM 10, ATCC 20");
            row.createCell(17).setCellValue(78.74);
            row.createCell(18).setCellValue(138.2);
            row.createCell(19).setCellValue(18.74);
            row.createCell(20).setCellValue(834.26);
            row.createCell(21).setCellValue(46.9);
            row.createCell(22).setCellValue("Environmental");

            Row rowWithoutName = sheet.createRow(2);
            rowWithoutName.createCell(1).setCellValue("N/A");
            rowWithoutName.createCell(22).setCellValue("Environmental");
            workbook.write(output);
            workbookBytes = output.toByteArray();
        }

        when(mapper.findMaxNumericNumber()).thenReturn(7);
        when(mapper.batchInsert(anyList())).thenAnswer(invocation ->
                ((List<?>) invocation.getArgument(0)).size()
        );

        int imported = service.importExcel(new MockMultipartFile(
                "file",
                "strains.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                workbookBytes
        ));

        ArgumentCaptor<List<MicrobialStrainPro>> captor = ArgumentCaptor.forClass(List.class);
        verify(mapper).batchInsert(captor.capture());
        List<MicrobialStrainPro> importedStrains = captor.getValue();
        MicrobialStrainPro strain = importedStrains.get(0);
        MicrobialStrainPro strainWithoutName = importedStrains.get(1);

        assertEquals(2, imported);
        assertEquals("8", strain.getNumber());
        assertEquals(10, strain.getDsmNumber());
        assertEquals(new BigDecimal("78.74"), strain.getIaaProduction());
        assertEquals(new BigDecimal("138.2"), strain.getPhosphateSolubilization());
        assertEquals(new BigDecimal("18.74"), strain.getNitrogenFixation());
        assertEquals(new BigDecimal("834.26"), strain.getEpsProduction());
        assertEquals(new BigDecimal("46.9"), strain.getAccDeaminase());
        assertEquals("Environmental", strain.getIsolationSourceLevel1());
        assertEquals("9", strainWithoutName.getNumber());
        assertNull(strainWithoutName.getScientificName());
        assertNull(strainWithoutName.getStrainNumber());
    }
}
