package com.itkongxiaoyi.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Set;

@Data
public class StrainSearchCondition {
    private String field;
    private String operator;
    private String value;

    private static final Map<String, String> COLUMNS = Map.ofEntries(
            Map.entry("scientificName", "scientific_name"),
            Map.entry("fullScientificName", "full_scientific_name"),
            Map.entry("strainId", "number"), Map.entry("strainNumber", "strain_number"),
            Map.entry("dsmNumber", "dsm-number"), Map.entry("domain", "domain"),
            Map.entry("phylum", "phylum"), Map.entry("classField", "class"),
            Map.entry("order", "order"), Map.entry("family", "family"),
            Map.entry("genus", "genus"), Map.entry("species", "species"),
            Map.entry("isolationSourceLevel1", "isolation_source_level_1"),
            Map.entry("isolationSourceLevel2", "isolation_source_level_2"),
            Map.entry("isolationSourceLevel3", "isolation_source_level_3"),
            Map.entry("genomeSequencesInsdcAccession", "genome_sequences_insdc_accession"),
            Map.entry("genomeSequencesAssemblyLevel", "Genome sequences Assembly level"));
    private static final Set<String> OPERATORS = Set.of(
            "contains", "notContains", "equals", "notEquals", "startsWith", "isEmpty", "notEmpty");

    public void validate() {
        getColumn();
        if (operator == null || !OPERATORS.contains(operator)) throw invalid("Unknown search operator");
        value = value == null ? "" : value.trim();
        if (value.length() > 500) throw invalid("Search values must not exceed 500 characters");
        if (!Set.of("isEmpty", "notEmpty").contains(operator) && value.isEmpty()) {
            throw invalid("A value is required for each search condition");
        }
        if ("contains".equals(operator) && "*".equals(value)) operator = "notEmpty";
    }

    // SQL identifiers can only originate from this fixed allowlist.
    @JsonIgnore
    public String getColumn() {
        if (field == null || !COLUMNS.containsKey(field)) throw invalid("Unknown search field");
        return "`" + COLUMNS.get(field) + "`";
    }

    @JsonIgnore
    public String getLikeValue() {
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    private ResponseStatusException invalid(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
