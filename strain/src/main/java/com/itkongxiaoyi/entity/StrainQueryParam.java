package com.itkongxiaoyi.entity;

import lombok.Data;

@Data
public class StrainQueryParam {
    private Integer ismodel;
    /** OR groups containing AND conditions. */
    private java.util.List<java.util.List<StrainSearchCondition>> queryGroups;
    private Integer page = 1;
    private Integer pageSize = 10;
    /** Unified fuzzy keyword for strain number, external strain number, or scientific name. */
    private String keyword;
    private String scientificName;
    private String strainNumber;
    private String strainId;
    private String domain;
    private String phylum;
    private String classField;
    private String order;
    private String family;
    private String genus;
    private String species;
    private String isolationSourceLevel1;
    private String isolationSourceLevel2;
    private String isolationSourceLevel3;
}
