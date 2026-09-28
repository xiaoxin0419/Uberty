package com.itkongxiaoyi.entity;

import lombok.Data;

@Data
public class StrainPairMetabolicScore {
    // Database columns named strain_*_id actually reference microbial_strains_pro.number.
    private Long strainANumber;
    private Long strainBNumber;
    private Double mipScore;
    private Double mroScore;
}
