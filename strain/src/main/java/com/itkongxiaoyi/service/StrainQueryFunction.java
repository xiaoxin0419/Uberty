package com.itkongxiaoyi.service;

import com.itkongxiaoyi.entity.MicrobialStrainPro;
import com.itkongxiaoyi.entity.PageBean;
import com.itkongxiaoyi.entity.StrainQueryParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Service
public class StrainQueryFunction {
    @Autowired
    private StrainService strainService;

    public String queryAndFormat(String userMessage) {
        String searchTerm = extractSearchTerm(userMessage);
        if (searchTerm == null) {
            return null;
        }

        StrainQueryParam param = new StrainQueryParam();
        param.setScientificName(searchTerm);
        param.setPage(1);
        param.setPageSize(5);
        PageBean result = strainService.page(param);
        boolean english = isEnglish(userMessage);

        if (result == null || result.getRows() == null || result.getRows().isEmpty()) {
            return english ? "No related strain information found." : "未找到相关菌株信息。";
        }

        StringBuilder text = new StringBuilder();
        text.append(english ? "### Query results\n\n" : "### 查询结果\n\n");
        text.append(english ? "Found **" : "共找到 **")
                .append(result.getTotal())
                .append(english ? "** strain record(s).\n\n" : "** 条菌株记录。\n\n");

        int index = 1;
        for (Object row : result.getRows()) {
            if (row instanceof MicrobialStrainPro strain) {
                appendStrain(text, strain, index++, english);
            }
        }

        String encoded = URLEncoder.encode(searchTerm, StandardCharsets.UTF_8);
        text.append("---\n\n")
                .append(english ? "[View details in Uberty]" : "[在 Uberty 中查看详情]")
                .append("(http://localhost:5173/strains?scientificName=")
                .append(encoded)
                .append(")");
        return text.toString();
    }

    private void appendStrain(StringBuilder text, MicrobialStrainPro strain, int index, boolean english) {
        text.append("---\n\n**#").append(index).append(" ")
                .append(value(strain.getScientificName())).append("**\n\n");
        append(text, english ? "Strain ID" : "菌株编号", strain.getNumber());
        append(text, english ? "Strain number" : "其他库菌株编号", strain.getStrainNumber());
        append(text, "DSM", strain.getDsmNumber());
        append(text, english ? "Domain" : "域", strain.getDomain());
        append(text, english ? "Phylum" : "门", strain.getPhylum());
        append(text, english ? "Class" : "纲", strain.getClassField());
        append(text, english ? "Order" : "目", strain.getOrder());
        append(text, english ? "Family" : "科", strain.getFamily());
        append(text, english ? "Genus" : "属", strain.getGenus());
        append(text, english ? "Species" : "种", strain.getSpecies());
        append(text, english ? "pH range type" : "pH 耐受类型", strain.getPhRangeType());
        append(text, "IAA (μg/mL)", strain.getIaaProduction());
        append(text, "Phosphate solubilization (μg/mL)", strain.getPhosphateSolubilization());
        append(text, "Nitrogen fixation (μmol C2H4/h/mg protein)", strain.getNitrogenFixation());
        append(text, "EPS (mg/L)", strain.getEpsProduction());
        append(text, "ACC deaminase (μmol α-KB/h/mg protein)", strain.getAccDeaminase());
        append(text, english ? "Isolation source" : "分离来源", strain.getIsolationSourceLevel1());
        append(text, "INSDC", strain.getGenomeSequencesInsdcAccession());
        text.append("\n");
    }

    private void append(StringBuilder text, String label, Object value) {
        if (value != null && !value.toString().isBlank()) {
            text.append("- **").append(label).append(":** ").append(value).append("\n");
        }
    }

    private String value(String value) {
        return value == null || value.isBlank() ? "Unknown" : value;
    }

    private String extractSearchTerm(String message) {
        if (message == null || message.isBlank()) {
            return null;
        }
        String value = message.trim();
        String quoted = extractQuoted(value, '"');
        if (quoted == null) {
            quoted = extractQuoted(value, '\'');
        }
        if (quoted != null) {
            return quoted;
        }

        value = value.replaceAll("(?i)do you know|what is|tell me about|information about|please|strain|bacteria|bacterium", " ")
                .replaceAll("[?？!！,，。]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return value.isEmpty() || value.length() > 100 ? null : value;
    }

    private String extractQuoted(String value, char quote) {
        int start = value.indexOf(quote);
        int end = start < 0 ? -1 : value.indexOf(quote, start + 1);
        return start >= 0 && end > start + 1 ? value.substring(start + 1, end).trim() : null;
    }

    private boolean isEnglish(String message) {
        if (message == null) {
            return false;
        }
        long latin = message.chars().filter(c -> Character.UnicodeScript.of(c) == Character.UnicodeScript.LATIN).count();
        long han = message.chars().filter(c -> Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN).count();
        return latin > han;
    }
}
