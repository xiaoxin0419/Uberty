package com.itkongxiaoyi.controller;

import com.itkongxiaoyi.entity.MicrobialStrainPro;
import com.itkongxiaoyi.entity.StrainQueryParam;
import com.itkongxiaoyi.mapper.StrainMapper;
import com.itkongxiaoyi.service.impl.MicrobialStrainProServiceImpl;
import com.github.pagehelper.PageHelper;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.stream.IntStream;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class StrainExportTest {
    private StrainMapper mapper;
    private MockMvc mvc;

    @BeforeEach
    void setup() {
        mapper = mock(StrainMapper.class);
        var service = new MicrobialStrainProServiceImpl();
        ReflectionTestUtils.setField(service, "strainMapper", mapper);
        var controller = new StrainBatchController();
        ReflectionTestUtils.setField(controller, "microbialStrainProService", service);
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    private MicrobialStrainPro strain(String name) {
        var strain = new MicrobialStrainPro();
        strain.setScientificName(name);
        return strain;
    }

    @Test
    void exportsOneMatchingRowAndBindsSearchCriteria() throws Exception {
        when(mapper.list(any())).thenReturn(List.of(strain("Aerococcus suis DSM 21500")));
        byte[] bytes = mvc.perform(get("/api/strain/export")
                .param("scientificName", " DSM 21500 ").param("strainId", " 1 ")
                .param("genus", " Aerococcus ").param("isolationSourceLevel1", " Soil ")
                .param("family", " "))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(header().exists("Content-Disposition"))
                .andReturn().getResponse().getContentAsByteArray();
        var query = ArgumentCaptor.forClass(StrainQueryParam.class);
        verify(mapper).list(query.capture());
        assertEquals("DSM 21500", query.getValue().getScientificName());
        assertEquals("1", query.getValue().getStrainId());
        assertEquals("Aerococcus", query.getValue().getGenus());
        assertEquals("Soil", query.getValue().getIsolationSourceLevel1());
        assertNull(query.getValue().getFamily());
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            var sheet = workbook.getSheetAt(0);
            assertEquals(2, sheet.getPhysicalNumberOfRows());
            assertEquals(28, sheet.getRow(0).getPhysicalNumberOfCells());
            assertEquals("Aerococcus suis DSM 21500", sheet.getRow(1).getCell(0).getStringCellValue());
        }
    }

    @Test
    void exportsAllMatchesWithoutPagination() throws Exception {
        when(mapper.list(any())).thenAnswer(invocation -> {
            assertNull(PageHelper.getLocalPage());
            return IntStream.range(0, 12).mapToObj(i -> strain("Strain " + i)).toList();
        });
        byte[] bytes = mvc.perform(get("/api/strain/export").param("page", "2").param("pageSize", "1"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertEquals(13, workbook.getSheetAt(0).getPhysicalNumberOfRows());
        }
    }

    @Test
    void noMatchesProducesHeadersOnly() throws Exception {
        when(mapper.list(any())).thenReturn(List.of());
        byte[] bytes = mvc.perform(get("/api/strain/export").param("scientificName", "missing"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        try (var workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertEquals(1, workbook.getSheetAt(0).getPhysicalNumberOfRows());
        }
    }
}
