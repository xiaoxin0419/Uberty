package com.itkongxiaoyi.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MicrobialStrainPro {
    private Integer id;
    private String number;
    private String scientificName;
    private Integer dsmNumber;
    private String strainNumber;
    private Integer typeStrain;
    private String domain;
    private String phylum;
    private String classField;
    private String order;
    private String family;
    private String genus;
    private String species;
    private String fullScientificName;
    private BigDecimal phOptimumMin;
    private BigDecimal phOptimumMax;
    private BigDecimal phGrowthMin;
    private BigDecimal phGrowthMax;
    private String phRangeType;
    private BigDecimal saltOptimumMin;
    private BigDecimal saltOptimumMax;
    private BigDecimal saltGrowthMin;
    private BigDecimal saltGrowthMax;
    private BigDecimal iaaProduction;
    private BigDecimal phosphateSolubilization;
    private BigDecimal nitrogenFixation;
    private BigDecimal epsProduction;
    private BigDecimal accDeaminase;
    private String isolationSourceLevel1;
    private String isolationSourceLevel2;
    private String isolationSourceLevel3;
    private String genomeSequencesInsdcAccession;
    private String insdcAccessionLink;
    private String genomeSequencesAssemblyLevel;
}
