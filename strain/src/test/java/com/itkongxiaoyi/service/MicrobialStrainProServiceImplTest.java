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

            Row row = sheet.createRow(1);
            row.createCell(0).setCellValue("Bacillus subtilis DSM 10");
            row.createCell(1).setCellValue("DSM 10, ATCC 20");
            row.createCell(17).setCellValue(78.74);
            row.createCell(18).setCellValue(138.2);
            row.createCell(19).setCellValue(18.74);
            row.createCell(20).setCellValue(834.26);
            row.createCell(21).setCellValue(46.9);
            workbook.write(output);
            workbookBytes = output.toByteArray();
        }

        when(mapper.findMaxNumericNumber()).thenReturn(7);
        when(mapper.batchInsert(anyList())).thenReturn(1);

        int imported = service.importExcel(new MockMultipartFile(
                "file",
                "strains.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                workbookBytes
        ));

        ArgumentCaptor<List<MicrobialStrainPro>> captor = ArgumentCaptor.forClass(List.class);
        verify(mapper).batchInsert(captor.capture());
        MicrobialStrainPro strain = captor.getValue().get(0);

        assertEquals(1, imported);
        assertEquals("8", strain.getNumber());
        assertEquals(10, strain.getDsmNumber());
        assertEquals(new BigDecimal("78.74"), strain.getIaaProduction());
        assertEquals(new BigDecimal("138.2"), strain.getPhosphateSolubilization());
        assertEquals(new BigDecimal("18.74"), strain.getNitrogenFixation());
        assertEquals(new BigDecimal("834.26"), strain.getEpsProduction());
        assertEquals(new BigDecimal("46.9"), strain.getAccDeaminase());
    }
}
